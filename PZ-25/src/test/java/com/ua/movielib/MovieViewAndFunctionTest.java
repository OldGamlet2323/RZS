package com.ua.movielib;

import com.ua.movielib.domain.Director;
import com.ua.movielib.domain.Movie;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MovieViewAndFunctionTest extends AbstractPostgresTest {

    @Test
    void topRatedReadsFromView() throws Exception {
        givenMovie("Good", "Nolan", 8.7);
        givenMovie("Best", "Coppola", 9.2);
        givenMovie("Average", "Nolan", 8.6);

        mvc.perform(get("/api/movies/top-rated"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].title").value("Best"))
                .andExpect(jsonPath("$[1].title").value("Good"));
    }

    @Test
    void countByDirectorCallsStoredFunction() throws Exception {
        givenMovie("First", "Nolan", 8.0);
        givenMovie("Second", "Nolan", 8.0);
        givenMovie("Third", "Coppola", 8.0);

        mvc.perform(get("/api/movies/count").param("director", "nolan"))
                .andExpect(status().isOk())
                .andExpect(content().string("2"));
    }

    private void givenMovie(String title, String director, double rating) {
        Director owner = directors.findByNameIgnoreCase(director)
                .orElseGet(() -> directors.save(new Director(null, director)));
        movies.save(new Movie(null, title, owner, 2000, "Drama", rating, null));
    }
}
