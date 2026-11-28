package com.shuklaji.backend.it;

import com.shuklaji.backend.auth.entity.Role;
import com.shuklaji.backend.auth.entity.User;
import com.shuklaji.backend.auth.repository.UserRepository;
import com.shuklaji.backend.auth.service.JwtService;
import com.shuklaji.backend.library.entity.Book;
import com.shuklaji.backend.library.repository.BookRepository;
import com.shuklaji.backend.support.TestcontainersConfiguration;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ShelfMindCatalogITTest {

    @Autowired MockMvc mockMvc;
    @Autowired BookRepository bookRepository;
    @Autowired UserRepository userRepository;
    @Autowired JwtService jwtService;

    private User owner;
    private User otherUser;
    private Book frankenstein;

    @BeforeEach
    void setup() {
        bookRepository.deleteAll();
        userRepository.deleteAll();

        owner = userRepository.save(User.builder()
                .firstName("Mary").lastName("Reader")
                .email("owner@shelfmind.org").password("secret").role(Role.USER).build());
        otherUser = userRepository.save(User.builder()
                .firstName("Other").lastName("Reader")
                .email("other@shelfmind.org").password("secret").role(Role.USER).build());

        frankenstein = bookRepository.save(Book.builder()
                .title("Frankenstein")
                .subtitle("Or, The Modern Prometheus")
                .author("Mary Shelley")
                .isbn("PG-00084")
                .genre("Classic Fiction")
                .language("English")
                .publicationYear(1818)
                .pageCount(280)
                .licenseType("Public Domain")
                .sourcePlatform("Project Gutenberg")
                .sourceUrl("https://www.gutenberg.org/ebooks/84")
                .pdfStorageKey("frankenstein.pdf")
                .pdfUrl("/api/v1/books/1/pdf")
                .downloadCount(0L)
                .featured(true)
                .isAvailable(true)
                .publishedDate(LocalDate.of(1818, 1, 1))
                .createdDate(LocalDateTime.now())
                .createdBy(owner)
                .build());
    }

    @Test
    void streamsCuratedPdfAndTracksDownloads() throws Exception {
        mockMvc.perform(head("/api/v1/books/{id}/pdf", frankenstein.getId()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));

        byte[] body = mockMvc.perform(get("/api/v1/books/{id}/pdf", frankenstein.getId()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("inline")))
                .andReturn().getResponse().getContentAsByteArray();

        assertThat(new String(body, 0, 5)).isEqualTo("%PDF-");

        mockMvc.perform(get("/api/v1/books/{id}/pdf", frankenstein.getId()).param("download", "true"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("attachment")));

        Book updated = bookRepository.findById(frankenstein.getId()).orElseThrow();
        assertThat(updated.getDownloadCount()).isEqualTo(1L);
    }

    @Test
    void enforcesOwnershipOnUpdateAndDeleteWithProblemDetail() throws Exception {
        String otherJwt = jwtService.generateToken(otherUser.getEmail(), "USER");
        String ownerJwt = jwtService.generateToken(owner.getEmail(), "USER");

        String updatePayload = """
                {
                  "title": "Frankenstein (1818)",
                  "author": "Mary Shelley",
                  "isbn": "PG-00084",
                  "genre": "Classic Fiction",
                  "licenseType": "Public Domain"
                }
                """;

        mockMvc.perform(put("/api/v1/books/{id}", frankenstein.getId())
                        .header("Authorization", "Bearer " + otherJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Access Denied"));

        mockMvc.perform(put("/api/v1/books/{id}", frankenstein.getId())
                        .header("Authorization", "Bearer " + ownerJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Frankenstein (1818)"));

        mockMvc.perform(delete("/api/v1/books/{id}", frankenstein.getId())
                        .header("Authorization", "Bearer " + otherJwt))
                .andExpect(status().isForbidden());
    }

    @Test
    void bookmarksAndPdfUploadWorkflowsSucceed() throws Exception {
        String ownerJwt = jwtService.generateToken(owner.getEmail(), "USER");

        mockMvc.perform(post("/api/v1/bookmarks/{id}", frankenstein.getId())
                        .header("Authorization", "Bearer " + ownerJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookmarked").value(true));

        mockMvc.perform(get("/api/v1/bookmarks")
                        .header("Authorization", "Bearer " + ownerJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Frankenstein"));

        byte[] pdfBytes;
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            doc.addPage(new PDPage());
            doc.addPage(new PDPage());
            doc.save(out);
            pdfBytes = out.toByteArray();
        }

        MockMultipartFile upload = new MockMultipartFile("file", "edition.pdf", "application/pdf", pdfBytes);
        mockMvc.perform(multipart("/api/v1/books/{id}/pdf", frankenstein.getId())
                        .file(upload)
                        .header("Authorization", "Bearer " + ownerJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasDigitalPdf").value(true));

        mockMvc.perform(get("/api/v1/books/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBooks").value(1))
                .andExpect(jsonPath("$.digitalPdfBooks").value(1));
    }
}
