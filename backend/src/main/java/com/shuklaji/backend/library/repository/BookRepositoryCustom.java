package com.shuklaji.backend.library.repository;

import com.shuklaji.backend.library.dto.BookDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface BookRepositoryCustom {
    Page<BookDTO> findAllBooksOptimized(Pageable pageable, String search);

    Page<BookDTO> findBooksCatalog(Pageable pageable, String search, String genre, String licenseType, Boolean availableOnly, Boolean hasPdf);

    Optional<BookDTO> findBookByIdOptimized(Integer bookId);
}
