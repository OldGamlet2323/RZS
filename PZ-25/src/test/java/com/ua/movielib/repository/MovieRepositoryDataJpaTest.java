package com.ua.movielib.repository;

import com.ua.movielib.domain.Director;
import com.ua.movielib.domain.Movie;
import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тести шару репозиторію проти реального PostgreSQL. Стартові фільми з Liquibase в БД є, тому кожен
 * тест створює власні дані з унікальними словами/жанром і перевіряє лише їх. Після тесту
 * транзакція відкочується.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class MovieRepositoryDataJpaTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> db = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    MovieJpaRepository movies;

    @Autowired
    TestEntityManager testEntityManager;

    @Autowired
    EntityManager entityManager;

    // ---------- пагінація, сортування, фільтр ----------

    @Test
    void page_returnsRequestedSizeAndTotals() {
        Director director = director("Pager");
        IntStream.rangeClosed(1, 25).forEach(i -> movie("Paged %02d".formatted(i), director, "PagerGenre", 2000 + i, 7.0));
        flushAndClear();

        Page<Movie> first = movies.findByGenreIgnoreCase("pagergenre", PageRequest.of(0, 10, Sort.by("year")));
        Page<Movie> last = movies.findByGenreIgnoreCase("pagergenre", PageRequest.of(2, 10, Sort.by("year")));

        assertThat(first.getContent()).hasSize(10);
        assertThat(first.getTotalElements()).isEqualTo(25);
        assertThat(first.getTotalPages()).isEqualTo(3);
        assertThat(last.getContent()).hasSize(5);
    }

    @Test
    void page_sortsDescending() {
        Director director = director("Sorter");
        movie("Old", director, "SortGenre", 1990, 7.0);
        movie("Mid", director, "SortGenre", 2000, 7.0);
        movie("New", director, "SortGenre", 2010, 7.0);
        flushAndClear();

        Page<Movie> page = movies.findByGenreIgnoreCase("SortGenre", PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "year")));

        assertThat(page.getContent()).extracting(Movie::getTitle).containsExactly("New", "Mid", "Old");
    }

    @Test
    void filterByGenre_ignoresCaseAndOtherGenres() {
        Director director = director("Filter");
        movie("In genre A", director, "FilterGenreA", 2000, 7.0);
        movie("In genre B", director, "FilterGenreB", 2000, 7.0);
        flushAndClear();

        Page<Movie> page = movies.findByGenreIgnoreCase("filtergenrea", PageRequest.of(0, 10));

        assertThat(page.getContent()).extracting(Movie::getTitle).containsExactly("In genre A");
    }

    // ---------- повнотекстовий пошук ----------

    @Test
    void search_findsByWord_notBySubstring() {
        Director director = director("Searcher");
        Movie match = movie("Zorblax Chronicles", director, "Drama", 2020, 7.0);
        movie("Quasimodo Tales", director, "Drama", 2020, 7.0);
        flushAndClear();

        assertThat(movies.searchFullTextIds("zorblax")).containsExactly(match.getId());
        assertThat(movies.searchFullTextIds("zorb")).isEmpty();
    }

    @Test
    void search_severalWordsNarrowResult() {
        Director director = director("Narrower");
        Movie both = movie("Frobnicate Wibble", director, "Drama", 2020, 7.0);
        Movie onlyFirst = movie("Frobnicate Alone", director, "Drama", 2020, 7.0);
        flushAndClear();

        assertThat(movies.searchFullTextIds("frobnicate")).contains(both.getId(), onlyFirst.getId());
        assertThat(movies.searchFullTextIds("frobnicate wibble")).containsExactly(both.getId());
    }

    @Test
    void search_seesUpdatedText_becauseTriggerRebuildsVector() {
        Director director = director("Updater");
        Movie saved = movie("Plainname", director, "Drama", 2020, 7.0);
        flushAndClear();
        assertThat(movies.searchFullTextIds("glimmerfox")).isEmpty();

        Movie managed = movies.findById(saved.getId()).orElseThrow();
        managed.setTitle("Glimmerfox Returns");
        flushAndClear();

        assertThat(movies.searchFullTextIds("glimmerfox")).containsExactly(saved.getId());
    }

    @Test
    void search_ranksTitleMatchAboveDirectorMatch() {
        Director byName = director("Kryptonite Jones");
        Director other = director("Someone Else");
        Movie directorMatch = movie("Quiet Evening", byName, "Drama", 2020, 7.0);
        Movie titleMatch = movie("Kryptonite Rising", other, "Drama", 2020, 7.0);
        flushAndClear();

        List<Long> ids = movies.searchFullTextIds("kryptonite");

        assertThat(ids).containsExactly(titleMatch.getId(), directorMatch.getId());
    }

    // ---------- N+1 ----------

    @Test
    void lazyDirector_causesNPlusOne_entityGraphRemovesIt() {
        for (int i = 1; i <= 5; i++) {
            movie("NPlusOne " + i, director("NPlusOne Director " + i), "NPlusOneGenre", 2000 + i, 7.0);
        }
        flushAndClear();
        Statistics statistics = entityManager.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);

        // без графа: 1 запит по movie + по одному запиту на режисера кожного фільму
        statistics.clear();
        List<Movie> lazy = entityManager
                .createQuery("SELECT m FROM Movie m WHERE m.genre = 'NPlusOneGenre'", Movie.class)
                .getResultList();
        lazy.forEach(movie -> movie.getDirector().getName());
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1 + 5);

        entityManager.clear();

        // з @EntityGraph(attributePaths = "director"): один запит із JOIN
        statistics.clear();
        Page<Movie> joined = movies.findByGenreIgnoreCase("NPlusOneGenre", PageRequest.of(0, 10));
        joined.forEach(movie -> movie.getDirector().getName());
        assertThat(joined.getContent()).hasSize(5);
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }

    // ---------- допоміжні ----------

    private Director director(String name) {
        return testEntityManager.persist(new Director(null, name));
    }

    private Movie movie(String title, Director director, String genre, int year, double rating) {
        return testEntityManager.persist(new Movie(null, title, director, year, genre, rating, null));
    }

    private void flushAndClear() {
        testEntityManager.flush();
        testEntityManager.clear();
    }
}
