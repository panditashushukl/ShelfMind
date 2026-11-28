package com.shuklaji.backend.library.repository;

import com.shuklaji.backend.library.entity.Borrow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BorrowRepository extends JpaRepository<Borrow, Long> {
    Optional<Borrow> findByBookId(Integer bookId);

    Optional<Borrow> findByBookIdAndIsReturnedFalse(Integer bookId);

    @Query("""
           SELECT br FROM Borrow br
           JOIN FETCH br.book b
           WHERE br.user.email = :email
           ORDER BY br.isReturned ASC, br.borrowStartDate DESC
           """)
    List<Borrow> findAllByUserEmailWithBook(@Param("email") String email);
}
