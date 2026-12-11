package com.fazpramim.library.application;

import com.fazpramim.library.adapters.persistence.GenreModel;
import com.fazpramim.library.adapters.persistence.GenreRepository;
import com.fazpramim.library.domain.MusicGenre;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GenreCatalogService {
    private final GenreRepository repository;

    public GenreCatalogService(GenreRepository repository) {
        this.repository = repository;
    }

    public List<GenreModel> list() {
        return repository.findAllByOrderByNameAsc().stream()
                .filter(genre -> MusicGenre.supports(genre.getName()))
                .sorted(java.util.Comparator.comparing(GenreModel::getName)).toList();
    }
}
