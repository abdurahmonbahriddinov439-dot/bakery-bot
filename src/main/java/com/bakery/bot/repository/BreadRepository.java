package com.bakery.bot.repository;

import com.bakery.bot.entity.Bread;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BreadRepository extends JpaRepository<Bread, Long> {
    Optional<Bread> findByName(String name);
    boolean existsByName(String name);
}
