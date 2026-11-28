package com.shuklaji.backend.library.service;

import com.shuklaji.backend.library.entity.Book;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BookPdfServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void loadsCuratedClasspathPdfAndExtractsSearchableExcerpt() {
        BookPdfService service = new BookPdfService(tempDir.toString());
        Book book = Book.builder()
                .id(7)
                .title("Frankenstein")
                .pdfStorageKey("frankenstein.pdf")
                .build();

        var loaded = service.loadPdf(book);
        assertThat(loaded).isPresent();
        assertThat(loaded.get().filename()).isEqualTo("frankenstein.pdf");
        assertThat(loaded.get().contentLength()).isGreaterThan(500);

        String excerpt = service.extractSearchableExcerpt(book, 500);
        assertThat(excerpt).contains("Frankenstein").contains("Public Domain");
    }

    @Test
    void rejectsPathTraversalStorageKey() {
        BookPdfService service = new BookPdfService(tempDir.toString());
        Book book = Book.builder().id(1).title("Evil").pdfStorageKey("../../etc/passwd").build();

        assertThat(service.loadPdf(book)).isEmpty();
    }

    @Test
    void storesValidUploadedPdfAndDetectsPageCount() throws Exception {
        BookPdfService service = new BookPdfService(tempDir.toString());
        byte[] pdfBytes = createSamplePdf("ShelfMind Test Edition", 2);

        MockMultipartFile file = new MockMultipartFile(
                "file", "sample.pdf", "application/pdf", pdfBytes);

        var result = service.storeUploadedPdf(42, file);
        assertThat(result.storageKey()).startsWith("book-42-").endsWith(".pdf");
        assertThat(result.pageCount()).isEqualTo(2);

        Book storedBook = Book.builder()
                .id(42)
                .title("Sample Book")
                .pdfStorageKey(result.storageKey())
                .build();
        assertThat(service.loadPdf(storedBook)).isPresent();
        assertThat(service.extractSearchableExcerpt(storedBook, 400)).contains("ShelfMind Test Edition");
    }

    @Test
    void rejectsNonPdfBytes() {
        BookPdfService service = new BookPdfService(tempDir.toString());
        MockMultipartFile fake = new MockMultipartFile(
                "file", "fake.pdf", "application/pdf", "not-a-pdf".getBytes());

        assertThatThrownBy(() -> service.storeUploadedPdf(1, fake))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("valid PDF");
    }

    private static byte[] createSamplePdf(String text, int pages) throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            for (int i = 0; i < pages; i++) {
                PDPage page = new PDPage();
                doc.addPage(page);
                if (i == 0) {
                    try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                        cs.beginText();
                        cs.setFont(font, 12);
                        cs.newLineAtOffset(50, 700);
                        cs.showText(text);
                        cs.endText();
                    }
                }
            }
            doc.save(out);
            return out.toByteArray();
        }
    }
}
