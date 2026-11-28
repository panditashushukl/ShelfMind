package com.shuklaji.backend.library.dto;

import com.shuklaji.backend.auth.dto.UserDTO;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookDTO {
    private Integer id;

    @NotBlank(message = "Title is required")
    @Size(max = 255, message = "Title must not exceed 255 characters")
    private String title;

    @Size(max = 255, message = "Subtitle must not exceed 255 characters")
    private String subtitle;

    @NotBlank(message = "ISBN or catalog identifier is required")
    @Size(max = 32, message = "ISBN must not exceed 32 characters")
    private String isbn;

    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;

    @NotBlank(message = "Author is required")
    @Size(max = 255, message = "Author must not exceed 255 characters")
    private String author;

    @Size(max = 100, message = "Genre must not exceed 100 characters")
    private String genre;

    @Size(max = 60, message = "Language must not exceed 60 characters")
    private String language;

    @Min(value = 1, message = "Publication year must be positive")
    @Max(value = 2100, message = "Publication year must be 2100 or earlier")
    private Integer publicationYear;

    @Min(value = 1, message = "Page count must be at least 1")
    @Max(value = 20000, message = "Page count must not exceed 20000")
    private Integer pageCount;

    @Size(max = 100, message = "License type must not exceed 100 characters")
    private String licenseType;

    @Size(max = 120, message = "Source platform must not exceed 120 characters")
    private String sourcePlatform;

    @Size(max = 500, message = "Source URL must not exceed 500 characters")
    private String sourceUrl;

    @Size(max = 500, message = "PDF URL must not exceed 500 characters")
    private String pdfUrl;

    private Boolean hasDigitalPdf;
    private Long downloadCount;
    private Boolean featured;

    private Date createdDate;
    private Date publishedDate;
    private List<CommentDTO> comments;
    private List<RatingDTO> ratings;
    private BorrowDTO borrow;
    private Double averageRating;
    private UserDTO userDTO;
    private Boolean isAvailable;
}
