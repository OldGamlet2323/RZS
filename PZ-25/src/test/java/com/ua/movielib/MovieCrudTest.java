package com.ua.movielib;

import com.ua.movielib.domain.Director;
import com.ua.movielib.domain.Movie;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MovieCrudTest extends AbstractPostgresTest {

    private static final String BODY =
            "{\"title\":\"Dune\",\"director\":\"Villeneuve\",\"year\":2021,\"genre\":\"Sci-Fi\",\"rating\":8.0,\"posterUrl\":\"/p.jpg\"}";

    @Test
    void createPersistsMovie() throws Exception {
        mvc.perform(post("/api/movies").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value("Dune"));

        assertThat(movies.findAll()).extracting(Movie::getTitle).containsExactly("Dune");
    }

    @Test
    void getOneReturnsDetail() throws Exception {
        Long id = givenMovie("Inception").getId();

        mvc.perform(get("/api/movies/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Inception"))
                .andExpect(jsonPath("$.director").value("Nolan"));
    }

    @Test
    void updateChangesStoredMovie() throws Exception {
        Long id = givenMovie("Inception").getId();

        mvc.perform(put("/api/movies/{id}", id).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));

        assertThat(movies.findById(id)).get().extracting(Movie::getTitle).isEqualTo("Dune");
        assertThat(movies.count()).isEqualTo(1);
    }

    @Test
    void deleteRemovesMovie() throws Exception {
        Long id = givenMovie("Inception").getId();

        mvc.perform(delete("/api/movies/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/movies/{id}", id)).andExpect(status().isNotFound());
        mvc.perform(get("/api/movies/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    private Director director(String name) {
        return directors.findByNameIgnoreCase(name).orElseGet(() -> directors.save(new Director(null, name)));
    }

    private Movie givenMovie(String title) {
        return movies.save(new Movie(null, title, director("Nolan"), 2010, "Sci-Fi", 8.8, null));
    }
}
