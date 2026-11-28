package com.shuklaji.backend.library.controller;

import com.shuklaji.backend.auth.entity.User;
import com.shuklaji.backend.library.dto.CommentDTO;
import com.shuklaji.backend.library.service.CommentService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/comments")
public class CommentController {

    private final CommentService commentService;

    @Autowired
    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @GetMapping("/{bookId}")
    public ResponseEntity<List<CommentDTO>> getCommentsByBookId(@PathVariable Integer bookId) {
        return ResponseEntity.ok(commentService.getCommentsByBookId(bookId));
    }

    @PreAuthorize("hasAuthority('USER')")
    @PostMapping("/{bookId}")
    public ResponseEntity<CommentDTO> createComment(
            @PathVariable Integer bookId,
            @Valid @RequestBody CommentDTO commentDTO,
            @AuthenticationPrincipal User currentUser
    ) {
        if (currentUser == null || currentUser.getEmail() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(commentService.createCommentByBookIdAndUserId(bookId, currentUser.getEmail(), commentDTO));
    }
}
