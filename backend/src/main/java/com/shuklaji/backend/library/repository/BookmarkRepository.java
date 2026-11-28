package com.shuklaji.backend.library.repository;

import com.shuklaji.backend.library.entity.Bookmark;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BookmarkRepository extends JpaRepository<Bookmark, Integer> {

    @Query("""
           SELECT bm FROM Bookmark bm
           JOIN FETCH bm.book b
           WHERE bm.user.email = :email
           ORDER BY bm.createdDate DESC
           """)
    List<Bookmark> findAllByUserEmailWithBook(@Param("email") String email);

    Optional<Bookmark> findByUserEmailAndBookId(String email, Integer bookId);

    boolean existsByUserEmailAndBookId(String email, Integer bookId);

    void deleteByUserEmailAndBookId(String email, Integer bookId);
}
