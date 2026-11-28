package com.shuklaji.backend.library.service.impl;

import com.shuklaji.backend.auth.entity.User;
import com.shuklaji.backend.auth.repository.UserRepository;
import com.shuklaji.backend.common.mapper.EntityDateMapper;
import com.shuklaji.backend.library.dto.BookDTO;
import com.shuklaji.backend.library.entity.Book;
import com.shuklaji.backend.library.entity.Bookmark;
import com.shuklaji.backend.library.repository.BookRepository;
import com.shuklaji.backend.library.repository.BookmarkRepository;
import com.shuklaji.backend.library.service.BookmarkService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BookmarkServiceImpl implements BookmarkService {

    private final BookmarkRepository bookmarkRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;

    @Override
    public List<BookDTO> getBookmarkedBooks(String userEmail) {
        return bookmarkRepository.findAllByUserEmailWithBook(userEmail).stream()
                .map(bm -> toSummaryDto(bm.getBook()))
                .toList();
    }

    @Override
    @Transactional
    public void addBookmark(Integer bookId, String userEmail) {
        if (bookmarkRepository.existsByUserEmailAndBookId(userEmail, bookId)) {
            return;
        }
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + userEmail));
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new EntityNotFoundException("Book not found with id: " + bookId));

        bookmarkRepository.save(Bookmark.builder().user(user).book(book).build());
    }

    @Override
    @Transactional
    public void removeBookmark(Integer bookId, String userEmail) {
        bookmarkRepository.deleteByUserEmailAndBookId(userEmail, bookId);
    }

    @Override
    public boolean isBookmarked(Integer bookId, String userEmail) {
        return bookmarkRepository.existsByUserEmailAndBookId(userEmail, bookId);
    }

    private static BookDTO toSummaryDto(Book book) {
        boolean hasPdf = (book.getPdfStorageKey() != null && !book.getPdfStorageKey().isBlank())
                || (book.getPdfUrl() != null && !book.getPdfUrl().isBlank());
        String effectivePdfUrl = (book.getPdfStorageKey() != null && !book.getPdfStorageKey().isBlank())
                ? "/api/v1/books/" + book.getId() + "/pdf"
                : book.getPdfUrl();

        return BookDTO.builder()
                .id(book.getId())
                .title(book.getTitle())
                .subtitle(book.getSubtitle())
                .isbn(book.getIsbn())
                .description(book.getDescription())
                .author(book.getAuthor())
                .genre(book.getGenre())
                .language(book.getLanguage())
                .publicationYear(book.getPublicationYear())
                .pageCount(book.getPageCount())
                .licenseType(book.getLicenseType())
                .sourcePlatform(book.getSourcePlatform())
                .sourceUrl(book.getSourceUrl())
                .pdfUrl(effectivePdfUrl)
                .hasDigitalPdf(hasPdf)
                .downloadCount(book.getDownloadCount() != null ? book.getDownloadCount() : 0L)
                .featured(Boolean.TRUE.equals(book.getFeatured()))
                .averageRating(book.getAverageRating() != null ? book.getAverageRating() : 0.0)
                .isAvailable(book.getIsAvailable())
                .publishedDate(EntityDateMapper.toDate(book.getPublishedDate()))
                .createdDate(EntityDateMapper.toDate(book.getCreatedDate()))
                .build();
    }
}
