package com.fazpramim.repertoire.application;

import com.fazpramim.common.domain.DomainValidationException;
import com.fazpramim.library.application.LibrarySongQuery;
import com.fazpramim.library.application.LibrarySong;
import com.fazpramim.repertoire.adapters.persistence.*;
import com.fazpramim.repertoire.adapters.web.RepertoireUpdateRecordDto;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SavedRepertoireServiceTest {
    @Test
    void creationPersistsOneCurrentRepertoireAndOneCopiedOccurrence() {
        UUID account = UUID.randomUUID(); UUID songId = UUID.randomUUID();
        SavedRepertoireRepository saved = mock(SavedRepertoireRepository.class);
        RepertoireSnapshotRepository occurrences = mock(RepertoireSnapshotRepository.class);
        SavedRepertoireModel current = new SavedRepertoireModel(); current.setRepertoireId(UUID.randomUUID());
        when(saved.save(any())).thenReturn(current);
        RepertoireSnapshotModel occurrence = new RepertoireSnapshotModel(); occurrence.setAccountId(account);
        occurrence.setDurationMinutes(60); occurrence.setSetCount(1);
        occurrence.setSongs(java.util.List.of(snapshotSong(songId, 1)));
        SavedRepertoireService service = new SavedRepertoireService(saved, occurrences, mock(LibrarySongQuery.class));

        service.create(account, "Show de sábado", occurrence);

        verify(saved, times(1)).save(any(SavedRepertoireModel.class));
        verify(occurrences, times(1)).save(occurrence);
        assertEquals("Show de sábado", occurrence.getTitle());
        assertEquals(current.getRepertoireId(), occurrence.getSourceRepertoireId());
        assertEquals(songId, occurrence.getSongs().getFirst().getSongId());
    }

    @Test
    void lookupOfAnotherAccountsRepertoireReturnsNotFound() {
        SavedRepertoireRepository saved = mock(SavedRepertoireRepository.class);
        UUID account = UUID.randomUUID(); UUID id = UUID.randomUUID();
        when(saved.findByRepertoireIdAndAccountId(id, account)).thenReturn(Optional.empty());
        SavedRepertoireService service = new SavedRepertoireService(saved, mock(RepertoireSnapshotRepository.class), mock(LibrarySongQuery.class));

        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> service.get(account, id));
        assertEquals(404, error.getStatusCode().value());
    }

    @Test
    void deletionRemovesOnlyOperationalRepertoireAndLeavesOccurrenceUntouched() {
        SavedRepertoireRepository saved = mock(SavedRepertoireRepository.class);
        RepertoireSnapshotRepository occurrences = mock(RepertoireSnapshotRepository.class);
        UUID account = UUID.randomUUID(); UUID id = UUID.randomUUID();
        SavedRepertoireModel model = new SavedRepertoireModel(); model.setAccountId(account); model.setRepertoireId(id);
        when(saved.findByRepertoireIdAndAccountId(id, account)).thenReturn(Optional.of(model));
        SavedRepertoireService service = new SavedRepertoireService(saved, occurrences, mock(LibrarySongQuery.class));

        service.delete(account, id);

        verify(saved).delete(model);
        verifyNoInteractions(occurrences);
    }

    @Test
    void rejectsBlankAndOverlongTitlesBeforeWritingEitherRecord() {
        SavedRepertoireRepository saved = mock(SavedRepertoireRepository.class);
        RepertoireSnapshotRepository occurrences = mock(RepertoireSnapshotRepository.class);
        SavedRepertoireService service = new SavedRepertoireService(saved, occurrences, mock(LibrarySongQuery.class));
        RepertoireSnapshotModel occurrence = new RepertoireSnapshotModel();

        assertThrows(DomainValidationException.class, () -> service.create(UUID.randomUUID(), "  ", occurrence));
        assertThrows(DomainValidationException.class, () -> service.create(UUID.randomUUID(), "x".repeat(101), occurrence));
        verifyNoInteractions(saved, occurrences);
    }

    @Test
    void editChangesOnlyTitleAndSongOrderAndDoesNotWriteAnOccurrence() {
        UUID account = UUID.randomUUID(); UUID id = UUID.randomUUID(); UUID first = UUID.randomUUID(); UUID second = UUID.randomUUID();
        SavedRepertoireRepository saved = mock(SavedRepertoireRepository.class);
        RepertoireSnapshotRepository occurrences = mock(RepertoireSnapshotRepository.class);
        SavedRepertoireModel model = new SavedRepertoireModel(); model.setAccountId(account); model.setRepertoireId(id);
        model.setDurationMinutes(120); model.setSetCount(2); model.setGenre("Rock"); model.setIntention("Energia"); model.setNotes("Nota");
        var firstSong = snapshotSong(first, 1); var secondSong = snapshotSong(second, 1);
        model.setSongs(java.util.List.of(firstSong, secondSong));
        when(saved.findByRepertoireIdAndAccountId(id, account)).thenReturn(Optional.of(model));
        when(saved.save(any())).thenAnswer(call -> call.getArgument(0));
        SavedRepertoireService service = new SavedRepertoireService(saved, occurrences, mock(LibrarySongQuery.class));

        SavedRepertoireModel result = service.update(account, id, new RepertoireUpdateRecordDto("Novo título",
                java.util.List.of(new RepertoireUpdateRecordDto.SongRecordDto(second, 1), new RepertoireUpdateRecordDto.SongRecordDto(first, 1))));

        assertEquals("Novo título", result.getTitle());
        assertEquals(120, result.getDurationMinutes()); assertEquals("Rock", result.getGenre());
        assertEquals(second, result.getSongs().get(0).getSongId());
        verifyNoInteractions(occurrences);
    }

    @Test
    void replacementMustBelongToTheAccountAndKeepTheRemovedSongsClassification() {
        UUID account = UUID.randomUUID(); UUID id = UUID.randomUUID(); UUID original = UUID.randomUUID(); UUID replacementId = UUID.randomUUID();
        SavedRepertoireRepository saved = mock(SavedRepertoireRepository.class);
        RepertoireSnapshotRepository occurrences = mock(RepertoireSnapshotRepository.class);
        LibrarySongQuery library = mock(LibrarySongQuery.class);
        SavedRepertoireModel model = new SavedRepertoireModel(); model.setAccountId(account); model.setRepertoireId(id);
        model.setDurationMinutes(60); model.setSetCount(1); model.setSongs(java.util.List.of(snapshotSong(original, 1)));
        when(saved.findByRepertoireIdAndAccountId(id, account)).thenReturn(Optional.of(model));
        when(library.findOwned(account, java.util.List.of(replacementId))).thenReturn(java.util.List.of(
                new LibrarySong(replacementId, "Replacement", "Artist", null, null, 1200, 1)));
        when(saved.save(any())).thenAnswer(call -> call.getArgument(0));
        SavedRepertoireService service = new SavedRepertoireService(saved, occurrences, library);

        var result = service.update(account, id, new RepertoireUpdateRecordDto("Show", java.util.List.of(
                new RepertoireUpdateRecordDto.SongRecordDto(replacementId, 1))));

        assertEquals(replacementId, result.getSongs().getFirst().getSongId());
        assertEquals(1200, result.getSongs().getFirst().getDurationSeconds());
        assertEquals(1, result.getSongs().getFirst().getStage());
        verifyNoInteractions(occurrences);
    }

    private RepertoireSnapshotModel.SongSnapshot snapshotSong(UUID id, int set) {
        var song = new RepertoireSnapshotModel.SongSnapshot(); song.setSongId(id); song.setSetNumber(set); song.setStage(1); return song;
    }
}
