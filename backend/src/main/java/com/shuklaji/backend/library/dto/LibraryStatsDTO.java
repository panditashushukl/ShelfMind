package com.shuklaji.backend.library.dto;

public record LibraryStatsDTO(
        long totalBooks,
        long availableBooks,
        long digitalPdfBooks,
        long totalDownloads,
        long publicDomainBooks,
        long creativeCommonsBooks
) {}
