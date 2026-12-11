package com.fazpramim.library.application;

import com.fazpramim.library.adapters.persistence.GenreModel;
import com.fazpramim.library.adapters.persistence.GenreRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GenreCatalogServiceTest {
    @Test
    void filtersUnsupportedCatalogEntriesAndOrdersSupportedPersistedNames() {
        GenreRepository repository = mock(GenreRepository.class);
        List<GenreModel> entries = List.of("Samba", "MPB", "Unknown", "Pop Rock").stream().map(name -> {
            GenreModel genre = new GenreModel(); genre.setName(name); return genre;
        }).toList();
        when(repository.findAllByOrderByNameAsc()).thenReturn(entries);
        assertEquals(List.of("MPB", "Pop Rock", "Samba"), new GenreCatalogService(repository).list().stream().map(GenreModel::getName).toList());
    }
    @Test
    void exposesOnlyTheSixSupportedNamesAsStringsInAlphabeticalOrder() {
        assertEquals(List.of("MPB", "Pagode", "Pop Rock", "Rock", "Samba", "Sertanejo"),
                java.util.Arrays.stream(com.fazpramim.library.domain.MusicGenre.values())
                        .map(com.fazpramim.library.domain.MusicGenre::getName).sorted().toList());
    }
    @Test
    void returnsGenresFromThePersistedCatalogInRepositoryOrder() {
        GenreRepository repository = mock(GenreRepository.class);
        GenreCatalogService service = new GenreCatalogService(repository);
        GenreModel rock = new GenreModel();
        rock.setName("Rock");
        GenreModel samba = new GenreModel();
        samba.setName("Samba");
        when(repository.findAllByOrderByNameAsc()).thenReturn(List.of(rock, samba));

        List<GenreModel> genres = service.list();

        assertEquals(List.of("Rock", "Samba"), genres.stream().map(GenreModel::getName).toList());
    }
}
