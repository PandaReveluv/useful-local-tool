package com.localtool.text;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/**
 * Validation and placeholder rendering for {@link TextTemplate}.
 *
 * <p>A placeholder has the form {@code {name}} where {@code name} starts with an
 * ASCII letter and continues with ASCII letters, digits or underscores. Names are
 * case-sensitive. After removing every valid placeholder match, any brace left in
 * the content is rejected as malformed.</p>
 */
@Service
public class TextTemplateService {

    /** Matches a single valid placeholder and captures its name. */
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([A-Za-z][A-Za-z0-9_]*)\\}");

    /** Maximum length of a trimmed title. */
    private static final int MAX_TITLE_LENGTH = 100;

    private final TextTemplateRepository repository;

    public TextTemplateService(TextTemplateRepository repository) {
        this.repository = repository;
    }

    /**
     * Returns all templates ordered by their case-insensitive title.
     *
     * @return all templates, never null
     */
    public List<TextTemplate> list() {
        return repository.findAll();
    }

    /**
     * Creates a template after validating its title and content.
     *
     * @param title   the title, trimmed; required, 1-100 characters
     * @param content the body; required, non-blank, with well-formed placeholders
     * @return the created template with its generated identifier
     * @throws InvalidTemplateException if validation or uniqueness fails
     */
    public TextTemplate create(String title, String content) {
        String trimmedTitle = validatedTitle(title);
        String validatedContent = validatedContent(content);
        String titleKey = titleKey(trimmedTitle);
        requireUniqueTitle(titleKey, null);
        try {
            return repository.insert(UUID.randomUUID(), trimmedTitle, titleKey, validatedContent);
        } catch (DuplicateKeyException exception) {
            throw new InvalidTemplateException("A template with this title already exists.");
        }
    }

    /**
     * Updates the title and content of an existing template.
     *
     * @param id      the identifier of the template to update
     * @param title   the new title, trimmed; required, 1-100 characters
     * @param content the new body; required, non-blank, with well-formed placeholders
     * @return the updated template
     * @throws TemplateNotFoundException if no template has the given identifier
     * @throws InvalidTemplateException  if validation or uniqueness fails
     */
    public TextTemplate update(UUID id, String title, String content) {
        requireTemplate(id);
        String trimmedTitle = validatedTitle(title);
        String validatedContent = validatedContent(content);
        String titleKey = titleKey(trimmedTitle);
        requireUniqueTitle(titleKey, id);
        try {
            repository.update(id, trimmedTitle, titleKey, validatedContent);
        } catch (DuplicateKeyException exception) {
            throw new InvalidTemplateException("A template with this title already exists.");
        }
        return new TextTemplate(id, trimmedTitle, validatedContent);
    }

    /**
     * Deletes a template.
     *
     * @param id the identifier of the template to delete
     * @throws TemplateNotFoundException if no template has the given identifier
     */
    public void delete(UUID id) {
        requireTemplate(id);
        repository.deleteById(id);
    }

    /**
     * Returns the unique placeholder names in a content string, in order of first
     * appearance. Names are case-sensitive, so {@code {name}} and {@code {Name}}
     * are two different variables.
     *
     * @param content the body to scan
     * @return the variable names, never null, with no duplicates
     * @throws InvalidTemplateException if the content is null, blank or has unmatched braces
     */
    public List<String> variables(String content) {
        validatedContent(content);
        Set<String> seen = new LinkedHashSet<>();
        Matcher matcher = PLACEHOLDER.matcher(content);
        while (matcher.find()) {
            seen.add(matcher.group(1));
        }
        return new ArrayList<>(seen);
    }

    /**
     * Renders a template by replacing every placeholder with its value. Replacement
     * happens in a single pass, so values containing braces, {@code $} or {@code \}
     * are inserted literally and never interpreted as placeholders.
     *
     * @param id     the identifier of the template to render
     * @param values a value for every placeholder and nothing else
     * @return the rendered text
     * @throws TemplateNotFoundException if no template has the given identifier
     * @throws InvalidTemplateException  if the values map is null, a required value is
     *                                    missing or blank, or an unexpected key is present
     */
    public String render(UUID id, Map<String, String> values) {
        TextTemplate template = requireTemplate(id);
        if (values == null) {
            throw new InvalidTemplateException("Values are required.");
        }
        List<String> required = variables(template.content());
        for (String name : required) {
            String value = values.get(name);
            if (value == null || value.isBlank()) {
                throw new InvalidTemplateException("A value is missing or blank for {" + name + "}.");
            }
        }
        for (String key : values.keySet()) {
            if (!required.contains(key)) {
                throw new InvalidTemplateException("Unexpected value for unknown placeholder: {" + key + "}.");
            }
        }
        Matcher matcher = PLACEHOLDER.matcher(template.content());
        StringBuffer rendered = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(rendered,
                    Matcher.quoteReplacement(values.get(matcher.group(1))));
        }
        matcher.appendTail(rendered);
        return rendered.toString();
    }

    private TextTemplate requireTemplate(UUID id) {
        if (id == null) {
            throw new InvalidTemplateException("Template id is required.");
        }
        return repository.findById(id)
                .orElseThrow(() -> new TemplateNotFoundException(id));
    }

    private void requireUniqueTitle(String titleKey, UUID selfId) {
        repository.findByTitleKey(titleKey)
                .filter(other -> !other.id().equals(selfId))
                .ifPresent(other -> {
                    throw new InvalidTemplateException("A template with this title already exists.");
                });
    }

    private static String validatedTitle(String title) {
        if (title == null) {
            throw new InvalidTemplateException("Title is required.");
        }
        String trimmed = title.trim();
        if (trimmed.isEmpty()) {
            throw new InvalidTemplateException("Title is required.");
        }
        if (trimmed.length() > MAX_TITLE_LENGTH) {
            throw new InvalidTemplateException("Title must be at most 100 characters.");
        }
        return trimmed;
    }

    private static String validatedContent(String content) {
        if (content == null || content.isBlank()) {
            throw new InvalidTemplateException("Content is required.");
        }
        String withoutPlaceholders = PLACEHOLDER.matcher(content).replaceAll("");
        if (withoutPlaceholders.indexOf('{') >= 0 || withoutPlaceholders.indexOf('}') >= 0) {
            throw new InvalidTemplateException("Content contains unmatched or malformed braces.");
        }
        return content;
    }

    private static String titleKey(String trimmedTitle) {
        return trimmedTitle.toLowerCase(Locale.ROOT);
    }
}