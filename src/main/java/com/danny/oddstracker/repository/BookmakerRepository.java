package com.danny.oddstracker.repository;

import com.danny.oddstracker.entity.Bookmaker;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BookmakerRepository extends JpaRepository<Bookmaker, Long> {
    Optional<Bookmaker> findByKey(String key);
}
