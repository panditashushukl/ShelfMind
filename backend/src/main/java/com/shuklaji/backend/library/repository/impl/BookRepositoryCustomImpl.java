package com.shuklaji.backend.library.repository.impl;

import com.shuklaji.backend.auth.dto.UserDTO;
import com.shuklaji.backend.library.dto.BookDTO;
import com.shuklaji.backend.library.dto.BorrowDTO;
import com.shuklaji.backend.library.dto.CommentDTO;
import com.shuklaji.backend.library.dto.RatingDTO;
import com.shuklaji.backend.library.repository.BookRepositoryCustom;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;

@Repository
@Slf4j
public class BookRepositoryCustomImpl implements BookRepositoryCustom {

    private static final Map<String, String> SORT_COLUMNS = Map.ofEntries(
            Map.entry("title", "b.title"),
            Map.entry("author", "b.author"),
            Map.entry("isbn", "b.isbn"),
            Map.entry("genre", "b.genre"),
            Map.entry("createdDate", "b.created_date"),
            Map.entry("publishedDate", "b.published_date"),
            Map.entry("averageRating", "b.average_rating"),
            Map.entry("isAvailable", "b.is_available"),
            Map.entry("downloadCount", "b.download_count"),
            Map.entry("publicationYear", "b.publication_year"),
            Map.entry("pageCount", "b.page_count"),
            Map.entry("featured", "b.featured")
    );

    private final JdbcTemplate jdbcTemplate;

    @Autowired
    public BookRepositoryCustomImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Page<BookDTO> findAllBooksOptimized(Pageable pageable, String search) {
        return findBooksCatalog(pageable, search, null, null, null, null);
    }

    @Override
    public Page<BookDTO> findBooksCatalog(
            Pageable pageable,
            String search,
            String genre,
            String licenseType,
            Boolean availableOnly,
            Boolean hasPdf
    ) {
        List<Object> params = new ArrayList<>();
        List<String> predicates = new ArrayList<>();

        if (search != null && !search.trim().isEmpty()) {
            String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
            predicates.add("(LOWER(b.title) LIKE ? OR LOWER(b.author) LIKE ? OR LOWER(COALESCE(b.genre, '')) LIKE ? OR LOWER(COALESCE(b.license_type, '')) LIKE ?)");
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }

        if (genre != null && !genre.trim().isEmpty()) {
            predicates.add("LOWER(b.genre) = ?");
            params.add(genre.trim().toLowerCase(Locale.ROOT));
        }

        if (licenseType != null && !licenseType.trim().isEmpty()) {
            String normalized = licenseType.trim().toLowerCase(Locale.ROOT);
            if ("creative commons".equals(normalized) || "cc".equals(normalized)) {
                predicates.add("(LOWER(b.license_type) LIKE 'cc%' OR LOWER(b.license_type) LIKE '%open%')");
            } else {
                predicates.add("LOWER(b.license_type) = ?");
                params.add(normalized);
            }
        }

        if (Boolean.TRUE.equals(availableOnly)) {
            predicates.add("b.is_available = TRUE");
        }

        if (Boolean.TRUE.equals(hasPdf)) {
            predicates.add("((b.pdf_storage_key IS NOT NULL AND TRIM(b.pdf_storage_key) <> '') OR (b.pdf_url IS NOT NULL AND TRIM(b.pdf_url) <> ''))");
        }

        String whereClause = predicates.isEmpty() ? "" : " WHERE " + String.join(" AND ", predicates);

        String countSql = "SELECT COUNT(*) FROM _book b" + whereClause;
        Integer total = jdbcTemplate.queryForObject(countSql, Integer.class, params.toArray());

        String orderBy = resolveOrderBy(pageable);

        String sql = """
                SELECT b.id, b.title, b.subtitle, b.description, b.author, b.isbn,
                       b.is_available, b.published_date, b.average_rating,
                       b.genre, b.language, b.publication_year, b.page_count,
                       b.license_type, b.source_platform, b.source_url,
                       b.pdf_url, b.pdf_storage_key, b.download_count, b.featured,
                       b.created_date
                FROM _book b
                """ + whereClause + orderBy + " LIMIT ? OFFSET ?";

        List<Object> queryParams = new ArrayList<>(params);
        queryParams.add(pageable.getPageSize());
        queryParams.add((long) pageable.getPageNumber() * pageable.getPageSize());

        List<BookDTO> books = jdbcTemplate.query(sql, (rs, rowNum) -> mapBookRow(rs), queryParams.toArray());
        return new PageImpl<>(books, pageable, total != null ? total : 0);
    }

    @Override
    public Optional<BookDTO> findBookByIdOptimized(Integer bookId) {
        String sql = """
                SELECT
                    b.id,
                    b.title,
                    b.subtitle,
                    b.description,
                    b.author,
                    b.isbn,
                    b.is_available,
                    b.published_date,
                    b.average_rating,
                    b.genre,
                    b.language,
                    b.publication_year,
                    b.page_count,
                    b.license_type,
                    b.source_platform,
                    b.source_url,
                    b.pdf_url,
                    b.pdf_storage_key,
                    b.download_count,
                    b.featured,
                    b.created_date,
                    u.id as user_id,
                    u.first_name as user_first_name,
                    u.last_name as user_last_name,
                    cu.first_name as comment_user_first_name,
                    cu.last_name as comment_user_last_name,
                    c.content as comment_content,
                    r.score as rating_score,
                    r.user_id as rating_user_id,
                    bor.id as borrow_id,
                    bor.book_id as borrow_book_id,
                    bor.user_id as borrow_user_id,
                    bor.is_returned as borrow_is_returned,
                    bor.borrow_start_date as borrow_start_date,
                    bor.borrow_end_date as borrow_end_date
                FROM _book b
                LEFT JOIN _user u ON b.created_by = u.id
                LEFT JOIN _comment c ON c.book_id = b.id
                LEFT JOIN _user cu ON c.user_id = cu.id
                LEFT JOIN _rating r ON r.book_id = b.id
                LEFT JOIN _borrow bor ON bor.book_id = b.id AND bor.is_returned = false
                WHERE b.id = ?
                """;

        try {
            BookDTO book = jdbcTemplate.query(sql, rs -> {
                if (!rs.next()) {
                    return null;
                }

                BookDTO base = mapBookRow(rs);
                BookDTO.BookDTOBuilder builder = BookDTO.builder()
                        .id(base.getId())
                        .title(base.getTitle())
                        .subtitle(base.getSubtitle())
                        .description(base.getDescription())
                        .author(base.getAuthor())
                        .isbn(base.getIsbn())
                        .isAvailable(base.getIsAvailable())
                        .publishedDate(base.getPublishedDate())
                        .averageRating(base.getAverageRating())
                        .genre(base.getGenre())
                        .language(base.getLanguage())
                        .publicationYear(base.getPublicationYear())
                        .pageCount(base.getPageCount())
                        .licenseType(base.getLicenseType())
                        .sourcePlatform(base.getSourcePlatform())
                        .sourceUrl(base.getSourceUrl())
                        .pdfUrl(base.getPdfUrl())
                        .hasDigitalPdf(base.getHasDigitalPdf())
                        .downloadCount(base.getDownloadCount())
                        .featured(base.getFeatured())
                        .createdDate(base.getCreatedDate());

                Integer userId = rs.getObject("user_id", Integer.class);
                if (userId != null) {
                    String firstName = rs.getString("user_first_name");
                    String lastName = rs.getString("user_last_name");
                    builder.userDTO(UserDTO.builder()
                            .id(userId)
                            .fullName(formatFullName(firstName, lastName))
                            .build());
                }

                List<CommentDTO> comments = new ArrayList<>();
                List<RatingDTO> ratings = new ArrayList<>();
                BorrowDTO borrow = null;
                Set<String> addedComments = new HashSet<>();
                Set<Integer> addedRatings = new HashSet<>();

                do {
                    String commentContent = rs.getString("comment_content");
                    if (commentContent != null) {
                        String authorFullName = formatFullName(
                                rs.getString("comment_user_first_name"),
                                rs.getString("comment_user_last_name")
                        );
                        String commentKey = authorFullName + "||" + commentContent;
                        if (addedComments.add(commentKey)) {
                            comments.add(CommentDTO.builder()
                                    .authorFullName(authorFullName)
                                    .content(commentContent)
                                    .build());
                        }
                    }

                    Integer ratingUserId = rs.getObject("rating_user_id", Integer.class);
                    if (ratingUserId != null && addedRatings.add(ratingUserId)) {
                        ratings.add(RatingDTO.builder()
                                .score(rs.getInt("rating_score"))
                                .userId(ratingUserId)
                                .build());
                    }

                    if (borrow == null) {
                        Integer borrowBookId = rs.getObject("borrow_book_id", Integer.class);
                        if (borrowBookId != null) {
                            borrow = BorrowDTO.builder()
                                    .id(rs.getObject("borrow_id", Integer.class))
                                    .bookId(borrowBookId)
                                    .userId(rs.getInt("borrow_user_id"))
                                    .isReturned(rs.getBoolean("borrow_is_returned"))
                                    .borrowStartDate(rs.getDate("borrow_start_date"))
                                    .borrowEndDate(rs.getDate("borrow_end_date"))
                                    .build();
                        }
                    }
                } while (rs.next());

                return builder
                        .comments(comments.isEmpty() ? null : comments)
                        .ratings(ratings.isEmpty() ? null : ratings)
                        .borrow(borrow)
                        .build();
            }, bookId);

            return Optional.ofNullable(book);
        } catch (Exception e) {
            log.error("Error fetching book by ID: {}", bookId, e);
            return Optional.empty();
        }
    }

    private static String resolveOrderBy(Pageable pageable) {
        if (!pageable.getSort().isSorted()) {
            return " ORDER BY b.featured DESC, b.created_date DESC";
        }
        String clauses = pageable.getSort().stream()
                .map(order -> {
                    String column = SORT_COLUMNS.get(order.getProperty());
                    if (column == null) {
                        return null;
                    }
                    return column + (order.isAscending() ? " ASC" : " DESC");
                })
                .filter(Objects::nonNull)
                .collect(Collectors.joining(", "));
        return clauses.isEmpty() ? " ORDER BY b.created_date DESC" : " ORDER BY " + clauses;
    }

    private static BookDTO mapBookRow(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        String storageKey = rs.getString("pdf_storage_key");
        String rawPdfUrl = rs.getString("pdf_url");
        boolean hasPdf = (storageKey != null && !storageKey.isBlank()) || (rawPdfUrl != null && !rawPdfUrl.isBlank());
        String effectivePdfUrl = (storageKey != null && !storageKey.isBlank())
                ? "/api/v1/books/" + id + "/pdf"
                : rawPdfUrl;

        Double avg = rs.getObject("average_rating", Double.class);
        Long downloads = rs.getObject("download_count", Long.class);

        return BookDTO.builder()
                .id(id)
                .title(rs.getString("title"))
                .subtitle(rs.getString("subtitle"))
                .description(rs.getString("description"))
                .author(rs.getString("author"))
                .isbn(rs.getString("isbn"))
                .isAvailable(rs.getBoolean("is_available"))
                .publishedDate(rs.getDate("published_date"))
                .averageRating(avg != null ? avg : 0.0)
                .genre(rs.getString("genre"))
                .language(rs.getString("language"))
                .publicationYear(rs.getObject("publication_year", Integer.class))
                .pageCount(rs.getObject("page_count", Integer.class))
                .licenseType(rs.getString("license_type"))
                .sourcePlatform(rs.getString("source_platform"))
                .sourceUrl(rs.getString("source_url"))
                .pdfUrl(effectivePdfUrl)
                .hasDigitalPdf(hasPdf)
                .downloadCount(downloads != null ? downloads : 0L)
                .featured(Boolean.TRUE.equals(rs.getObject("featured", Boolean.class)))
                .createdDate(rs.getDate("created_date"))
                .build();
    }

    private static String formatFullName(String firstName, String lastName) {
        String first = firstName != null ? firstName.trim() : "";
        String last = lastName != null ? lastName.trim() : "";
        String combined = (first + " " + last).trim();
        return combined.isEmpty() ? "Reader" : combined;
    }
}
