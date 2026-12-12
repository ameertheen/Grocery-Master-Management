package com.grocery.response;

import java.util.List;

public record ApiPage<T>(List<T> data, PageMeta meta) {

    public record PageMeta(int page, int size, long totalElements, int totalPages) {
    }
}
