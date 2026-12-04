package com.ua.movielib.repository;

import com.ua.movielib.domain.Movie;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class JpaMovieRepositoryAdapter implements MovieRepository {

    private final MovieJpaRepository jpaRepository;

    public JpaMovieRepositoryAdapter(MovieJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Page<Movie> findAll(Pageable pageable) {
        return jpaRepository.findAll(pageable);
    }

    @Override
    public Page<Movie> findByGenre(String genre, Pageable pageable) {
        return jpaRepository.findByGenreIgnoreCase(genre, pageable);
    }

    @Override
    public Optional<Movie> findById(Long id) {
        return jpaRepository.findById(id);
    }

    @Override
    public Movie save(Movie entity) {
        return jpaRepository.save(entity);
    }

    @Override
    public boolean deleteById(Long id) {
        Optional<Movie> movie = jpaRepository.findById(id);
        movie.ifPresent(jpaRepository::delete);
        return movie.isPresent();
    }

    @Override
    public List<Movie> findTopRated() {
        return loadInOrder(jpaRepository.findTopRatedIds());
    }

    @Override
    public List<Movie> searchFullText(String query) {
        return loadInOrder(jpaRepository.searchFullTextIds(query));
    }

    @Override
    public long countByDirector(String director) {
        return jpaRepository.countByDirector(director);
    }

    /**
     * Нативні запити (VIEW, повнотекстовий пошук) повертають лише впорядковані id,
     * а самі сутності з режисером підвантажуються одним JOIN FETCH-запитом.
     */
    private List<Movie> loadInOrder(List<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        Map<Long, Movie> byId = new java.util.HashMap<>();
        jpaRepository.findAllWithDirectorByIdIn(ids).forEach(movie -> byId.put(movie.getId(), movie));
        return ids.stream().map(byId::get).toList();
    }
}
