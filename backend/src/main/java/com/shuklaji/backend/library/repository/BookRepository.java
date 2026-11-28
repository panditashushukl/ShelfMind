package com.shuklaji.backend.library.repository;

import com.shuklaji.backend.ai.dto.BookAiView;
import com.shuklaji.backend.library.dto.GenreCountDTO;
import com.shuklaji.backend.library.entity.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface BookRepository extends JpaRepository<Book, Integer>, BookRepositoryCustom {
    List<Book> findByBorrows_BorrowEndDateBeforeAndIsAvailableFalse(LocalDate cutoffDate);

    List<Book> findByCreatedByEmailOrderByCreatedDateDesc(String email);

    @Query("""
           SELECT new com.shuklaji.backend.library.dto.GenreCountDTO(b.genre, COUNT(b))
           FROM Book b
           WHERE b.genre IS NOT NULL AND TRIM(b.genre) <> ''
           GROUP BY b.genre
           ORDER BY b.genre
           """)
    List<GenreCountDTO> findGenreCounts();

    @Query("SELECT COALESCE(SUM(b.downloadCount), 0) FROM Book b")
    long sumDownloadCount();

    @Query("""
           SELECT COUNT(b) FROM Book b
           WHERE (b.pdfStorageKey IS NOT NULL AND TRIM(b.pdfStorageKey) <> '')
              OR (b.pdfUrl IS NOT NULL AND TRIM(b.pdfUrl) <> '')
           """)
    long countDigitalPdfBooks();

    @Query("SELECT COUNT(b) FROM Book b WHERE LOWER(b.licenseType) = 'public domain'")
    long countPublicDomainBooks();

    @Query("SELECT COUNT(b) FROM Book b WHERE LOWER(b.licenseType) LIKE 'cc%' OR LOWER(b.licenseType) LIKE '%open%'")
    long countOpenLicenseBooks();

    @Modifying
    @Query("UPDATE Book b SET b.downloadCount = COALESCE(b.downloadCount, 0) + 1 WHERE b.id = :bookId")
    void incrementDownloadCount(@Param("bookId") Integer bookId);

    @Query("""
           SELECT new com.shuklaji.backend.ai.dto.BookAiView(
               b.id, b.title, b.author, b.isAvailable, b.averageRating
           )
           FROM Book b
           WHERE b.id IN :ids
           """)
    List<BookAiView> findAllAiViewsByIds(@Param("ids") List<Integer> ids);

    @Query(value = """
           SELECT new com.shuklaji.backend.ai.dto.BookAiView(
               b.id, b.title, b.author, b.isAvailable, b.averageRating
           )
           FROM Book b
           WHERE LOWER(b.author) LIKE LOWER(CONCAT('%', :author, '%'))
           ORDER BY b.title
           """,
           countQuery = "SELECT COUNT(b) FROM Book b WHERE LOWER(b.author) LIKE LOWER(CONCAT('%', :author, '%'))")
    Page<BookAiView> findAiViewsByAuthor(@Param("author") String author, Pageable pageable);

    @Query(value = """
           SELECT new com.shuklaji.backend.ai.dto.BookAiView(
               b.id, b.title, b.author, b.isAvailable, b.averageRating
           )
           FROM Book b
           WHERE LOWER(b.genre) LIKE LOWER(CONCAT('%', :genre, '%'))
           ORDER BY b.title
           """,
           countQuery = "SELECT COUNT(b) FROM Book b WHERE LOWER(b.genre) LIKE LOWER(CONCAT('%', :genre, '%'))")
    Page<BookAiView> findAiViewsByGenre(@Param("genre") String genre, Pageable pageable);

    @Query(value = """
           SELECT new com.shuklaji.backend.ai.dto.BookAiView(
               b.id, b.title, b.author, b.isAvailable, b.averageRating
           )
           FROM Book b
           WHERE b.isAvailable = true
           ORDER BY b.title
           """,
           countQuery = "SELECT COUNT(b) FROM Book b WHERE b.isAvailable = true")
    Page<BookAiView> findAvailableAiViews(Pageable pageable);

    @Query(value = """
           SELECT new com.shuklaji.backend.ai.dto.BookAiView(
               b.id, b.title, b.author, b.isAvailable, b.averageRating
           )
           FROM Book b
           WHERE LOWER(b.title) LIKE LOWER(CONCAT('%', :title, '%'))
           ORDER BY CASE WHEN LOWER(b.title) = LOWER(:title) THEN 0 ELSE 1 END, b.title
           """,
           countQuery = "SELECT COUNT(b) FROM Book b WHERE LOWER(b.title) LIKE LOWER(CONCAT('%', :title, '%'))")
    Page<BookAiView> findAiViewsByTitle(@Param("title") String title, Pageable pageable);

    long countByIsAvailable(Boolean isAvailable);
}
