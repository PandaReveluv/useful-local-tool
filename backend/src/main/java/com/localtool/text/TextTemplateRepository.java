package com.localtool.text;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

/**
 * JDBC persistence for {@link TextTemplate} backed by the {@code text_template} table.
 *
 * <p>Contains no validation or HTTP behavior; those belong to the service layer.</p>
 */
@Repository
public class TextTemplateRepository {

    private static final RowMapper<TextTemplate> ROW_MAPPER = (rs, rowNum) ->
            new TextTemplate(
                    rs.getObject("id", UUID.class),
                    rs.getString("title"),
                    rs.getString("content"));

    private final JdbcTemplate jdbcTemplate;

    public TextTemplateRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Returns all templates ordered by {@code title_key}.
     *
     * @return all templates, never null
     */
    public List<TextTemplate> findAll() {
        return jdbcTemplate.query(
                "SELECT id, title, content FROM text_template ORDER BY title_key",
                ROW_MAPPER);
    }

    /**
     * Finds a template by its identifier.
     *
     * @param id the template identifier
     * @return the template if present
     */
    public Optional<TextTemplate> findById(UUID id) {
        return jdbcTemplate.query(
                "SELECT id, title, content FROM text_template WHERE id = ?",
                ROW_MAPPER, id).stream().findFirst();
    }

    /**
     * Finds a template by its unique lowercase title key.
     *
     * @param titleKey the trimmed, lowercased title
     * @return the template if present
     */
    public Optional<TextTemplate> findByTitleKey(String titleKey) {
        return jdbcTemplate.query(
                "SELECT id, title, content FROM text_template WHERE title_key = ?",
                ROW_MAPPER, titleKey).stream().findFirst();
    }

    /**
     * Inserts a new template.
     *
     * @param id       the unique identifier
     * @param title    the trimmed title as typed
     * @param titleKey the trimmed, lowercased title used for uniqueness
     * @param content  the template body
     * @return the inserted template
     */
    public TextTemplate insert(UUID id, String title, String titleKey, String content) {
        jdbcTemplate.update(
                "INSERT INTO text_template (id, title, title_key, content) VALUES (?, ?, ?, ?)",
                id, title, titleKey, content);
        return new TextTemplate(id, title, content);
    }

    /**
     * Updates the title, title key and content of an existing template.
     *
     * @param id       the template identifier
     * @param title    the trimmed title as typed
     * @param titleKey the trimmed, lowercased title used for uniqueness
     * @param content  the template body
     * @return true if a row was updated, false if no template with the given id exists
     */
    public boolean update(UUID id, String title, String titleKey, String content) {
        return jdbcTemplate.update(
                "UPDATE text_template SET title = ?, title_key = ?, content = ? WHERE id = ?",
                title, titleKey, content, id) > 0;
    }

    /**
     * Deletes a template by its identifier.
     *
     * @param id the template identifier
     * @return true if a row was deleted, false if no template with the given id exists
     */
    public boolean deleteById(UUID id) {
        return jdbcTemplate.update("DELETE FROM text_template WHERE id = ?", id) > 0;
    }
}