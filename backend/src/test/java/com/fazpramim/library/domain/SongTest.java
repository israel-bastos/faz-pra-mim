package com.fazpramim.library.domain;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SongTest {

    @Test
    void registersSongWithOptionalMetadataInTheOwningLibrary() {
        UUID accountId = UUID.randomUUID();

        Song song = Song.register(UUID.randomUUID(), accountId,
                "Evidências", "Chitãozinho & Xororó", "José Augusto", "Sertanejo", 240);

        assertEquals(accountId, song.getAccountId());
        assertEquals("Evidências", song.getTitle());
        assertEquals("Chitãozinho & Xororó", song.getArtist());
        assertEquals("José Augusto", song.getAuthor());
        assertEquals("Sertanejo", song.getGenre());
        assertEquals(240, song.getDurationSeconds());
    }

    @Test
    void acceptsMissingOptionalMetadata() {
        Song song = Song.register(UUID.randomUUID(), UUID.randomUUID(), "O Sol", "Vitor Kley", null, null, null);

        assertEquals(null, song.getAuthor());
        assertEquals(null, song.getGenre());
        assertEquals(null, song.getDurationSeconds());
    }

    @Test
    void rejectsBlankTitle() {
        assertThrows(IllegalArgumentException.class, () -> Song.register(
                UUID.randomUUID(), UUID.randomUUID(), " ", "Artista", null, null, null
        ));
    }

    @Test
    void correctionKeepsTheSongAndAccountIdentitiesAndUpdatesMetadata() {
        UUID songId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        Song song = Song.register(songId, accountId, "Titulo antigo", "Artista antigo", null, null, null);

        song.correctInformation("Título corrigido", "Artista corrigido", "Autor", "Pop", 185);

        assertEquals(songId, song.getSongId());
        assertEquals(accountId, song.getAccountId());
        assertEquals("Título corrigido", song.getTitle());
        assertEquals("Artista corrigido", song.getArtist());
        assertEquals("Autor", song.getAuthor());
        assertEquals("Pop", song.getGenre());
        assertEquals(185, song.getDurationSeconds());
    }
}
