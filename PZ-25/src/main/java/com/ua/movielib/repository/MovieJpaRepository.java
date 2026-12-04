package com.ua.movielib.repository;

import com.ua.movielib.domain.Movie;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MovieJpaRepository extends JpaRepository<Movie, Long> {

    // Режисера підтягуємо тим самим запитом (JOIN), щоб не було N+1.
    @Override
    @EntityGraph(attributePaths = {"director"})
    Page<Movie> findAll(Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"director"})
    Optional<Movie> findById(Long id);

    @EntityGraph(attributePaths = {"director"})
    Page<Movie> findByGenreIgnoreCase(String genre, Pageable pageable);

    @Query("SELECT m FROM Movie m JOIN FETCH m.director WHERE m.id IN :ids")
    List<Movie> findAllWithDirectorByIdIn(@Param("ids") List<Long> ids);

    @Query(value = "SELECT id FROM top_rated_movie ORDER BY rating DESC, id", nativeQuery = true)
    List<Long> findTopRatedIds();

    @Query(value = """
            SELECT id FROM movie
            WHERE search_vector @@ plainto_tsquery('simple', :q)
            ORDER BY ts_rank(search_vector, plainto_tsquery('simple', :q)) DESC, id
            """, nativeQuery = true)
    List<Long> searchFullTextIds(@Param("q") String q);

    @Query(value = "SELECT count_movies_by_director(:director)", nativeQuery = true)
    long countByDirector(@Param("director") String director);
}
