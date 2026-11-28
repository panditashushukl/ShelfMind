package com.shuklaji.backend.library.controller;

import com.shuklaji.backend.auth.entity.User;
import com.shuklaji.backend.library.dto.BookDTO;
import com.shuklaji.backend.library.service.BookmarkService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/bookmarks")
@RequiredArgsConstructor
public class BookmarkController {

    private final BookmarkService bookmarkService;

    @PreAuthorize("hasAuthority('USER')")
    @GetMapping
    public ResponseEntity<List<BookDTO>> getBookmarks(@AuthenticationPrincipal User currentUser) {
        if (currentUser == null || currentUser.getEmail() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(bookmarkService.getBookmarkedBooks(currentUser.getEmail()));
    }

    @PreAuthorize("hasAuthority('USER')")
    @PostMapping("/{bookId}")
    public ResponseEntity<Map<String, Boolean>> addBookmark(
            @PathVariable Integer bookId,
            @AuthenticationPrincipal User currentUser
    ) {
        if (currentUser == null || currentUser.getEmail() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        bookmarkService.addBookmark(bookId, currentUser.getEmail());
        return ResponseEntity.ok(Map.of("bookmarked", true));
    }

    @PreAuthorize("hasAuthority('USER')")
    @DeleteMapping("/{bookId}")
    public ResponseEntity<Void> removeBookmark(
            @PathVariable Integer bookId,
            @AuthenticationPrincipal User currentUser
    ) {
        if (currentUser == null || currentUser.getEmail() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        bookmarkService.removeBookmark(bookId, currentUser.getEmail());
        return ResponseEntity.noContent().build();
    }
}
