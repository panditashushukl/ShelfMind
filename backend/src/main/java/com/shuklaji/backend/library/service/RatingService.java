package com.shuklaji.backend.library.service;

import com.shuklaji.backend.library.dto.RatingDTO;

import java.util.List;

public interface RatingService {
    RatingDTO createRatingByBookIdAndUserId(Integer bookId, String userEmail, RatingDTO ratingDTO);

    List<RatingDTO> getRatingsByBookId(Integer bookId);
}
