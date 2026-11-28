package com.shuklaji.backend.library.controller;

import com.shuklaji.backend.library.dto.RatingDTO;
import com.shuklaji.backend.library.service.RatingService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/ratings")
public class RatingController {

    private final RatingService ratingService;

    @Autowired
    public RatingController(RatingService ratingService) {
        this.ratingService = ratingService;
    }

    @GetMapping("/{bookId}")
    public ResponseEntity<List<RatingDTO>> getRatingsByBookId(@PathVariable Integer bookId) {
        return ResponseEntity.ok(ratingService.getRatingsByBookId(bookId));
    }

    @PreAuthorize("hasAuthority('USER')")
    @PostMapping("/{bookId}")
    public ResponseEntity<RatingDTO> createRating(
            Authentication authentication,
            @PathVariable Integer bookId,
            @Valid @RequestBody RatingDTO ratingDTO) {
        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(ratingService.createRatingByBookIdAndUserId(bookId, authentication.getName(), ratingDTO));
    }
}
