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
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MovieServiceImplTest {

    private final MovieRepository repository = mock(MovieRepository.class);
    private final DirectorRepository directors = mock(DirectorRepository.class);
    private final MovieMapper mapper = new MovieMapper();
    private final MovieService service = new MovieServiceImpl(repository, directors, mapper);

    {
        when(directors.findByNameIgnoreCase(any())).thenAnswer(inv -> Optional.of(new Director(1L, inv.getArgument(0))));
    }

    private static Movie inception() {
        return new Movie(1L, "Inception", new Director(1L, "Nolan"), 2010, "Sci-Fi", 8.8, "/p.jpg");
    }

    private static MovieRequest request() {
        return new MovieRequest("Dune", "Villeneuve", 2021, "Sci-Fi", 8.0, "/d.jpg");
    }

    @Test
    void findById_returnsDetailDto() {
        when(repository.findById(1L)).thenReturn(Optional.of(inception()));

        MovieDetailDto dto = service.findById(1L);

        assertThat(dto.id()).isEqualTo(1L);
        assertThat(dto.title()).isEqualTo("Inception");
        assertThat(dto.director()).isEqualTo("Nolan");
    }

    @Test
    void findById_throwsWhenNotFound() {
        when(repository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(999L))
                .isInstanceOf(MovieNotFoundException.class)
                .hasMessageContaining("999");
    }

    @Test
    void findAll_withoutGenre_mapsPageToCards() {
        Pageable pageable = PageRequest.of(0, 10);
        when(repository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(inception()), pageable, 1));

        Page<MovieCardDto> cards = service.findAll(null, pageable);

        assertThat(cards).extracting(MovieCardDto::title).containsExactly("Inception");
    }

    @Test
    void findAll_withGenre_usesGenreQuery() {
        Pageable pageable = PageRequest.of(0, 10);
        when(repository.findByGenre("Sci-Fi", pageable)).thenReturn(new PageImpl<>(List.of(inception())));

        service.findAll("Sci-Fi", pageable);

        verify(repository).findByGenre("Sci-Fi", pageable);
        verify(repository, never()).findAll(pageable);
    }

    @Test
    void create_savesAndReturnsWithAssignedId() {
        when(repository.save(any(Movie.class))).thenAnswer(inv -> {
            Movie m = inv.getArgument(0);
            m.setId(42L);
            return m;
        });

        MovieDetailDto dto = service.create(request());

        assertThat(dto.id()).isEqualTo(42L);
        assertThat(dto.title()).isEqualTo("Dune");
        verify(repository).save(any(Movie.class));
    }

    @Test
    void update_keepsIdFromPath() {
        when(repository.findById(1L)).thenReturn(Optional.of(inception()));
        when(repository.save(any(Movie.class))).thenAnswer(inv -> inv.getArgument(0));

        MovieDetailDto dto = service.update(1L, request());

        assertThat(dto.id()).isEqualTo(1L);
        assertThat(dto.title()).isEqualTo("Dune");
    }

    @Test
    void update_throwsWhenNotFound_andDoesNotSave() {
        when(repository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(999L, request()))
                .isInstanceOf(MovieNotFoundException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void create_createsDirectorWhenMissing() {
        when(directors.findByNameIgnoreCase("Villeneuve")).thenReturn(Optional.empty());
        when(directors.save(any(Director.class))).thenAnswer(inv -> {
            Director d = inv.getArgument(0);
            d.setId(7L);
            return d;
        });
        when(repository.save(any(Movie.class))).thenAnswer(inv -> inv.getArgument(0));

        MovieDetailDto dto = service.create(request());

        assertThat(dto.director()).isEqualTo("Villeneuve");
        verify(directors).save(any(Director.class));
    }

    @Test
    void search_blankQuery_returnsEmptyWithoutHittingRepository() {
        assertThat(service.search("  ")).isEmpty();
        verify(repository, never()).searchFullText(any());
    }

    @Test
    void search_mapsFoundMoviesToCards() {
        when(repository.searchFullText("incep")).thenReturn(List.of(inception()));

        assertThat(service.search(" incep ")).extracting(MovieCardDto::title).containsExactly("Inception");
    }

    @Test
    void delete_callsRepository() {
        when(repository.deleteById(1L)).thenReturn(true);

        service.delete(1L);

        verify(repository).deleteById(1L);
    }

    @Test
    void delete_throwsWhenNotFound() {
        when(repository.deleteById(999L)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(999L))
                .isInstanceOf(MovieNotFoundException.class);
    }
}
