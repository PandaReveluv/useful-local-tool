package com.localtool.text;

import java.util.UUID;

/**
 * Thrown when a template with the given identifier does not exist.
 */
public class TemplateNotFoundException extends RuntimeException {

    public TemplateNotFoundException(UUID id) {
        super("Template not found: " + id);
    }
}