package com.shuklaji.backend.library.controller;

import com.shuklaji.backend.auth.entity.User;
import com.shuklaji.backend.common.dto.PageResponse;
import com.shuklaji.backend.library.dto.BookDTO;
import com.shuklaji.backend.library.dto.GenreCountDTO;
import com.shuklaji.backend.library.dto.LibraryStatsDTO;
import com.shuklaji.backend.library.entity.Book;
import com.shuklaji.backend.library.service.BookPdfService;
import com.shuklaji.backend.library.service.BookService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/v1/books")
@Slf4j
public class BookController {

    private final BookService bookService;
    private final BookPdfService bookPdfService;

    @Autowired
    public BookController(BookService bookService, @Autowired(required = false) BookPdfService bookPdfService) {
        this.bookService = bookService;
        this.bookPdfService = bookPdfService;
    }

    public BookController(BookService bookService) {
        this(bookService, null);
    }

    @GetMapping
    public PageResponse<BookDTO> getAllBooks(
            Pageable pageable,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) String licenseType,
            @RequestParam(required = false) Boolean availableOnly,
            @RequestParam(required = false) Boolean hasPdf
    ) {
        boolean hasExtraFilters = (genre != null && !genre.isBlank())
                || (licenseType != null && !licenseType.isBlank())
                || availableOnly != null
                || hasPdf != null;
        Page<BookDTO> page = hasExtraFilters
                ? bookService.getCatalogBooks(pageable, search, genre, licenseType, availableOnly, hasPdf)
                : bookService.getAllBooks(pageable, search);
        return PageResponse.of(page);
    }

    @GetMapping("/stats")
    public LibraryStatsDTO getStats() {
        return bookService.getLibraryStats();
    }

    @GetMapping("/genres")
    public List<GenreCountDTO> getGenres() {
        return bookService.getGenreCounts();
    }

    @GetMapping("/mine")
    public ResponseEntity<List<BookDTO>> getMyBooks(@AuthenticationPrincipal User currentUser) {
        if (currentUser == null || currentUser.getEmail() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(bookService.getMyContributedBooks(currentUser.getEmail()));
    }

    @GetMapping("/{bookId}")
    public ResponseEntity<BookDTO> getBook(@PathVariable Integer bookId) {
        return bookService.findBookById(bookId)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found"));
    }

    @PostMapping
    public ResponseEntity<BookDTO> createBook(
            @Valid @RequestBody BookDTO book,
            @AuthenticationPrincipal User currentUser
    ) {
        if (currentUser == null || currentUser.getEmail() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        BookDTO createdBook = bookService.createBook(book, currentUser.getEmail());
        return ResponseEntity.status(HttpStatus.CREATED).body(createdBook);
    }

    @PutMapping("/{bookId}")
    public ResponseEntity<BookDTO> updateBook(
            @PathVariable Integer bookId,
            @Valid @RequestBody BookDTO book,
            @AuthenticationPrincipal User currentUser
    ) {
        if (currentUser == null || currentUser.getEmail() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(bookService.updateBook(bookId, book, currentUser.getEmail()));
    }

    @DeleteMapping("/{bookId}")
    public ResponseEntity<Void> deleteBook(
            @PathVariable Integer bookId,
            @AuthenticationPrincipal User currentUser
    ) {
        if (currentUser == null || currentUser.getEmail() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        bookService.deleteBook(bookId, currentUser.getEmail());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{bookId}/pdf")
    public ResponseEntity<Resource> getBookPdf(
            @PathVariable Integer bookId,
            @RequestParam(defaultValue = "false") boolean download
    ) {
        Book book = bookService.findEntityById(bookId)
                .orElseThrow(() -> new EntityNotFoundException("Book not found with id: " + bookId));

        if (bookPdfService != null) {
            var loadedOpt = bookPdfService.loadPdf(book);
            if (loadedOpt.isPresent()) {
                if (download) {
                    bookService.recordPdfDownload(bookId);
                }
                BookPdfService.LoadedPdf pdf = loadedOpt.get();
                ContentDisposition disposition = (download ? ContentDisposition.attachment() : ContentDisposition.inline())
                        .filename(pdf.filename(), StandardCharsets.UTF_8)
                        .build();

                return ResponseEntity.ok()
                        .contentType(MediaType.APPLICATION_PDF)
                        .contentLength(pdf.contentLength())
                        .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                        .cacheControl(CacheControl.noCache())
                        .body(pdf.resource());
            }
        }

        if (book.getPdfUrl() != null && (book.getPdfUrl().startsWith("https://") || book.getPdfUrl().startsWith("http://"))) {
            if (download) {
                bookService.recordPdfDownload(bookId);
            }
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create(book.getPdfUrl()))
                    .build();
        }

        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No digital PDF edition is available for this book");
    }

    @PostMapping(value = "/{bookId}/pdf", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<BookDTO> uploadBookPdf(
            @PathVariable Integer bookId,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal User currentUser
    ) {
        if (currentUser == null || currentUser.getEmail() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(bookService.uploadPdf(bookId, file, currentUser.getEmail()));
    }
}
