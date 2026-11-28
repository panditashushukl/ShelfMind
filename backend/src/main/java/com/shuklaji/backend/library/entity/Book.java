package com.shuklaji.backend.library.entity;

import com.shuklaji.backend.auth.entity.User;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "_book", indexes = {
        @Index(name = "idx_book_title", columnList = "title"),
        @Index(name = "idx_book_author", columnList = "author"),
        @Index(name = "idx_book_isbn", columnList = "isbn"),
        @Index(name = "idx_book_is_available", columnList = "isAvailable"),
        @Index(name = "idx_book_genre", columnList = "genre"),
        @Index(name = "idx_book_license_type", columnList = "licenseType"),
        @Index(name = "idx_book_featured", columnList = "featured"),
        @Index(name = "idx_book_created_date", columnList = "createdDate"),
        @Index(name = "idx_book_title_author", columnList = "title, author"),
        @Index(name = "idx_book_available_genre", columnList = "isAvailable, genre")
})
public class Book {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(length = 255)
    private String subtitle;

    @Column(unique = true, length = 32)
    private String isbn;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false, length = 255)
    private String author;

    @Column(length = 100)
    private String genre;

    @Builder.Default
    @Column(nullable = false, length = 60)
    private String language = "English";

    private Integer publicationYear;

    private Integer pageCount;

    @Builder.Default
    @Column(nullable = false, length = 100)
    private String licenseType = "Public Domain";

    @Builder.Default
    @Column(nullable = false, length = 120)
    private String sourcePlatform = "ShelfMind Archive";

    @Column(length = 500)
    private String sourceUrl;

    @Column(length = 500)
    private String pdfUrl;

    @Column(length = 255)
    private String pdfStorageKey;

    @Builder.Default
    @Column(nullable = false)
    private Long downloadCount = 0L;

    @Builder.Default
    @Column(nullable = false)
    private Boolean featured = false;

    @CreationTimestamp
    private LocalDateTime createdDate;

    @UpdateTimestamp
    private LocalDateTime updatedDate;

    // Represents the book's real-world publication date
    private LocalDate publishedDate;

    @OneToMany(mappedBy = "book", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Comment> comments;

    @OneToMany(mappedBy = "book", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Rating> ratings;

    @OneToMany(mappedBy = "book", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Borrow> borrows;

    @OneToMany(mappedBy = "book", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Bookmark> bookmarks;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    private Double averageRating;

    @Builder.Default
    @Column(nullable = false)
    private Boolean isAvailable = true;
}
