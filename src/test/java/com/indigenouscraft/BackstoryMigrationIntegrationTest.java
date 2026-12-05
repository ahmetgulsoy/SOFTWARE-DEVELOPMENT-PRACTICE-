package com.indigenouscraft;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import javax.sql.DataSource;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class BackstoryMigrationIntegrationTest {

    @Autowired private DataSource dataSource;

    @Test
    void migratesExistingTextAndRetainsLegacyColumn() throws Exception {
        String schema = "backstory_test_" + UUID.randomUUID().toString().replace("-", "");
        Flyway backstoryMigration = Flyway.configure().dataSource(dataSource).defaultSchema(schema)
                .target("8").load();
        String original = "  First line\nİkinci satır\t ";
        LocalDateTime createdAt = LocalDateTime.of(2020, 1, 2, 3, 4, 5);

        try {
            Flyway.configure().dataSource(dataSource).defaultSchema(schema).target("7").load().migrate();
            try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
                statement.executeUpdate("""
                        INSERT INTO %s.users (id, name, surname, email, password, created_at)
                        VALUES (101, 'Owner', 'Test', 'migration@example.invalid', 'unused', CURRENT_TIMESTAMP)
                        """.formatted(schema));
                try (var insert = connection.prepareStatement("""
                        INSERT INTO %s.craft (id, title, description, backstory, user_id, created_at, is_active)
                        VALUES (?, 'Basket', 'Description', ?, 101, ?, FALSE)
                        """.formatted(schema))) {
                    String[] legacyValues = {original, "", " \t\n", null};
                    for (int index = 0; index < legacyValues.length; index++) {
                        insert.setLong(1, index + 1);
                        insert.setString(2, legacyValues[index]);
                        insert.setObject(3, createdAt);
                        insert.executeUpdate();
                    }
                }
            }

            assertThat(backstoryMigration.migrate().migrationsExecuted).isEqualTo(1);
            try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
                try (var rows = statement.executeQuery("SELECT * FROM " + schema + ".backstory")) {
                    assertThat(rows.next()).isTrue();
                    assertThat(rows.getLong("craft_id")).isEqualTo(1);
                    assertThat(rows.getLong("user_id")).isEqualTo(101);
                    assertThat(rows.getString("content")).isEqualTo(original);
                    assertThat(rows.getObject("created_at", LocalDateTime.class)).isEqualTo(createdAt);
                    assertThat(rows.next()).isFalse();
                }
                try (var rows = statement.executeQuery("SELECT backstory FROM " + schema + ".craft ORDER BY id")) {
                    assertThat(rows.next()).isTrue();
                    assertThat(rows.getString(1)).isEqualTo(original);
                    assertThat(rows.next()).isTrue();
                    assertThat(rows.getString(1)).isEmpty();
                    assertThat(rows.next()).isTrue();
                    assertThat(rows.getString(1)).isEqualTo(" \t\n");
                    assertThat(rows.next()).isTrue();
                    assertThat(rows.getString(1)).isNull();
                    assertThat(rows.next()).isFalse();
                }
            }
        } finally {
            try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
                statement.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
            }
        }
    }
}
