package com.shuklaji.backend.library.service.impl;

import com.shuklaji.backend.ai.dto.BookAiView;
import com.shuklaji.backend.ai.service.AiCacheService;
import com.shuklaji.backend.auth.dto.UserDTO;
import com.shuklaji.backend.auth.entity.Role;
import com.shuklaji.backend.auth.entity.User;
import com.shuklaji.backend.auth.repository.UserRepository;
import com.shuklaji.backend.common.mapper.EntityDateMapper;
import com.shuklaji.backend.library.dto.*;
import com.shuklaji.backend.library.entity.Book;
import com.shuklaji.backend.library.entity.Borrow;
import com.shuklaji.backend.library.entity.Comment;
import com.shuklaji.backend.library.entity.Rating;
import com.shuklaji.backend.library.event.BookChangedEvent;
import com.shuklaji.backend.library.repository.BookRepository;
import com.shuklaji.backend.library.repository.BorrowRepository;
import com.shuklaji.backend.library.service.BookPdfService;
import com.shuklaji.backend.library.service.BookService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
public class BookServiceImpl implements BookService {

    private final BookRepository bookRepository;
    private final UserRepository userRepository;
    private final BorrowRepository borrowRepository;
    private final AiCacheService aiCacheService;
    private final ApplicationEventPublisher eventPublisher;
    private final BookPdfService bookPdfService;

    @Autowired
    public BookServiceImpl(BookRepository bookRepository,
                           UserRepository userRepository,
                           BorrowRepository borrowRepository,
                           AiCacheService aiCacheService,
                           ApplicationEventPublisher eventPublisher,
                           @Autowired(required = false) BookPdfService bookPdfService) {
        this.bookRepository = bookRepository;
        this.userRepository = userRepository;
        this.borrowRepository = borrowRepository;
        this.aiCacheService = aiCacheService;
        this.eventPublisher = eventPublisher;
        this.bookPdfService = bookPdfService;
    }

    public BookServiceImpl(BookRepository bookRepository,
                           UserRepository userRepository,
                           BorrowRepository borrowRepository,
                           AiCacheService aiCacheService,
                           ApplicationEventPublisher eventPublisher) {
        this(bookRepository, userRepository, borrowRepository, aiCacheService, eventPublisher, null);
    }

    @Override
    public long getTotalBookCount() {
        return bookRepository.count();
    }

    @Override
    public Page<BookDTO> getAllBooks(Pageable pageable, String search) {
        return bookRepository.findAllBooksOptimized(pageable, search);
    }

    @Override
    public Page<BookDTO> getCatalogBooks(Pageable pageable, String search, String genre, String licenseType, Boolean availableOnly, Boolean hasPdf) {
        return bookRepository.findBooksCatalog(pageable, search, genre, licenseType, availableOnly, hasPdf);
    }

    @Override
    public Optional<BookDTO> findBookById(Integer bookId) {
        return bookRepository.findBookByIdOptimized(bookId);
    }

    @Override
    @Transactional
    public BookDTO createBook(BookDTO bookDTO, String userEmail) {
        log.info("Creating book '{}' by user {}", bookDTO.getTitle(), userEmail);

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + userEmail));

        Book book = convertBookDTOToBookEntity(bookDTO);
        book.setCreatedBy(user);
        book.setIsAvailable(true);
        book.setDownloadCount(0L);
        if (book.getFeatured() == null) {
            book.setFeatured(false);
        }

        Book savedBook = bookRepository.save(book);

        aiCacheService.clear();
        eventPublisher.publishEvent(new BookChangedEvent(savedBook.getId(), BookChangedEvent.Type.CREATED));

        return convertBookEntityToBookDto(savedBook);
    }

    @Override
    @Transactional
    public BookDTO updateBook(Integer bookId, BookDTO bookDTO, String userEmail) {
        Book existing = bookRepository.findById(bookId)
                .orElseThrow(() -> new EntityNotFoundException("Book not found with id: " + bookId));
        User caller = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + userEmail));

        assertCanModify(existing, caller);

        existing.setTitle(bookDTO.getTitle());
        existing.setSubtitle(blankToNull(bookDTO.getSubtitle()));
        existing.setAuthor(bookDTO.getAuthor());
        existing.setIsbn(bookDTO.getIsbn());
        existing.setGenre(blankToNull(bookDTO.getGenre()));
        if (bookDTO.getDescription() != null) {
            existing.setDescription(bookDTO.getDescription());
        }
        existing.setLanguage(defaultIfBlank(bookDTO.getLanguage(), "English"));
        existing.setLicenseType(defaultIfBlank(bookDTO.getLicenseType(), "Public Domain"));
        existing.setSourcePlatform(defaultIfBlank(bookDTO.getSourcePlatform(), "Community Contribution"));
        existing.setSourceUrl(blankToNull(bookDTO.getSourceUrl()));
        if (bookDTO.getPdfUrl() != null && !bookDTO.getPdfUrl().isBlank()) {
            existing.setPdfUrl(bookDTO.getPdfUrl().trim());
        }
        existing.setPageCount(bookDTO.getPageCount());
        LocalDate pubDate = EntityDateMapper.toLocalDate(bookDTO.getPublishedDate());
        if (pubDate == null) {
            pubDate = bookDTO.getPublicationYear() != null
                    ? LocalDate.of(bookDTO.getPublicationYear(), 1, 1)
                    : LocalDate.now();
        }
        if (pubDate != null) {
            existing.setPublishedDate(pubDate);
        } else if (existing.getPublishedDate() == null) {
            existing.setPublishedDate(bookDTO.getPublicationYear() != null
                    ? LocalDate.of(bookDTO.getPublicationYear(), 1, 1)
                    : LocalDate.now());
        }
        existing.setPublicationYear(bookDTO.getPublicationYear() != null
                ? bookDTO.getPublicationYear()
                : (existing.getPublishedDate() != null ? existing.getPublishedDate().getYear() : existing.getPublicationYear()));
        if (bookDTO.getFeatured() != null) {
            existing.setFeatured(bookDTO.getFeatured());
        }

        Book saved = bookRepository.save(existing);
        aiCacheService.clear();
        eventPublisher.publishEvent(new BookChangedEvent(saved.getId(), BookChangedEvent.Type.UPDATED));

        return convertBookEntityToBookDto(saved);
    }

    @Override
    public void deleteBook(Integer bookId) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new EntityNotFoundException("Book not found with id: " + bookId));
        performDelete(book);
    }

    @Override
    @Transactional
    public void deleteBook(Integer bookId, String userEmail) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new EntityNotFoundException("Book not found with id: " + bookId));
        User caller = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + userEmail));
        assertCanModify(book, caller);
        performDelete(book);
    }

    private void performDelete(Book book) {
        Integer bookId = book.getId();
        String storageKey = book.getPdfStorageKey();
        bookRepository.delete(book);
        if (bookPdfService != null && storageKey != null) {
            bookPdfService.deleteStoredPdfIfDisk(storageKey);
        }
        log.info("Book with id: {} deleted", bookId);
        aiCacheService.clear();
        eventPublisher.publishEvent(new BookChangedEvent(bookId, BookChangedEvent.Type.DELETED));
    }

    @Override
    public List<BookDTO> getMyContributedBooks(String userEmail) {
        return bookRepository.findByCreatedByEmailOrderByCreatedDateDesc(userEmail).stream()
                .map(this::convertBookEntityToBookDto)
                .toList();
    }

    @Override
    public LibraryStatsDTO getLibraryStats() {
        long total = bookRepository.count();
        long available = bookRepository.countByIsAvailable(true);
        long digitalPdfs = bookRepository.countDigitalPdfBooks();
        long downloads = bookRepository.sumDownloadCount();
        long publicDomain = bookRepository.countPublicDomainBooks();
        long creativeCommons = bookRepository.countOpenLicenseBooks();
        return new LibraryStatsDTO(total, available, digitalPdfs, downloads, publicDomain, creativeCommons);
    }

    @Override
    public List<GenreCountDTO> getGenreCounts() {
        return bookRepository.findGenreCounts();
    }

    @Override
    @Transactional
    public BookDTO uploadPdf(Integer bookId, MultipartFile file, String userEmail) {
        if (bookPdfService == null) {
            throw new IllegalStateException("PDF storage service is unavailable");
        }
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new EntityNotFoundException("Book not found with id: " + bookId));
        User caller = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + userEmail));
        assertCanModify(book, caller);

        String previousKey = book.getPdfStorageKey();
        BookPdfService.StoredPdfResult stored = bookPdfService.storeUploadedPdf(bookId, file);

        book.setPdfStorageKey(stored.storageKey());
        book.setPdfUrl("/api/v1/books/" + bookId + "/pdf");
        if (book.getPageCount() == null || book.getPageCount() < 1) {
            book.setPageCount(stored.pageCount());
        }
        Book saved = bookRepository.save(book);

        if (previousKey != null && !previousKey.equals(stored.storageKey())) {
            bookPdfService.deleteStoredPdfIfDisk(previousKey);
        }

        aiCacheService.clear();
        eventPublisher.publishEvent(new BookChangedEvent(saved.getId(), BookChangedEvent.Type.UPDATED));

        return convertBookEntityToBookDto(saved);
    }

    @Override
    public Optional<Book> findEntityById(Integer bookId) {
        return bookRepository.findById(bookId);
    }

    @Override
    @Transactional
    public void recordPdfDownload(Integer bookId) {
        bookRepository.incrementDownloadCount(bookId);
    }

    @Override
    public List<BookAiView> getBooksAiOptimizedView(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return bookRepository.findAllAiViewsByIds(ids);
    }

    @Override
    public Page<BookAiView> findAiViewsByAuthor(String author, int limit) {
        return bookRepository.findAiViewsByAuthor(author, PageRequest.of(0, limit));
    }

    @Override
    public Page<BookAiView> findAiViewsByGenre(String genre, int limit) {
        return bookRepository.findAiViewsByGenre(genre, PageRequest.of(0, limit));
    }

    @Override
    public Page<BookAiView> findAiViewsByTitle(String title, int limit) {
        return bookRepository.findAiViewsByTitle(title, PageRequest.of(0, limit));
    }

    @Override
    public Page<BookAiView> findAvailableAiViews(int limit) {
        return bookRepository.findAvailableAiViews(PageRequest.of(0, limit));
    }

    @Override
    public long countAvailableBooks() {
        return bookRepository.countByIsAvailable(true);
    }

    @Override
    @Transactional
    public void updateExpiredBookStatus() {
        LocalDate cutoffDate = LocalDate.now().plusDays(1);
        List<Book> expiredBorrowBooks = bookRepository.findByBorrows_BorrowEndDateBeforeAndIsAvailableFalse(cutoffDate);

        if (expiredBorrowBooks.isEmpty()) {
            log.info("No expired books to update.");
            return;
        }

        int updatedCount = 0;

        for (Book book : expiredBorrowBooks) {
            Borrow activeBorrow = book.getBorrows()
                    .stream()
                    .filter(brw -> !brw.getIsReturned())
                    .findFirst()
                    .orElse(null);

            if (activeBorrow != null) {
                log.info("Returning '{}' (ID: {}) - borrow expired on {}",
                        book.getTitle(), book.getId(), activeBorrow.getBorrowEndDate());

                activeBorrow.setIsReturned(true);
                book.setIsAvailable(true);

                borrowRepository.save(activeBorrow);
                bookRepository.save(book);
                updatedCount++;
            } else {
                log.warn("Book '{}' (ID: {}) is unavailable but has no active borrows - fixing",
                        book.getTitle(), book.getId());
                book.setIsAvailable(true);
                bookRepository.save(book);
                updatedCount++;
            }
        }

        if (updatedCount > 0) {
            aiCacheService.clear();
            log.info("Updated {} books to available.", updatedCount);
        }
    }

    private static void assertCanModify(Book book, User caller) {
        boolean isOwner = book.getCreatedBy() != null && book.getCreatedBy().getId() != null
                && book.getCreatedBy().getId().equals(caller.getId());
        boolean isAdmin = caller.getRole() == Role.ADMIN;
        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("Only the book contributor or an administrator can modify this entry");
        }
    }

    private Book convertBookDTOToBookEntity(BookDTO bookDTO) {
        Book book = new Book();

        List<Comment> comments = Optional.ofNullable(bookDTO.getComments())
                .orElse(List.of())
                .stream()
                .map(commentDTO -> {
                    Comment comment = new Comment();
                    comment.setContent(commentDTO.getContent());
                    comment.setBook(book);
                    return comment;
                })
                .toList();

        LocalDate pubDate = EntityDateMapper.toLocalDate(bookDTO.getPublishedDate());
        if (pubDate == null) {
            pubDate = bookDTO.getPublicationYear() != null
                    ? LocalDate.of(bookDTO.getPublicationYear(), 1, 1)
                    : LocalDate.now();
        }
        book.setComments(comments);
        book.setAuthor(bookDTO.getAuthor());
        book.setTitle(bookDTO.getTitle());
        book.setSubtitle(blankToNull(bookDTO.getSubtitle()));
        book.setIsbn(bookDTO.getIsbn());
        book.setGenre(blankToNull(bookDTO.getGenre()));
        book.setDescription(bookDTO.getDescription());
        book.setLanguage(defaultIfBlank(bookDTO.getLanguage(), "English"));
        book.setLicenseType(defaultIfBlank(bookDTO.getLicenseType(), "Public Domain"));
        book.setSourcePlatform(defaultIfBlank(bookDTO.getSourcePlatform(), "Community Contribution"));
        book.setSourceUrl(blankToNull(bookDTO.getSourceUrl()));
        book.setPdfUrl(blankToNull(bookDTO.getPdfUrl()));
        book.setPageCount(bookDTO.getPageCount());
        book.setPublishedDate(pubDate);
        book.setPublicationYear(bookDTO.getPublicationYear() != null
                ? bookDTO.getPublicationYear()
                : (pubDate != null ? pubDate.getYear() : null));
        book.setAverageRating(0.0);
        book.setFeatured(Boolean.TRUE.equals(bookDTO.getFeatured()));

        return book;
    }

    private BookDTO convertBookEntityToBookDto(Book book) {
        boolean hasPdf = (book.getPdfStorageKey() != null && !book.getPdfStorageKey().isBlank())
                || (book.getPdfUrl() != null && !book.getPdfUrl().isBlank());
        String effectivePdfUrl = (book.getPdfStorageKey() != null && !book.getPdfStorageKey().isBlank())
                ? "/api/v1/books/" + book.getId() + "/pdf"
                : book.getPdfUrl();

        List<CommentDTO> commentDTOList = (book.getComments() != null) ? book.getComments()
                .stream()
                .map(c -> CommentDTO.builder()
                        .content(c.getContent())
                        .authorFullName(c.getUser() != null ? c.getUser().getFullName() : "Reader")
                        .build())
                .toList() : List.of();

        List<RatingDTO> ratingDTOList = (book.getRatings() != null) ? book.getRatings()
                .stream()
                .map(r -> RatingDTO.builder()
                        .score(r.getScore())
                        .userId(r.getUser() != null ? r.getUser().getId() : null)
                        .build())
                .toList() : List.of();

        BorrowDTO borrowDTO = Optional.ofNullable(book.getBorrows())
                .orElse(List.of())
                .stream()
                .filter(brw -> Boolean.FALSE.equals(brw.getIsReturned()))
                .findFirst()
                .map(brw -> BorrowDTO.builder()
                        .id(brw.getId())
                        .bookId(book.getId())
                        .userId(brw.getUser() != null ? brw.getUser().getId() : null)
                        .isReturned(brw.getIsReturned())
                        .borrowStartDate(EntityDateMapper.toDate(brw.getBorrowStartDate()))
                        .borrowEndDate(EntityDateMapper.toDate(brw.getBorrowEndDate()))
                        .build())
                .orElse(null);

        UserDTO userDto = null;
        if (book.getCreatedBy() != null) {
            userDto = UserDTO.builder()
                    .id(book.getCreatedBy().getId())
                    .fullName(book.getCreatedBy().getFullName())
                    .build();
        }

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
                .createdDate(EntityDateMapper.toDate(book.getCreatedDate()))
                .publishedDate(EntityDateMapper.toDate(book.getPublishedDate()))
                .comments(commentDTOList)
                .ratings(ratingDTOList)
                .borrow(borrowDTO)
                .averageRating(book.getAverageRating() != null ? book.getAverageRating() : 0.0)
                .userDTO(userDto)
                .isAvailable(book.getIsAvailable())
                .build();
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    private static String defaultIfBlank(String s, String fallback) {
        return (s == null || s.isBlank()) ? fallback : s.trim();
    }
}
