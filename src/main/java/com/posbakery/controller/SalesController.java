package com.posbakery.controller;

import com.posbakery.api.ApiClient;
import com.posbakery.core.ApiResponse;
import com.posbakery.core.PageResult;
import com.posbakery.model.Transaction;
import com.posbakery.worker.LoadTransactionWorker;
import java.awt.Image;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLConnection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

public class SalesController {
    private final ApiClient apiClient;

    public SalesController(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public void loadTransactions(
            String search,
            int page,
            int limit,
            Consumer<PageResult<Transaction>> onSuccess,
            Consumer<String> onError) {
        loadTransactions(search, null, null, page, limit, onSuccess, onError);
    }

    public void loadTransactions(
            String search,
            String fromDate,
            String toDate,
            int page,
            int limit,
            Consumer<PageResult<Transaction>> onSuccess,
            Consumer<String> onError) {
        new LoadTransactionWorker(apiClient, search, fromDate, toDate, page, limit, onSuccess, onError).execute();
    }

    public record CheckoutResult(long transactionId, String message) {
    }

    public void checkoutCash(
            List<Map<String, Object>> items,
            String notes,
            double amountReceived,
            Long existingTxId,
            String idempotencyKey,
            Consumer<Long> onTxCreated,
            Consumer<CheckoutResult> onSuccess,
            Consumer<String> onError) {
        new SwingWorker<CheckoutResult, Void>() {
            @Override
            protected CheckoutResult doInBackground() throws Exception {
                long txId;
                String invoice;
                if (existingTxId != null && existingTxId > 0) {
                    txId = existingTxId;
                    invoice = "#" + txId;
                } else {
                    Map<String, Object> saleBody = notes != null && !notes.isBlank()
                            ? Map.of("items", items, "notes", notes.trim())
                            : Map.of("items", items);
                    ApiResponse saleResp = apiClient.post("/sales", saleBody);
                    if (!saleResp.isSuccess() || saleResp.getData() == null) {
                        throw new IllegalStateException(saleResp.getMessage());
                    }
                    txId = saleResp.getData().path("id").asLong();
                    invoice = saleResp.getData().path("invoice_number").asText();
                    if (onTxCreated != null) {
                        final long createdId = txId;
                        SwingUtilities.invokeLater(() -> onTxCreated.accept(createdId));
                    }
                }

                String idem = (idempotencyKey != null && !idempotencyKey.isBlank())
                        ? idempotencyKey
                        : UUID.randomUUID().toString();
                ApiResponse payResp = apiClient.post("/payments/cash", Map.of(
                        "transaction_id", txId,
                        "amount_received", amountReceived,
                        "idempotency_key", idem
                ));
                if (!payResp.isSuccess()) {
                    throw new IllegalStateException(payResp.getMessage());
                }
                return new CheckoutResult(txId, "Transaksi " + invoice + " (ID " + txId + ") berhasil (PAID).");
            }

            @Override
            protected void done() {
                try {
                    onSuccess.accept(get());
                } catch (Exception e) {
                    onError.accept(e.getMessage());
                }
            }
        }.execute();
    }

    public SwingWorker<CheckoutResult, ImageIcon> checkoutQris(
            List<Map<String, Object>> items,
            String notes,
            Consumer<ImageIcon> onQrReady,
            Consumer<CheckoutResult> onPollUpdate,
            Consumer<String> onError) {
        SwingWorker<CheckoutResult, ImageIcon> worker = new SwingWorker<>() {
            @Override
            protected CheckoutResult doInBackground() throws Exception {
                Map<String, Object> saleBody = notes != null && !notes.isBlank()
                        ? Map.of("items", items, "notes", notes.trim())
                        : Map.of("items", items);
                ApiResponse saleResp = apiClient.post("/sales", saleBody);
                if (!saleResp.isSuccess() || saleResp.getData() == null) {
                    throw new IllegalStateException(saleResp.getMessage());
                }
                long txId = saleResp.getData().path("id").asLong();
                ApiResponse qrisResp = apiClient.post("/payments/qris", Map.of(
                        "transaction_id", txId,
                        "idempotency_key", UUID.randomUUID().toString()
                ));
                if (!qrisResp.isSuccess() || qrisResp.getData() == null) {
                    throw new IllegalStateException(qrisResp.getMessage());
                }
                long paymentId = qrisResp.getData().path("id").asLong();
                String qrUrl = qrisResp.getData().path("redirect_url").asText("");
                if (!qrUrl.isBlank()) {
                    URLConnection conn = URI.create(qrUrl).toURL().openConnection();
                    conn.setConnectTimeout(5000);
                    conn.setReadTimeout(10000);
                    try (InputStream in = conn.getInputStream()) {
                        Image img = ImageIO.read(in);
                        if (img != null) {
                            publish(new ImageIcon(img.getScaledInstance(190, 190, Image.SCALE_SMOOTH)));
                        }
                    }
                }

                for (int i = 0; i < 20 && !isCancelled(); i++) {
                    Thread.sleep(3000);
                    if (isCancelled()) {
                        return new CheckoutResult(-1, "Pembayaran QRIS dibatalkan oleh kasir.");
                    }
                    ApiResponse statusResp;
                    try {
                        statusResp = apiClient.get("/payments/" + paymentId + "/status");
                    } catch (IOException ignored) {
                        continue;
                    }
                    if (statusResp == null || !statusResp.isSuccess() || statusResp.getData() == null) {
                        continue;
                    }
                    String st = statusResp.getData().path("status").asText("PENDING");
                    if ("PAID".equalsIgnoreCase(st)) {
                        return new CheckoutResult(txId, "Pembayaran QRIS ID #" + paymentId + " (Tx ID " + txId + ") terverifikasi PAID.");
                    }
                    if ("FAILED".equalsIgnoreCase(st) || "EXPIRED".equalsIgnoreCase(st)) {
                        return new CheckoutResult(-1, "Pembayaran QRIS berakhir dengan status: " + st);
                    }
                }
                return new CheckoutResult(-1, "Pembayaran QRIS masih PENDING (ID #" + paymentId + "). Cek ulang di riwayat.");
            }

            @Override
            protected void process(List<ImageIcon> chunks) {
                if (!chunks.isEmpty()) {
                    onQrReady.accept(chunks.get(chunks.size() - 1));
                }
            }

            @Override
            protected void done() {
                if (isCancelled()) {
                    return;
                }
                try {
                    onPollUpdate.accept(get());
                } catch (Exception e) {
                    onError.accept(e.getMessage());
                }
            }
        };
        worker.execute();
        return worker;
    }

    public void recheckQrisStatus(long transactionId, Consumer<String> onSuccess, Consumer<String> onError) {
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                ApiResponse txResp = apiClient.get("/sales/" + transactionId);
                if (!txResp.isSuccess() || txResp.getData() == null) {
                    throw new IllegalStateException(txResp.getMessage());
                }
                var paymentNode = txResp.getData().path("payment");
                if (paymentNode.isMissingNode() || paymentNode.isNull()) {
                    return "Transaksi ini belum memiliki pembayaran QRIS.";
                }
                String method = paymentNode.path("payment_method").asText("");
                if (!"QRIS".equalsIgnoreCase(method)) {
                    return "Pembayaran transaksi ini bukan QRIS (" + method + ").";
                }
                long paymentId = paymentNode.path("id").asLong();
                ApiResponse statusResp = apiClient.get("/payments/" + paymentId + "/status");
                if (!statusResp.isSuccess() || statusResp.getData() == null) {
                    throw new IllegalStateException(statusResp.getMessage());
                }
                return "Status QRIS #" + paymentId + ": " + statusResp.getData().path("status").asText("UNKNOWN");
            }

            @Override
            protected void done() {
                try {
                    onSuccess.accept(get());
                } catch (Exception e) {
                    onError.accept(e.getMessage());
                }
            }
        }.execute();
    }

    public void downloadReceiptPdf(long transactionId, Consumer<byte[]> onSuccess, Consumer<String> onError) {
        new SwingWorker<byte[], Void>() {
            @Override
            protected byte[] doInBackground() throws Exception {
                return apiClient.getBytes("/sales/" + transactionId + "/receipt.pdf");
            }

            @Override
            protected void done() {
                try {
                    onSuccess.accept(get());
                } catch (Exception e) {
                    onError.accept(e.getMessage());
                }
            }
        }.execute();
    }
}
