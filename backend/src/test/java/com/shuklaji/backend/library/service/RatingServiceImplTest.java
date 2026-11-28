package com.shuklaji.backend.library.service;

import com.shuklaji.backend.auth.entity.User;
import com.shuklaji.backend.auth.repository.UserRepository;
import com.shuklaji.backend.library.dto.RatingDTO;
import com.shuklaji.backend.library.entity.Book;
import com.shuklaji.backend.library.entity.Rating;
import com.shuklaji.backend.library.repository.BookRepository;
import com.shuklaji.backend.library.repository.RatingRepository;
import com.shuklaji.backend.library.service.impl.RatingServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RatingServiceImplTest {

    @Mock
    private RatingRepository ratingRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private BookRepository bookRepository;

    private RatingServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new RatingServiceImpl(ratingRepository, userRepository, bookRepository);
    }

    @Test
    void computesExactAverageEvenForFirstRating() {
        User user = User.builder().id(1).email("reader@example.com").build();
        Book book = Book.builder().id(10).title("Pro Git").build();

        when(userRepository.findByEmail("reader@example.com")).thenReturn(Optional.of(user));
        when(bookRepository.findById(10)).thenReturn(Optional.of(book));
        when(ratingRepository.findByBookIdAndUserId(10, 1)).thenReturn(Optional.empty());
        when(ratingRepository.save(any(Rating.class))).thenAnswer(inv -> inv.getArgument(0));
        when(ratingRepository.findAllByBookId(10)).thenReturn(List.of(
                Rating.builder().score(4).user(user).book(book).build()
        ));

        RatingDTO dto = service.createRatingByBookIdAndUserId(10, "reader@example.com", RatingDTO.builder().score(4).build());

        assertThat(dto.getScore()).isEqualTo(4);
        assertThat(book.getAverageRating()).isEqualTo(4.0);
        verify(bookRepository).save(book);
    }

    @Test
    void averagesMultipleRatingsToOneDecimal() {
        User u1 = User.builder().id(1).email("a@example.com").build();
        User u2 = User.builder().id(2).email("b@example.com").build();
        Book book = Book.builder().id(10).title("Flatland").build();

        when(userRepository.findByEmail("b@example.com")).thenReturn(Optional.of(u2));
        when(bookRepository.findById(10)).thenReturn(Optional.of(book));
        when(ratingRepository.findByBookIdAndUserId(10, 2)).thenReturn(Optional.empty());
        when(ratingRepository.save(any(Rating.class))).thenAnswer(inv -> inv.getArgument(0));
        when(ratingRepository.findAllByBookId(10)).thenReturn(List.of(
                Rating.builder().score(5).user(u1).book(book).build(),
                Rating.builder().score(4).user(u2).book(book).build(),
                Rating.builder().score(4).user(u2).book(book).build()
        ));

        service.createRatingByBookIdAndUserId(10, "b@example.com", RatingDTO.builder().score(4).build());

        assertThat(book.getAverageRating()).isEqualTo(4.3);
    }

    @Test
    void rejectsOutOfRangeScores() {
        assertThatThrownBy(() -> service.createRatingByBookIdAndUserId(1, "a@example.com", RatingDTO.builder().score(6).build()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
