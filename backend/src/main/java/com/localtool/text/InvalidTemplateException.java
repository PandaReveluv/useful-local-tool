package com.localtool.text;

/**
 * Thrown when a template title or content fails validation,
 * for example a duplicate title or unmatched braces.
 */
public class InvalidTemplateException extends RuntimeException {

    public InvalidTemplateException(String message) {
        super(message);
    }
}