package com.shuklaji.backend.it;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FlywayCatalogMigrationITTest {

    @Test
    void seedsSixteenRoyaltyFreeBooksWithDigitalPdfKeys() {
        try (PostgreSQLContainer<?> pg = new PostgreSQLContainer<>(DockerImageName.parse("postgres:18.1-alpine"))) {
            pg.start();

            Flyway.configure()
                    .dataSource(pg.getJdbcUrl(), pg.getUsername(), pg.getPassword())
                    .locations("classpath:db/migration")
                    .load()
                    .migrate();

            DriverManagerDataSource ds = new DriverManagerDataSource(pg.getJdbcUrl(), pg.getUsername(), pg.getPassword());
            JdbcTemplate jdbc = new JdbcTemplate(ds);

            Integer total = jdbc.queryForObject("SELECT COUNT(*) FROM _book", Integer.class);
            Integer withPdf = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM _book WHERE pdf_storage_key IS NOT NULL AND TRIM(pdf_storage_key) <> ''",
                    Integer.class);
            List<String> titles = jdbc.queryForList("SELECT title FROM _book ORDER BY id", String.class);

            assertThat(total).isEqualTo(16);
            assertThat(withPdf).isEqualTo(16);
            assertThat(titles).contains("Pro Git", "Think Python", "Frankenstein", "Pride and Prejudice", "Relativity: The Special and General Theory");
        }
    }
}
