package com.ua.movielib.repository;

import com.ua.movielib.domain.Movie;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MovieJpaRepository extends JpaRepository<Movie, Long> {

    Page<Movie> findByGenreIgnoreCase(String genre, Pageable pageable);

    @Query(value = "SELECT * FROM top_rated_movie ORDER BY rating DESC, id", nativeQuery = true)
    List<Movie> findTopRated();

    @Query(value = "SELECT count_movies_by_director(:director)", nativeQuery = true)
    long countByDirector(@Param("director") String director);
}
