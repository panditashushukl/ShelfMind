package com.shuklaji.backend.library.repository;

import com.shuklaji.backend.auth.repository.UserRepository;
import com.shuklaji.backend.library.entity.Book;
import com.shuklaji.backend.library.entity.Rating;
import com.shuklaji.backend.auth.entity.Role;
import com.shuklaji.backend.auth.entity.User;
import com.shuklaji.backend.support.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class RatingRepositoryTest {

    @Autowired
    RatingRepository ratingRepository;

    @Autowired
    BookRepository bookRepository;

    @Autowired
    UserRepository userRepository;

    private Book testBook;

    @BeforeEach
    void setUp() {
        ratingRepository.deleteAll();
        bookRepository.deleteAll();
        userRepository.deleteAll();

        User testUser = new User();
        testUser.setEmail("john.doe@example.com");
        testUser.setPassword("password");
        testUser.setRole(Role.USER);
        userRepository.save(testUser);

        testBook = new Book();
        testBook.setTitle("Test Book");
        testBook.setAuthor("Thomas H. Cormen");
        testBook.setIsbn("978-" + (System.nanoTime() % 1000000000L));
        testBook.setGenre("Fiction");
        testBook.setCreatedBy(testUser);

        testBook.setPublishedDate(LocalDate.of(2020, 5, 15));
        testBook.setCreatedDate(LocalDateTime.now());

        bookRepository.save(testBook);

        Rating rating1 = new Rating();
        rating1.setScore(4);
        rating1.setUser(testUser);
        rating1.setBook(testBook);

        Rating rating2 = new Rating();
        rating2.setScore(5);
        rating2.setUser(testUser);
        rating2.setBook(testBook);

        ratingRepository.saveAll(List.of(rating1, rating2));
    }

    @Test
    void shouldFindAllRatingsByBookId() {
        // fetch ratings by bookID
        List<Rating> ratings = ratingRepository.findAllByBookId(testBook.getId());

        // Assert the fetched ratings
        assertThat(ratings).hasSize(2);
        assertThat(ratings.get(0).getScore()).isEqualTo(4);
        assertThat(ratings.get(1).getScore()).isEqualTo(5);
        assertThat(ratings.get(0).getBook().getId()).isEqualTo(testBook.getId());
    }

}
