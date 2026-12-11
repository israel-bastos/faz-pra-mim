package com.fazpramim.library.application;

import com.fazpramim.library.adapters.persistence.SongModel;
import com.fazpramim.library.adapters.persistence.SongRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SongLibraryServiceTest {
    private SongRepository repository;
    private SongLibraryService service;
    private UUID accountId;

    @BeforeEach
    void setUp() {
        repository = mock(SongRepository.class);
        service = new SongLibraryService(repository, new TxtSongImportParser());
        accountId = UUID.randomUUID();
    }

    @Test
    void createsManualSongForAuthenticatedAccountWithOptionalMetadata() {
        when(repository.existsByNormalizedTitle(eq(accountId), anyString())).thenReturn(false);
        when(repository.save(any(SongModel.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SongModel created = service.create(accountId, "Evidências", "Chitãozinho & Xororó", null, "Sertanejo", 255, 2);

        assertEquals(accountId, created.getAccountId());
        assertEquals("Evidências", created.getTitle());
        assertEquals("Sertanejo", created.getGenre());
        assertEquals(255, created.getDurationSeconds());
        assertEquals(2, created.getStage());
    }

    @Test
    void importsOnlyTitlesNotAlreadyInTheAuthenticatedLibrary() {
        when(repository.existsByNormalizedTitle(eq(accountId), anyString())).thenReturn(true, false);
        when(repository.save(any(SongModel.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.importTxt(accountId, "musicas.txt", "Já existe, Artista\nNova, Banda".getBytes(java.nio.charset.StandardCharsets.UTF_8));

        org.mockito.ArgumentCaptor<SongModel> importedSong = org.mockito.ArgumentCaptor.forClass(SongModel.class);
        verify(repository).save(importedSong.capture());
        verify(repository).existsByNormalizedTitle(eq(accountId), eq("já existe"));
        verify(repository).existsByNormalizedTitle(eq(accountId), eq("nova"));
        assertTrue(importedSong.getValue().isMusicBrainzNamesAllowed());
    }

    @Test
    void manualNameCorrectionStopsTxtImportNameReplacement() {
        UUID songId = UUID.randomUUID();
        SongModel importedSong = new SongModel();
        importedSong.setSongId(songId);
        importedSong.setAccountId(accountId);
        importedSong.setTitle("EVIDENCIAS");
        importedSong.setArtist("ARTISTA");
        importedSong.setMusicBrainzNamesAllowed(true);
        when(repository.findBySongIdAndAccountId(songId, accountId)).thenReturn(Optional.of(importedSong));
        when(repository.existsByNormalizedTitle(eq(accountId), anyString())).thenReturn(false);
        when(repository.save(any(SongModel.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SongModel updated = service.update(accountId, songId, "Minha versão", "Meu artista", null, null, null);

        assertEquals("Minha versão", updated.getTitle());
        assertEquals("Meu artista", updated.getArtist());
        org.junit.jupiter.api.Assertions.assertFalse(updated.isMusicBrainzNamesAllowed());
    }

    @Test
    void rejectsMalformedImportBeforeWritingAnySong() {
        assertThrows(TxtSongImportException.class, () -> service.importTxt(accountId, "musicas.txt",
                "Boa, Banda\nmalformada".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        verify(repository, never()).save(any(SongModel.class));
    }

    @Test
    void hidesSongsOwnedByAnotherAccountAsNotFound() {
        UUID songId = UUID.randomUUID();
        when(repository.findBySongIdAndAccountId(songId, accountId)).thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class, () -> service.delete(accountId, songId));
        verify(repository).findBySongIdAndAccountId(songId, accountId);
    }
}
