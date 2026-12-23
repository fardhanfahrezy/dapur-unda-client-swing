package com.posbakery.core;

import java.util.List;

public record PageResult<T>(List<T> items, int page, int limit, int total, int totalPages) {
}
