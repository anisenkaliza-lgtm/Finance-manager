package io.github.lizavetta.repository;

public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) {
        super(message);
    }
}
