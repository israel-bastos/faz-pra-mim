package com.fazpramim.library.adapters.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface GenreRepository extends JpaRepository<GenreModel, UUID> {
    List<GenreModel> findAllByOrderByNameAsc();
}
