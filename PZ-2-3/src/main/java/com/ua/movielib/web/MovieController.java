package com.ua.movielib.web;

import com.ua.movielib.service.MovieService;
import com.ua.movielib.web.dto.MovieCardDto;
import com.ua.movielib.web.dto.MovieDetailDto;
import com.ua.movielib.web.dto.MovieRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/movies")
public class MovieController {

    private final MovieService movieService;

    public MovieController(MovieService movieService) {
        this.movieService = movieService;
    }

    @GetMapping
    public Page<MovieCardDto> list(@RequestParam(required = false) String genre,
                                   @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return movieService.findAll(genre, pageable);
    }

    @GetMapping("/top-rated")
    public List<MovieCardDto> topRated() {
        return movieService.findTopRated();
    }

    @GetMapping("/count")
    public long countByDirector(@RequestParam String director) {
        return movieService.countByDirector(director);
    }

    @GetMapping("/{id}")
    public MovieDetailDto getOne(@PathVariable Long id) {
        return movieService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MovieDetailDto create(@Valid @RequestBody MovieRequest request) {
        return movieService.create(request);
    }

    @PutMapping("/{id}")
    public MovieDetailDto update(@PathVariable Long id, @Valid @RequestBody MovieRequest request) {
        return movieService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        movieService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
