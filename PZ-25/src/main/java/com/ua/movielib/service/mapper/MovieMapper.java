package com.ua.movielib.service.mapper;

import com.ua.movielib.domain.Director;
import com.ua.movielib.domain.Movie;
import com.ua.movielib.web.dto.MovieCardDto;
import com.ua.movielib.web.dto.MovieDetailDto;
import com.ua.movielib.web.dto.MovieRequest;
import org.springframework.stereotype.Component;

@Component
public class MovieMapper {

    public MovieCardDto toCard(Movie movie) {
        return new MovieCardDto(movie.getId(), movie.getTitle(), movie.getDirector().getName(),
                movie.getYear(), movie.getGenre(), movie.getPosterUrl());
    }

    public MovieDetailDto toDetail(Movie movie) {
        return new MovieDetailDto(movie.getId(), movie.getTitle(), movie.getDirector().getName(),
                movie.getYear(), movie.getGenre(), movie.getRating(), movie.getPosterUrl());
    }

    public Movie toDomain(MovieRequest request, Director director) {
        Movie movie = new Movie();
        movie.setTitle(request.title());
        movie.setDirector(director);
        movie.setYear(request.year());
        movie.setGenre(request.genre());
        movie.setRating(request.rating());
        movie.setPosterUrl(request.posterUrl());
        return movie;
    }
}
