package com.localtool.text;

import java.util.UUID;

/**
 * A saved text template.
 *
 * @param id      the unique identifier
 * @param title   the human-readable title, stored as typed after trimming
 * @param content the template body, which may contain {@code {name}} placeholders
 */
public record TextTemplate(UUID id, String title, String content) {
}