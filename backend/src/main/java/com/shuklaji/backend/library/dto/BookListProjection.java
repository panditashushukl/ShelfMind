package com.shuklaji.backend.library.dto;

public interface BookListProjection {
    Integer getId();
    String getTitle();
    String getAuthor();
    Boolean getIsAvailable();
}