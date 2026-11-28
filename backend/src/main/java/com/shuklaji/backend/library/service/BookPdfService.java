package com.shuklaji.backend.library.service;

import com.shuklaji.backend.library.entity.Book;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Manages royalty-free digital PDF storage, safe streaming, Apache PDFBox validation,
 * page-count detection, and text extraction for AI vector indexing.
 */
@Service
@Slf4j
public class BookPdfService {

    private static final byte[] PDF_MAGIC = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final long MAX_PDF_BYTES = 25L * 1024L * 1024L;
    private static final int INDEX_MAX_PAGES = 5;

    private final Path storageDir;

    public BookPdfService(@Value("${app.storage.pdf-dir:data/pdfs}") String pdfDir) {
        this.storageDir = Path.of(pdfDir).toAbsolutePath().normalize();
    }

    public record LoadedPdf(Resource resource, String filename, long contentLength) {}

    public record StoredPdfResult(String storageKey, int pageCount) {}

    public Optional<LoadedPdf> loadPdf(Book book) {
        String key = book.getPdfStorageKey();
        if (key == null || key.isBlank()) {
            return Optional.empty();
        }

        String safeFilename = slugFilename(book.getTitle()) + ".pdf";

        // 1. Uploaded / local filesystem PDFs
        Path diskFile = resolveSafeStoragePath(key);
        if (diskFile != null && Files.isRegularFile(diskFile)) {
            try {
                byte[] bytes = Files.readAllBytes(diskFile);
                return Optional.of(new LoadedPdf(new ByteArrayResource(bytes), safeFilename, bytes.length));
            } catch (IOException e) {
                log.warn("Failed reading stored PDF '{}' for book {}: {}", key, book.getId(), e.getMessage());
            }
        }

        // 2. Curated classpath catalog PDFs
        String sanitizedKey = sanitizeKey(key);
        if (sanitizedKey != null) {
            ClassPathResource resource = new ClassPathResource("catalog-pdfs/" + sanitizedKey);
            if (resource.exists()) {
                try (InputStream in = resource.getInputStream()) {
                    byte[] bytes = in.readAllBytes();
                    return Optional.of(new LoadedPdf(new ByteArrayResource(bytes), safeFilename, bytes.length));
                } catch (IOException e) {
                    log.warn("Failed reading bundled PDF '{}' for book {}: {}", sanitizedKey, book.getId(), e.getMessage());
                }
            }
        }

        return Optional.empty();
    }

    public StoredPdfResult storeUploadedPdf(Integer bookId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("A non-empty PDF file is required");
        }
        if (file.getSize() > MAX_PDF_BYTES) {
            throw new IllegalArgumentException("PDF file must not exceed 25 MB");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new IllegalStateException("Could not read uploaded PDF file", e);
        }

        if (!hasPdfMagicHeader(bytes)) {
            throw new IllegalArgumentException("Uploaded file is not a valid PDF document");
        }

        int pageCount;
        try (PDDocument doc = Loader.loadPDF(bytes)) {
            pageCount = doc.getNumberOfPages();
            if (pageCount < 1) {
                throw new IllegalArgumentException("Uploaded PDF contains no pages");
            }
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (IOException e) {
            throw new IllegalArgumentException("Uploaded file is corrupted or unreadable as PDF", e);
        }

        String storageKey = "book-" + bookId + "-" + UUID.randomUUID().toString().substring(0, 8) + ".pdf";
        try {
            Files.createDirectories(storageDir);
            Path target = resolveSafeStoragePath(storageKey);
            if (target == null) {
                throw new IllegalStateException("Invalid storage path");
            }
            Files.write(target, bytes);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to persist PDF file", e);
        }

        return new StoredPdfResult(storageKey, pageCount);
    }

    public String extractSearchableExcerpt(Book book, int maxChars) {
        if (maxChars <= 0) {
            return "";
        }
        Optional<LoadedPdf> loaded = loadPdf(book);
        if (loaded.isEmpty()) {
            return "";
        }
        try (PDDocument doc = Loader.loadPDF(loaded.get().resource().getContentAsByteArray())) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setStartPage(1);
            stripper.setEndPage(Math.min(INDEX_MAX_PAGES, doc.getNumberOfPages()));
            String raw = stripper.getText(doc);
            if (raw == null || raw.isBlank()) {
                return "";
            }
            String collapsed = raw.replaceAll("\\s+", " ").trim();
            return collapsed.length() > maxChars ? collapsed.substring(0, maxChars) : collapsed;
        } catch (Exception e) {
            log.debug("Could not extract PDF text for book {}: {}", book.getId(), e.getMessage());
            return "";
        }
    }

    public void deleteStoredPdfIfDisk(String storageKey) {
        Path diskFile = resolveSafeStoragePath(storageKey);
        if (diskFile != null) {
            try {
                Files.deleteIfExists(diskFile);
            } catch (IOException e) {
                log.warn("Failed deleting PDF '{}': {}", storageKey, e.getMessage());
            }
        }
    }

    private Path resolveSafeStoragePath(String key) {
        String clean = sanitizeKey(key);
        if (clean == null) {
            return null;
        }
        Path candidate = storageDir.resolve(clean).normalize();
        return candidate.startsWith(storageDir) ? candidate : null;
    }

    private static String sanitizeKey(String key) {
        if (key == null || key.isBlank()) {
            return null;
        }
        String trimmed = key.trim();
        if (trimmed.contains("..") || trimmed.contains("/") || trimmed.contains("\\")) {
            return null;
        }
        return trimmed;
    }

    private static boolean hasPdfMagicHeader(byte[] bytes) {
        if (bytes.length < PDF_MAGIC.length) {
            return false;
        }
        for (int i = 0; i < PDF_MAGIC.length; i++) {
            if (bytes[i] != PDF_MAGIC[i]) {
                return false;
            }
        }
        return true;
    }

    static String slugFilename(String title) {
        if (title == null || title.isBlank()) {
            return "shelfmind-edition";
        }
        String slug = title.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        return slug.isEmpty() ? "shelfmind-edition" : slug;
    }
}
