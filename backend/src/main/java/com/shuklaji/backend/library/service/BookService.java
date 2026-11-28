package com.shuklaji.backend.library.service;

import com.shuklaji.backend.ai.dto.BookAiView;
import com.shuklaji.backend.library.dto.BookDTO;
import com.shuklaji.backend.library.dto.GenreCountDTO;
import com.shuklaji.backend.library.dto.LibraryStatsDTO;
import com.shuklaji.backend.library.entity.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

public interface BookService {
    Page<BookDTO> getAllBooks(Pageable pageable, String search);

    Page<BookDTO> getCatalogBooks(Pageable pageable, String search, String genre, String licenseType, Boolean availableOnly, Boolean hasPdf);

    Optional<BookDTO> findBookById(Integer bookId);

    BookDTO createBook(BookDTO book, String userEmail);

    BookDTO updateBook(Integer bookId, BookDTO book, String userEmail);

    void deleteBook(Integer bookId);

    void deleteBook(Integer bookId, String userEmail);

    List<BookDTO> getMyContributedBooks(String userEmail);

    LibraryStatsDTO getLibraryStats();

    List<GenreCountDTO> getGenreCounts();

    BookDTO uploadPdf(Integer bookId, MultipartFile file, String userEmail);

    Optional<Book> findEntityById(Integer bookId);

    void recordPdfDownload(Integer bookId);

    void updateExpiredBookStatus();

    long getTotalBookCount();

    List<BookAiView> getBooksAiOptimizedView(List<Integer> relevantIds);

    Page<BookAiView> findAiViewsByAuthor(String author, int limit);

    Page<BookAiView> findAiViewsByGenre(String genre, int limit);

    Page<BookAiView> findAiViewsByTitle(String title, int limit);

    Page<BookAiView> findAvailableAiViews(int limit);

    long countAvailableBooks();
}
