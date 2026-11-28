package com.shuklaji.backend.library.controller;

import com.shuklaji.backend.library.dto.BorrowDTO;
import com.shuklaji.backend.library.service.BorrowService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/borrows")
public class BorrowController {

    private final BorrowService borrowService;

    @Autowired
    public BorrowController(BorrowService borrowService) {
        this.borrowService = borrowService;
    }

    @PreAuthorize("hasAuthority('USER')")
    @GetMapping("/me")
    public ResponseEntity<List<BorrowDTO>> getMyBorrows(Authentication authentication) {
        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(borrowService.getBorrowsForUser(authentication.getName()));
    }

    @GetMapping("/book/{bookId}")
    public ResponseEntity<BorrowDTO> getBorrowByBookId(@PathVariable Integer bookId) {
        return ResponseEntity.ok(borrowService.getBorrowByBookId(bookId));
    }

    @PreAuthorize("hasAuthority('USER')")
    @PostMapping("/{bookId}")
    public ResponseEntity<BorrowDTO> createBorrow(
            Authentication authentication,
            @PathVariable Integer bookId,
            @Valid @RequestBody BorrowDTO borrowDTO) {
        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(borrowService.createBorrowByBookIdAndUserId(bookId, authentication.getName(), borrowDTO));
    }

    @PreAuthorize("hasAuthority('USER')")
    @PutMapping("/{bookId}/return")
    public ResponseEntity<BorrowDTO> returnBook(
            Authentication authentication,
            @PathVariable Integer bookId) {
        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(borrowService.returnBookByBookIdAndUserEmail(bookId, authentication.getName()));
    }
}
