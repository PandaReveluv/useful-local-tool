package com.localtool.text;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class TextTemplateServiceTest {

    @Autowired
    private TextTemplateService service;

    @Autowired
    private TextTemplateRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void clearTable() {
        jdbcTemplate.update("DELETE FROM text_template");
    }

    @Test
    void createTrimsTitleButPreservesCasing() {
        TextTemplate created = service.create("  My Greeting  ", "Hi");

        assertThat(created.title()).isEqualTo("My Greeting");
    }

    @Test
    void createRejectsNullTitle() {
        assertThatThrownBy(() -> service.create(null, "Hi"))
                .isInstanceOf(InvalidTemplateException.class);
    }

    @Test
    void createRejectsBlankTitle() {
        assertThatThrownBy(() -> service.create("   ", "Hi"))
                .isInstanceOf(InvalidTemplateException.class);
    }

    @Test
    void createAcceptsTitleOfOneCharacter() {
        TextTemplate created = service.create("A", "Hi");

        assertThat(created.title()).isEqualTo("A");
    }

    @Test
    void createAcceptsTitleOfOneHundredCharacters() {
        String title = "x".repeat(100);

        TextTemplate created = service.create(title, "Hi");

        assertThat(created.title()).isEqualTo(title);
    }

    @Test
    void createRejectsTitleOfOneHundredOneCharacters() {
        String title = "x".repeat(101);

        assertThatThrownBy(() -> service.create(title, "Hi"))
                .isInstanceOf(InvalidTemplateException.class);
    }

    @Test
    void createRejectsNullContent() {
        assertThatThrownBy(() -> service.create("Title", null))
                .isInstanceOf(InvalidTemplateException.class);
    }

    @Test
    void createRejectsBlankContent() {
        assertThatThrownBy(() -> service.create("Title", "   "))
                .isInstanceOf(InvalidTemplateException.class);
    }

    @Test
    void createRejectsDuplicateTitleIgnoringCase() {
        service.create("Greeting", "Hi");

        assertThatThrownBy(() -> service.create("GREETING", "Hello"))
                .isInstanceOf(InvalidTemplateException.class);
        assertThat(repository.findAll()).hasSize(1);
    }

    @Test
    void updateRejectsTitleUsedByAnotherTemplate() {
        TextTemplate first = service.create("Alpha", "One");
        service.create("Beta", "Two");

        assertThatThrownBy(() -> service.update(first.id(), "beta", "Changed"))
                .isInstanceOf(InvalidTemplateException.class);
    }

    @Test
    void updateAllowsKeepingOwnTitle() {
        TextTemplate existing = service.create("Greeting", "Hi");

        TextTemplate updated = service.update(existing.id(), "Greeting", "Hello {name}");

        assertThat(updated.title()).isEqualTo("Greeting");
        assertThat(updated.content()).isEqualTo("Hello {name}");
        assertThat(repository.findById(existing.id()))
                .contains(new TextTemplate(existing.id(), "Greeting", "Hello {name}"));
    }

    @Test
    void updateChangesOnlyContent() {
        TextTemplate existing = service.create("Greeting", "Hi");

        TextTemplate updated = service.update(existing.id(), "Greeting", "New body");

        assertThat(updated.title()).isEqualTo("Greeting");
        assertThat(updated.content()).isEqualTo("New body");
    }

    @Test
    void updateAllowsTitleWithOnlyDifferentCasing() {
        TextTemplate existing = service.create("greeting", "Hi");

        TextTemplate updated = service.update(existing.id(), "GREETING", "Hi");

        assertThat(updated.title()).isEqualTo("GREETING");
        assertThat(repository.findById(existing.id()))
                .contains(new TextTemplate(existing.id(), "GREETING", "Hi"));
    }

    @Test
    void updateWithMissingIdThrowsTemplateNotFound() {
        assertThatThrownBy(() -> service.update(UUID.randomUUID(), "Title", "Body"))
                .isInstanceOf(TemplateNotFoundException.class);
    }

    @Test
    void updateWithNullIdThrowsInvalidTemplate() {
        assertThatThrownBy(() -> service.update(null, "Title", "Body"))
                .isInstanceOf(InvalidTemplateException.class);
    }

    @Test
    void deleteRemovesTemplate() {
        TextTemplate existing = service.create("Greeting", "Hi");

        service.delete(existing.id());

        assertThat(repository.findAll()).isEmpty();
    }

    @Test
    void deleteWithMissingIdThrowsTemplateNotFound() {
        assertThatThrownBy(() -> service.delete(UUID.randomUUID()))
                .isInstanceOf(TemplateNotFoundException.class);
    }

    @Test
    void deleteWithNullIdThrowsInvalidTemplate() {
        assertThatThrownBy(() -> service.delete(null))
                .isInstanceOf(InvalidTemplateException.class);
    }

    @Test
    void variablesReturnsUniqueNamesInOrderOfFirstAppearance() {
        List<String> variables = service.variables("Hi {name}, {name} from {city}!");

        assertThat(variables).containsExactly("name", "city");
    }

    @Test
    void variablesTreatsNamesAsCaseSensitive() {
        List<String> variables = service.variables("{name} {Name} {NAME}");

        assertThat(variables).containsExactly("name", "Name", "NAME");
    }

    @Test
    void variablesReturnsEmptyListWhenNoPlaceholders() {
        assertThat(service.variables("Plain text")).isEmpty();
    }

    @Test
    void variablesRejectsNullContent() {
        assertThatThrownBy(() -> service.variables(null))
                .isInstanceOf(InvalidTemplateException.class);
    }

    @Test
    void variablesRejectsBlankContent() {
        assertThatThrownBy(() -> service.variables("  "))
                .isInstanceOf(InvalidTemplateException.class);
    }

    @Test
    void variablesRejectsUnclosedBrace() {
        assertThatThrownBy(() -> service.variables("Hi {x"))
                .isInstanceOf(InvalidTemplateException.class);
    }

    @Test
    void variablesRejectsStrayClosingBrace() {
        assertThatThrownBy(() -> service.variables("Hi x}"))
                .isInstanceOf(InvalidTemplateException.class);
    }

    @Test
    void variablesRejectsNameStartingWithDigit() {
        assertThatThrownBy(() -> service.variables("Hi {1x}"))
                .isInstanceOf(InvalidTemplateException.class);
    }

    @Test
    void renderFillsRepeatedVariableEverywhere() {
        TextTemplate template = service.create("Greeting", "Hi {name}, {name} from {city}.");

        String rendered = service.render(template.id(), Map.of("name", "Bob", "city", "Paris"));

        assertThat(rendered).isEqualTo("Hi Bob, Bob from Paris.");
    }

    @Test
    void renderReturnsContentUnchangedWhenNoPlaceholders() {
        TextTemplate template = service.create("Plain", "No variables here.");

        assertThat(service.render(template.id(), Map.of())).isEqualTo("No variables here.");
    }

    @Test
    void renderInsertsValuesContainingBracesLiterally() {
        TextTemplate template = service.create("Greeting", "Hi {name}.");

        String rendered = service.render(template.id(), Map.of("name", "{name}"));

        assertThat(rendered).isEqualTo("Hi {name}.");
    }

    @Test
    void renderInsertsValuesContainingDollarAndBackslashLiterally() {
        TextTemplate template = service.create("Greeting", "Hi {name}.");

        String rendered = service.render(template.id(), Map.of("name", "$100 \\ ok"));

        assertThat(rendered).isEqualTo("Hi $100 \\ ok.");
    }

    @Test
    void renderWithMissingIdThrowsTemplateNotFound() {
        assertThatThrownBy(() -> service.render(UUID.randomUUID(), Map.of()))
                .isInstanceOf(TemplateNotFoundException.class);
    }

    @Test
    void renderWithNullIdThrowsInvalidTemplate() {
        assertThatThrownBy(() -> service.render(null, Map.of()))
                .isInstanceOf(InvalidTemplateException.class);
    }

    @Test
    void renderWithNullValuesThrowsInvalidTemplate() {
        TextTemplate template = service.create("Greeting", "Hi {name}.");

        assertThatThrownBy(() -> service.render(template.id(), null))
                .isInstanceOf(InvalidTemplateException.class);
    }

    @Test
    void renderWithMissingValueThrowsInvalidTemplate() {
        TextTemplate template = service.create("Greeting", "Hi {name} from {city}.");

        assertThatThrownBy(() -> service.render(template.id(), Map.of("name", "Bob")))
                .isInstanceOf(InvalidTemplateException.class);
    }

    @Test
    void renderWithBlankValueThrowsInvalidTemplate() {
        TextTemplate template = service.create("Greeting", "Hi {name}.");

        assertThatThrownBy(() -> service.render(template.id(), Map.of("name", "   ")))
                .isInstanceOf(InvalidTemplateException.class);
    }

    @Test
    void renderWithExtraValueThrowsInvalidTemplate() {
        TextTemplate template = service.create("Greeting", "Hi {name}.");

        assertThatThrownBy(() ->
                service.render(template.id(), Map.of("name", "Bob", "extra", "value")))
                .isInstanceOf(InvalidTemplateException.class);
    }
}