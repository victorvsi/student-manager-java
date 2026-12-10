package com.victorvsi.studentmanager.shared;

import java.util.List;
import org.springframework.data.domain.Page;

/** Stable JSON shape for paginated lists, independent of Spring Data internals. */
public record PageResponse<T>(
    List<T> content, int page, int size, long totalElements, int totalPages) {

  public static <T> PageResponse<T> from(Page<T> page) {
    return new PageResponse<>(
        List.copyOf(page.getContent()),
        page.getNumber(),
        page.getSize(),
        page.getTotalElements(),
        page.getTotalPages());
  }
}
