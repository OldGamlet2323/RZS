package com.ua.movielib.service;

import com.ua.movielib.web.dto.MovieCardDto;
import com.ua.movielib.web.dto.MovieDetailDto;
import com.ua.movielib.web.dto.MovieRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface MovieService {

    Page<MovieCardDto> findAll(String genre, Pageable pageable);

    List<MovieCardDto> findTopRated();

    List<MovieCardDto> search(String query);

    long countByDirector(String director);

    MovieDetailDto findById(Long id);

    MovieDetailDto create(MovieRequest request);

    MovieDetailDto update(Long id, MovieRequest request);

    void delete(Long id);
}
