package com.ua.movielib.repository;

import com.ua.movielib.domain.Movie;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface MovieRepository {

    Page<Movie> findAll(Pageable pageable);

    Page<Movie> findByGenre(String genre, Pageable pageable);

    Optional<Movie> findById(Long id);

    Movie save(Movie entity);

    boolean deleteById(Long id);

    List<Movie> findTopRated();

    List<Movie> searchFullText(String query);

    long countByDirector(String director);
}
