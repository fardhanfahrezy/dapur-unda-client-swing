package com.posbakery.view;

import com.fasterxml.jackson.databind.JsonNode;
import com.formdev.flatlaf.FlatClientProperties;
import com.posbakery.component.IconUtil;
import com.posbakery.component.PaginationBar;
import com.posbakery.component.StatusBadgeRenderer;
import com.posbakery.component.ThemePalette;
import com.posbakery.controller.ReportController;
import com.posbakery.controller.SalesController;
import com.posbakery.model.Transaction;
import com.posbakery.util.CurrencyFormatter;
import com.toedter.calendar.JDateChooser;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import net.miginfocom.swing.MigLayout;
import org.knowm.xchart.CategoryChart;
import org.knowm.xchart.CategoryChartBuilder;
import org.knowm.xchart.XChartPanel;

public class ReportPanel extends JPanel {
    private final ReportController controller;
    private final SalesController salesController;
    private final JDateChooser fromChooser = new JDateChooser();
    private final JDateChooser toChooser = new JDateChooser();
    private final SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");

    private final JLabel txCountVal = new JLabel("-");
    private final JLabel revenueVal = new JLabel("-");
    private final JLabel cogsVal = new JLabel("-");
    private final JLabel grossVal = new JLabel("-");
    private final JLabel expenseVal = new JLabel("-");
    private final JLabel netVal = new JLabel("-");

    private final CategoryChart chart;
    private final XChartPanel<CategoryChart> chartPanel;

    private final DefaultTableModel txModel = ThemePalette.nonEditableModel(
            "ID", "Invoice", "Kasir", "Tanggal", "Total", "Status");
    private final JTable txTable = new JTable(txModel);
    private final DefaultTableModel productReportModel = ThemePalette.nonEditableModel(
            "SKU", "Produk", "Qty Terjual", "Omzet", "Total HPP");
    private final DefaultTableModel expenseReportModel = ThemePalette.nonEditableModel(
            "Kategori Pengeluaran", "Jumlah Entri", "Total Nominal");
    private final PaginationBar paginationBar;
    private final JButton loadBtn = new JButton("Muat");
    private String currentSearch = "";
    private int currentPage = 1;

    public ReportPanel(ReportController controller, SalesController salesController) {
        super(new BorderLayout(0, 12));
        this.controller = controller;
        this.salesController = salesController;
        setBackground(ThemePalette.BG_CANVAS);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        this.paginationBar = new PaginationBar(p -> {
            currentPage = p;
            refreshTransactions();
        });

        applyPresetMonth();
        fromChooser.setDateFormatString("yyyy-MM-dd");
        fromChooser.setPreferredSize(new Dimension(125, 42));
        toChooser.setDateFormatString("yyyy-MM-dd");
        toChooser.setPreferredSize(new Dimension(125, 42));

        JPanel top = new JPanel(new BorderLayout(0, 6));
        top.setOpaque(false);
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        JLabel title = new JLabel("Report");
        title.setFont(ThemePalette.FONT_TITLE);
        JLabel sub = new JLabel("Ringkasan penjualan, HPP snapshot, produk, pengeluaran, dan laba bersih");
        sub.setFont(ThemePalette.FONT_SUBTITLE);
        sub.setForeground(ThemePalette.TEXT_SECONDARY);
        titles.add(title);
        titles.add(sub);

        JPanel filter = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        filter.setOpaque(false);
        JButton todayBtn = new JButton("Hari Ini");
        todayBtn.setPreferredSize(new Dimension(85, 42));
        JButton weekBtn = new JButton("7 Hari");
        weekBtn.setPreferredSize(new Dimension(78, 42));
        JButton monthBtn = new JButton("Bulan Ini");
        monthBtn.setPreferredSize(new Dimension(92, 42));
        loadBtn.setPreferredSize(new Dimension(75, 42));

        JButton pdfBtn = new JButton("Struk PDF", IconUtil.svg("download", 15));
        pdfBtn.setBackground(ThemePalette.DANGER_RED);
        pdfBtn.setForeground(Color.WHITE);
        pdfBtn.setPreferredSize(new Dimension(120, 42));
        pdfBtn.setToolTipText("Unduh struk PDF untuk transaksi COMPLETED yang dipilih");
        pdfBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderWidth: 0");

        JButton exportBtn = new JButton("Export .xlsx", IconUtil.svg("download", 15));
        exportBtn.setBackground(ThemePalette.SUCCESS_GREEN);
        exportBtn.setForeground(Color.WHITE);
        exportBtn.setPreferredSize(new Dimension(130, 42));
        exportBtn.putClientProperty(FlatClientProperties.STYLE, "arc: 10; borderWidth: 0");

        filter.add(todayBtn);
        filter.add(weekBtn);
        filter.add(monthBtn);
        filter.add(new JLabel("Dari:"));
        filter.add(fromChooser);
        filter.add(new JLabel("Sampai:"));
        filter.add(toChooser);
        filter.add(loadBtn);
        filter.add(pdfBtn);
        filter.add(exportBtn);

        top.add(titles, BorderLayout.NORTH);
        top.add(filter, BorderLayout.SOUTH);

        JPanel cards = new JPanel(new MigLayout("fillx, insets 0", "[grow][grow][grow]", "[]10[]"));
        cards.setOpaque(false);
        cards.add(kpiCard("Total Transaksi COMPLETED", txCountVal), "growx");
        cards.add(kpiCard("Omzet (Revenue)", revenueVal), "growx");
        cards.add(kpiCard("HPP (COGS)", cogsVal), "growx, wrap");
        cards.add(kpiCard("Laba Kotor (Gross Profit)", grossVal), "growx");
        cards.add(kpiCard("Pengeluaran Operasional", expenseVal), "growx");
        cards.add(kpiCard("Laba Bersih (Net Profit)", netVal), "growx");

        chart = new CategoryChartBuilder()
                .width(800)
                .height(190)
                .title("Ringkasan Keuangan (IDR)")
                .xAxisTitle("Kategori")
                .yAxisTitle("Nominal (Rp)")
                .build();
        chart.getStyler().setLegendVisible(false);
        chart.getStyler().setChartBackgroundColor(Color.WHITE);
        chart.getStyler().setPlotBackgroundColor(Color.WHITE);
        chart.getStyler().setSeriesColors(new Color[]{ThemePalette.ACCENT_ORANGE});
        chart.addSeries(
                "Keuangan",
                Arrays.asList("Omzet", "HPP", "Laba Kotor", "Pengeluaran", "Laba Bersih"),
                Arrays.asList(0.0, 0.0, 0.0, 0.0, 0.0)
        );
        chartPanel = new XChartPanel<>(chart);
        chartPanel.setPreferredSize(new Dimension(0, 190));
        chartPanel.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER));

        ThemePalette.styleTable(txTable);
        txTable.getColumnModel().getColumn(5).setCellRenderer(new StatusBadgeRenderer(false));
        JPanel txTab = new JPanel(new BorderLayout(0, 6));
        txTab.setOpaque(false);
        txTab.add(new JScrollPane(txTable), BorderLayout.CENTER);
        txTab.add(paginationBar, BorderLayout.SOUTH);

        JTable prodTable = new JTable(productReportModel);
        ThemePalette.styleTable(prodTable);
        JTable expTable = new JTable(expenseReportModel);
        ThemePalette.styleTable(expTable);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Daftar Transaksi", txTab);
        tabs.addTab("Penjualan per Produk", new JScrollPane(prodTable));
        tabs.addTab("Ringkasan Pengeluaran", new JScrollPane(expTable));

        JPanel topBody = new JPanel(new BorderLayout(0, 10));
        topBody.setOpaque(false);
        topBody.add(cards, BorderLayout.NORTH);
        topBody.add(chartPanel, BorderLayout.CENTER);

        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.setOpaque(false);
        body.add(topBody, BorderLayout.NORTH);
        body.add(tabs, BorderLayout.CENTER);

        add(top, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);

        todayBtn.addActionListener(e -> {
            Date now = new Date();
            fromChooser.setDate(now);
            toChooser.setDate(now);
            currentPage = 1;
            refresh();
        });
        weekBtn.addActionListener(e -> {
            Calendar cal = Calendar.getInstance();
            toChooser.setDate(cal.getTime());
            cal.add(Calendar.DAY_OF_MONTH, -6);
            fromChooser.setDate(cal.getTime());
            currentPage = 1;
            refresh();
        });
        monthBtn.addActionListener(e -> {
            applyPresetMonth();
            currentPage = 1;
            refresh();
        });
        loadBtn.addActionListener(e -> {
            currentPage = 1;
            refresh();
        });
        pdfBtn.addActionListener(e -> downloadSelectedPdf());
        exportBtn.addActionListener(e -> exportExcel());
        refresh();
    }

    private void applyPresetMonth() {
        Calendar cal = Calendar.getInstance();
        toChooser.setDate(cal.getTime());
        cal.set(Calendar.DAY_OF_MONTH, 1);
        fromChooser.setDate(cal.getTime());
    }

    private JPanel kpiCard(String label, JLabel valueLbl) {
        JPanel card = new JPanel(new GridLayout(2, 1, 0, 4));
        card.setBackground(ThemePalette.BG_CARD);
        card.putClientProperty(FlatClientProperties.STYLE, "arc: 12");
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemePalette.BORDER),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));
        JLabel l = new JLabel(label);
        l.setFont(ThemePalette.FONT_SUBTITLE);
        l.setForeground(ThemePalette.TEXT_SECONDARY);
        valueLbl.setFont(ThemePalette.FONT_TITLE);
        card.add(l);
        card.add(valueLbl);
        return card;
    }

    private String fromDateStr() {
        return fromChooser.getDate() == null ? "2026-01-01" : df.format(fromChooser.getDate());
    }

    private String toDateStr() {
        return toChooser.getDate() == null ? "2026-12-31" : df.format(toChooser.getDate());
    }

    public void search(String query) {
        this.currentSearch = query == null ? "" : query;
        this.currentPage = 1;
        refreshTransactions();
    }

    public void refresh() {
        String from = fromDateStr();
        String to = toDateStr();
        loadBtn.setEnabled(false);
        controller.loadSummary(from, to, data -> {
            loadBtn.setEnabled(true);
            double rev = data.path("revenue").asDouble(0);
            double cogs = data.path("cogs").asDouble(0);
            double gross = data.path("gross_profit").asDouble(0);
            double exp = data.path("total_expenses").asDouble(0);
            double net = data.path("net_profit").asDouble(0);

            txCountVal.setText(String.valueOf(data.path("total_transactions").asInt()));
            revenueVal.setText(CurrencyFormatter.formatIdr(BigDecimal.valueOf(rev)));
            cogsVal.setText(CurrencyFormatter.formatIdr(BigDecimal.valueOf(cogs)));
            grossVal.setText(CurrencyFormatter.formatIdr(BigDecimal.valueOf(gross)));
            expenseVal.setText(CurrencyFormatter.formatIdr(BigDecimal.valueOf(exp)));
            netVal.setText(CurrencyFormatter.formatIdr(BigDecimal.valueOf(net)));

            chart.updateCategorySeries(
                    "Keuangan",
                    Arrays.asList("Omzet", "HPP", "Laba Kotor", "Pengeluaran", "Laba Bersih"),
                    Arrays.asList(rev, cogs, gross, exp, net),
                    null
            );
            chartPanel.revalidate();
            chartPanel.repaint();
        }, err -> {
            loadBtn.setEnabled(true);
            JOptionPane.showMessageDialog(this, err, "Error Laporan", JOptionPane.ERROR_MESSAGE);
        });

        controller.loadProductReport(from, to, data -> {
            productReportModel.setRowCount(0);
            if (data != null && data.isArray()) {
                for (JsonNode n : data) {
                    productReportModel.addRow(new Object[]{
                            n.path("sku").asText(),
                            n.path("name").asText(),
                            n.path("total_quantity").asInt(),
                            CurrencyFormatter.formatIdr(new BigDecimal(n.path("total_revenue").asText("0"))),
                            CurrencyFormatter.formatIdr(new BigDecimal(n.path("total_cogs").asText("0")))
                    });
                }
            }
        }, err -> {});

        controller.loadExpenseReport(from, to, data -> {
            expenseReportModel.setRowCount(0);
            if (data != null && data.isArray()) {
                for (JsonNode n : data) {
                    expenseReportModel.addRow(new Object[]{
                            n.path("expense_category").asText(),
                            n.path("entry_count").asInt(),
                            CurrencyFormatter.formatIdr(new BigDecimal(n.path("total_amount").asText("0")))
                    });
                }
            }
        }, err -> {});

        refreshTransactions();
    }

    private void refreshTransactions() {
        salesController.loadTransactions(currentSearch, fromDateStr(), toDateStr(), currentPage, 10, res -> {
            txModel.setRowCount(0);
            for (Transaction tx : res.items()) {
                txModel.addRow(new Object[]{
                        tx.getId(),
                        tx.getInvoiceNumber(),
                        tx.getCashierName(),
                        tx.getTransactionDate(),
                        CurrencyFormatter.formatIdr(tx.getTotalAmount()),
                        tx.getStatus()
                });
            }
            paginationBar.update(res.page(), res.totalPages(), res.total());
        }, err -> JOptionPane.showMessageDialog(this, "Gagal memuat tabel transaksi: " + err, "Error", JOptionPane.ERROR_MESSAGE));
    }

    private void downloadSelectedPdf() {
        int row = txTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih transaksi pada tabel terlebih dahulu.");
            return;
        }
        long txId = Long.parseLong(String.valueOf(txModel.getValueAt(row, 0)));
        salesController.downloadReceiptPdf(txId, bytes -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setSelectedFile(new File("struk-" + txId + ".pdf"));
            if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                try {
                    Files.write(chooser.getSelectedFile().toPath(), bytes);
                    JOptionPane.showMessageDialog(this, "Struk PDF disimpan.");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Gagal Simpan", JOptionPane.ERROR_MESSAGE);
                }
            }
        }, err -> JOptionPane.showMessageDialog(this, err, "Error PDF", JOptionPane.ERROR_MESSAGE));
    }

    private void exportExcel() {
        controller.exportExcel(fromDateStr(), toDateStr(), data -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setSelectedFile(new File("laporan-pos-bakery.xlsx"));
            if (chooser.showSaveDialog(ReportPanel.this) == JFileChooser.APPROVE_OPTION) {
                try {
                    Files.write(chooser.getSelectedFile().toPath(), data);
                    JOptionPane.showMessageDialog(ReportPanel.this, "Laporan Excel disimpan.");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ReportPanel.this, ex.getMessage(), "Gagal Ekspor", JOptionPane.ERROR_MESSAGE);
                }
            }
        }, err -> JOptionPane.showMessageDialog(ReportPanel.this, err, "Gagal Ekspor", JOptionPane.ERROR_MESSAGE));
    }
}
