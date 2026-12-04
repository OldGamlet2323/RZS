package com.ua.movielib;

import com.ua.movielib.domain.Director;
import com.ua.movielib.domain.Movie;
import org.junit.jupiter.api.Test;

import java.util.stream.IntStream;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MoviePaginationTest extends AbstractPostgresTest {

    @Test
    void returnsRequestedPageWithMetadata() throws Exception {
        givenMovies(25, "Drama");

        mvc.perform(get("/api/movies/page").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(10))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(25))
                .andExpect(jsonPath("$.totalPages").value(3));

        mvc.perform(get("/api/movies/page").param("page", "2").param("size", "10"))
                .andExpect(jsonPath("$.content.length()").value(5))
                .andExpect(jsonPath("$.content[0].title").value("Movie 21"));
    }

    @Test
    void sortsByRequestedProperty() throws Exception {
        givenMovies(3, "Drama");

        mvc.perform(get("/api/movies/page").param("sort", "year,desc"))
                .andExpect(jsonPath("$.content[0].title").value("Movie 03"))
                .andExpect(jsonPath("$.content[2].title").value("Movie 01"));
    }

    @Test
    void filtersByGenreIgnoringCase() throws Exception {
        givenMovies(3, "Drama");
        givenMovies(2, "Crime");

        mvc.perform(get("/api/movies/page").param("genre", "crime").param("size", "1"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].genre").value("Crime"))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void unknownSortPropertyGives400() throws Exception {
        mvc.perform(get("/api/movies/page").param("sort", "budget"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Невідоме поле сортування 'budget'"));
    }

    private void givenMovies(int count, String genre) {
        Director director = directors.findByNameIgnoreCase("Director").orElseGet(() -> directors.save(new Director(null, "Director")));
        movies.saveAll(IntStream.rangeClosed(1, count)
                .mapToObj(i -> new Movie(null, "Movie %02d".formatted(i), director,
                        2000 + i, genre, 7.0, null))
                .toList());
    }
}
