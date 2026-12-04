package com.ua.movielib.service;

import com.ua.movielib.domain.Director;
import com.ua.movielib.domain.Movie;
import com.ua.movielib.exception.MovieNotFoundException;
import com.ua.movielib.repository.DirectorRepository;
import com.ua.movielib.repository.MovieRepository;
import com.ua.movielib.service.mapper.MovieMapper;
import com.ua.movielib.web.dto.MovieCardDto;
import com.ua.movielib.web.dto.MovieDetailDto;
import com.ua.movielib.web.dto.MovieRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class MovieServiceImpl implements MovieService {

    private final MovieRepository repository;
    private final DirectorRepository directors;
    private final MovieMapper mapper;

    public MovieServiceImpl(MovieRepository repository, DirectorRepository directors, MovieMapper mapper) {
        this.repository = repository;
        this.directors = directors;
        this.mapper = mapper;
    }

    @Override
    public Page<MovieCardDto> findAll(String genre, Pageable pageable) {
        Page<Movie> movies = genre == null || genre.isBlank()
                ? repository.findAll(pageable)
                : repository.findByGenre(genre, pageable);
        return movies.map(mapper::toCard);
    }

    @Override
    public List<MovieCardDto> findTopRated() {
        return repository.findTopRated().stream()
                .map(mapper::toCard)
                .toList();
    }

    @Override
    public List<MovieCardDto> search(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        return repository.searchFullText(query.trim()).stream()
                .map(mapper::toCard)
                .toList();
    }

    @Override
    public long countByDirector(String director) {
        return repository.countByDirector(director);
    }

    @Override
    public MovieDetailDto findById(Long id) {
        Movie movie = repository.findById(id).orElseThrow(() -> new MovieNotFoundException(id));
        return mapper.toDetail(movie);
    }

    @Override
    public MovieDetailDto create(MovieRequest request) {
        Movie movie = mapper.toDomain(request, resolveDirector(request.director()));
        movie.setId(null);
        return mapper.toDetail(repository.save(movie));
    }

    @Override
    public MovieDetailDto update(Long id, MovieRequest request) {
        repository.findById(id).orElseThrow(() -> new MovieNotFoundException(id));
        Movie movie = mapper.toDomain(request, resolveDirector(request.director()));
        movie.setId(id);
        return mapper.toDetail(repository.save(movie));
    }

    @Override
    public void delete(Long id) {
        if (!repository.deleteById(id)) {
            throw new MovieNotFoundException(id);
        }
    }

    private Director resolveDirector(String name) {
        String trimmed = name.trim();
        return directors.findByNameIgnoreCase(trimmed)
                .orElseGet(() -> directors.save(new Director(null, trimmed)));
    }
}
