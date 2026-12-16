package com.reportportal.exception;

/** Upstream protocol failure with a sanitized client-facing error. */
public class ExternalApiException extends RuntimeException {
    public ExternalApiException(String message) { super(message); }
}
