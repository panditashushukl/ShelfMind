package com.shuklaji.backend.ai.dto;

public record BookIntent(
        String intent,
        int page,
        int size,
        Integer bookId
) {}