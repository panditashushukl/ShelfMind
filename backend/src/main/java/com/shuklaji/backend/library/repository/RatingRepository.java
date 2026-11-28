package com.shuklaji.backend.library.repository;

import com.shuklaji.backend.library.entity.Rating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RatingRepository extends JpaRepository<Rating, Long> {
    List<Rating> findAllByBookId(Integer bookId);

    Optional<Rating> findByBookIdAndUserId(Integer bookId, Integer userId);
}
