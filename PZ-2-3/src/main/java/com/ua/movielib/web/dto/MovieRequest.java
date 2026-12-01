package com.ua.movielib.web.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record MovieRequest(
        @NotBlank(message = "назва обов'язкова") String title,
        @NotBlank(message = "режисер обов'язковий") String director,
        @Positive(message = "рік має бути додатним") Integer year,
        @NotBlank(message = "жанр обов'язковий") String genre,
        @DecimalMin(value = "0.0", message = "рейтинг не може бути меншим за 0")
        @DecimalMax(value = "10.0", message = "рейтинг не може бути більшим за 10")
        Double rating,
        String posterUrl
) {
}
