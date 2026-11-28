package com.shuklaji.backend.library.service.impl;

import com.shuklaji.backend.auth.entity.User;
import com.shuklaji.backend.auth.repository.UserRepository;
import com.shuklaji.backend.library.dto.RatingDTO;
import com.shuklaji.backend.library.entity.Book;
import com.shuklaji.backend.library.entity.Rating;
import com.shuklaji.backend.library.repository.BookRepository;
import com.shuklaji.backend.library.repository.RatingRepository;
import com.shuklaji.backend.library.service.RatingService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
public class RatingServiceImpl implements RatingService {

    private final RatingRepository ratingRepository;
    private final UserRepository userRepository;
    private final BookRepository bookRepository;

    @Autowired
    public RatingServiceImpl(
            RatingRepository ratingRepository,
            UserRepository userRepository,
            BookRepository bookRepository) {
        this.ratingRepository = ratingRepository;
        this.userRepository = userRepository;
        this.bookRepository = bookRepository;
    }

    @Override
    @Transactional
    public RatingDTO createRatingByBookIdAndUserId(Integer bookId, String userEmail, RatingDTO ratingDTO) {
        if (ratingDTO.getScore() == null || ratingDTO.getScore() < 1 || ratingDTO.getScore() > 5) {
            throw new IllegalArgumentException("Rating score must be between 1 and 5");
        }

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + userEmail));

        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new EntityNotFoundException("Book not found with ID: " + bookId));

        Rating rating = ratingRepository.findByBookIdAndUserId(bookId, user.getId())
                .orElseGet(() -> {
                    Rating r = new Rating();
                    r.setUser(user);
                    r.setBook(book);
                    return r;
                });

        rating.setScore(ratingDTO.getScore());
        Rating savedRating = ratingRepository.save(rating);

        List<Rating> allRatings = ratingRepository.findAllByBookId(bookId);
        double avg = calculateAverageRating(allRatings);
        book.setAverageRating(avg);
        bookRepository.save(book);

        log.info("Saved rating {} for book {} by {} (new avg={})", ratingDTO.getScore(), bookId, userEmail, avg);
        return convertRatingToRatingDTO(savedRating);
    }

    @Override
    public List<RatingDTO> getRatingsByBookId(Integer bookId) {
        return ratingRepository.findAllByBookId(bookId)
                .stream()
                .map(this::convertRatingToRatingDTO)
                .toList();
    }

    private RatingDTO convertRatingToRatingDTO(Rating savedRating) {
        return RatingDTO.builder()
                .score(savedRating.getScore())
                .userId(savedRating.getUser().getId())
                .build();
    }

    private static double calculateAverageRating(List<Rating> ratings) {
        if (ratings == null || ratings.isEmpty()) {
            return 0.0;
        }
        double sum = ratings.stream()
                .mapToInt(r -> Math.clamp(r.getScore(), 1, 5))
                .sum();
        double raw = sum / ratings.size();
        return Math.round(raw * 10.0) / 10.0;
    }
}
