package com.example.catalog.application.pagination;

import java.util.List;
import java.util.function.Function;

/**
 * Pagina di risultati, usata sia dalla port di uscita (repository) sia dalla
 * port di ingresso (use case).
 */
public record PageResult<T>(List<T> content, long totalElements, int page, int size) {

    public PageResult {
        content = List.copyOf(content);
    }

    public int totalPages() {
        return size == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
    }

    public <R> PageResult<R> map(Function<? super T, ? extends R> mapper) {
        List<R> mapped = content.stream().<R>map(mapper).toList();
        return new PageResult<>(mapped, totalElements, page, size);
    }
}
