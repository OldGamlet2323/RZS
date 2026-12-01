package com.ua.movielib.exception;

public class MovieNotFoundException extends RuntimeException {

    public MovieNotFoundException(Long id) {
        super("Фільм з id=" + id + " не знайдено");
    }
}
