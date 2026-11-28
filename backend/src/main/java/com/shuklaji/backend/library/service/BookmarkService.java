package com.shuklaji.backend.library.service;

import com.shuklaji.backend.library.dto.BookDTO;

import java.util.List;

public interface BookmarkService {
    List<BookDTO> getBookmarkedBooks(String userEmail);

    void addBookmark(Integer bookId, String userEmail);

    void removeBookmark(Integer bookId, String userEmail);

    boolean isBookmarked(Integer bookId, String userEmail);
}
