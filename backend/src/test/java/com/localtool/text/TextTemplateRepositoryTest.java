package com.localtool.text;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class TextTemplateRepositoryTest {

    @Autowired
    private TextTemplateRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void clearTable() {
        jdbcTemplate.update("DELETE FROM text_template");
    }

    @Test
    void insertThenFindByIdReturnsTemplate() {
        UUID id = UUID.randomUUID();

        TextTemplate inserted = repository.insert(id, "Greeting", "greeting", "Hi {name}");

        assertThat(inserted).isEqualTo(new TextTemplate(id, "Greeting", "Hi {name}"));

        Optional<TextTemplate> found = repository.findById(id);

        assertThat(found).contains(new TextTemplate(id, "Greeting", "Hi {name}"));
    }

    @Test
    void findByTitleKeyReturnsTemplate() {
        UUID id = UUID.randomUUID();
        repository.insert(id, "Greeting", "greeting", "Hi {name}");

        Optional<TextTemplate> found = repository.findByTitleKey("greeting");

        assertThat(found).contains(new TextTemplate(id, "Greeting", "Hi {name}"));
    }

    @Test
    void findAllReturnsEmptyListWhenTableIsEmpty() {
        assertThat(repository.findAll()).isEmpty();
    }

    @Test
    void findAllIsOrderedByTitleKey() {
        repository.insert(UUID.randomUUID(), "beta", "beta", "B");
        repository.insert(UUID.randomUUID(), "Alpha", "alpha", "A");
        repository.insert(UUID.randomUUID(), "gamma", "gamma", "C");

        List<String> titles = repository.findAll().stream()
                .map(TextTemplate::title)
                .toList();

        assertThat(titles).containsExactly("Alpha", "beta", "gamma");
    }

    @Test
    void updateChangesTitleAndContent() {
        UUID id = UUID.randomUUID();
        repository.insert(id, "Old Title", "old title", "Old");

        boolean updated = repository.update(id, "New Title", "new title", "New {name}");

        assertThat(updated).isTrue();
        assertThat(repository.findById(id))
                .contains(new TextTemplate(id, "New Title", "New {name}"));
    }

    @Test
    void updateReturnsFalseForMissingId() {
        assertThat(repository.update(UUID.randomUUID(), "Title", "title", "Body")).isFalse();
    }

    @Test
    void deleteByIdRemovesTemplate() {
        UUID id = UUID.randomUUID();
        repository.insert(id, "Greeting", "greeting", "Hi");

        assertThat(repository.deleteById(id)).isTrue();
        assertThat(repository.findById(id)).isEmpty();
    }

    @Test
    void deleteByIdReturnsFalseForMissingId() {
        assertThat(repository.deleteById(UUID.randomUUID())).isFalse();
    }

    @Test
    void findByIdReturnsEmptyForMissingId() {
        assertThat(repository.findById(UUID.randomUUID())).isEmpty();
    }

    @Test
    void findByTitleKeyReturnsEmptyForMissingKey() {
        assertThat(repository.findByTitleKey("missing")).isEmpty();
    }

    @Test
    void titleCasingIsPreserved() {
        UUID id = UUID.randomUUID();
        repository.insert(id, "My MixedCase Title", "my mixedcase title", "Body");

        Optional<TextTemplate> found = repository.findById(id);

        assertThat(found).isPresent();
        assertThat(found.get().title()).isEqualTo("My MixedCase Title");
    }

    @Test
    void duplicateTitleKeyIsRejectedByDatabase() {
        repository.insert(UUID.randomUUID(), "Greeting", "greeting", "Hi");
        UUID id = UUID.randomUUID();
        assertThatThrownBy(() ->
                repository.insert(id, "GREETING", "greeting", "Hello"))
                .isInstanceOf(DuplicateKeyException.class);

        assertThat(repository.findAll()).hasSize(1);
    }
}