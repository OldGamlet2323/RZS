package com.ua.movielib.repository;

import com.ua.movielib.domain.Movie;
import org.springframework.beans.support.MutableSortDefinition;
import org.springframework.beans.support.PropertyComparator;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;

@Repository
@Profile("inmemory")
public class InMemoryMovieRepository implements MovieRepository {

    private final Map<Long, Movie> storage = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong(0);

    @Override
    public Page<Movie> findAll(Pageable pageable) {
        return page(movie -> true, pageable);
    }

    @Override
    public Page<Movie> findByGenre(String genre, Pageable pageable) {
        return page(movie -> genre.equalsIgnoreCase(movie.getGenre()), pageable);
    }

    @Override
    public Optional<Movie> findById(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public Movie save(Movie entity) {
        if (entity.getId() == null) {
            entity.setId(sequence.incrementAndGet());
        }
        storage.put(entity.getId(), entity);
        return entity;
    }

    @Override
    public boolean deleteById(Long id) {
        return storage.remove(id) != null;
    }

    @Override
    public List<Movie> findTopRated() {
        return storage.values().stream()
                .filter(movie -> movie.getRating() != null && movie.getRating() >= 8.7)
                .sorted(Comparator.comparing(Movie::getRating).reversed().thenComparing(Movie::getId))
                .toList();
    }

    @Override
    public long countByDirector(String director) {
        return storage.values().stream()
                .filter(movie -> director.equalsIgnoreCase(movie.getDirector()))
                .count();
    }

    private Page<Movie> page(Predicate<Movie> filter, Pageable pageable) {
        List<Movie> found = storage.values().stream()
                .filter(filter)
                .sorted(comparator(pageable.getSort()))
                .toList();
        List<Movie> content = found.stream()
                .skip(pageable.getOffset())
                .limit(pageable.getPageSize())
                .toList();
        return new PageImpl<>(content, pageable, found.size());
    }

    private Comparator<Movie> comparator(Sort sort) {
        Comparator<Movie> result = (first, second) -> 0;
        for (Sort.Order order : sort) {
            result = result.thenComparing(new PropertyComparator<>(
                    new MutableSortDefinition(order.getProperty(), true, order.isAscending())));
        }
        return result.thenComparing(Movie::getId);
    }
}
