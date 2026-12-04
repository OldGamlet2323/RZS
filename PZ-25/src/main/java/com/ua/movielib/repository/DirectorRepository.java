package com.ua.movielib.repository;

import com.ua.movielib.domain.Director;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DirectorRepository extends JpaRepository<Director, Long> {

    Optional<Director> findByNameIgnoreCase(String name);
}
