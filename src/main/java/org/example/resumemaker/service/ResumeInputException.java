package org.example.resumemaker.service;

/** A validation error with a fixed message safe to display on the console. */
public class ResumeInputException extends IllegalArgumentException {
    public ResumeInputException(String message) {
        super(message);
    }
}
