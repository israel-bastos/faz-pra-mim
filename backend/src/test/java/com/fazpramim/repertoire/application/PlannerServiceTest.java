package com.fazpramim.repertoire.application;

import com.fazpramim.repertoire.adapters.persistence.RepertoireDraftModel;
import com.fazpramim.repertoire.adapters.persistence.RepertoireDraftRepository;
import com.fazpramim.repertoire.adapters.persistence.RepertoireSnapshotModel;
import com.fazpramim.repertoire.adapters.persistence.RepertoireSnapshotRepository;
import com.fazpramim.repertoire.adapters.persistence.SavedRepertoireRepository;
import com.fazpramim.repertoire.application.SavedRepertoireService;
import com.fazpramim.library.application.LibrarySong;
import com.fazpramim.library.application.LibrarySongQuery;
import com.fazpramim.repertoire.adapters.web.PlannerRecordDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PlannerServiceTest {
    private RepertoireDraftRepository drafts;
    private RepertoireSnapshotRepository snapshots;
    private SavedRepertoireRepository saved;
    private LibrarySongQuery songs;
    private PlannerService service;
    private UUID accountId;

    @BeforeEach
    void setUp() {
        drafts = mock(RepertoireDraftRepository.class);
        snapshots = mock(RepertoireSnapshotRepository.class);
        saved = mock(SavedRepertoireRepository.class);
        songs = mock(LibrarySongQuery.class);
        service = new PlannerService(drafts, snapshots, songs, new SavedRepertoireService(saved, snapshots, songs));
        accountId = UUID.randomUUID();
    }

    @Test
    void savesDraftOnlyForTheAuthenticatedAccount() {
        when(drafts.findByAccountId(accountId)).thenReturn(Optional.empty());
        when(drafts.save(any(RepertoireDraftModel.class))).thenAnswer(invocation -> invocation.getArgument(0));
        PlannerRecordDto input = new PlannerRecordDto(120, 2, "Rock", null, null, List.of());

        RepertoireDraftModel saved = service.saveDraft(accountId, input);

        assertEquals(accountId, saved.getAccountId());
        assertEquals(120, saved.getDurationMinutes());
        verify(drafts).save(any(RepertoireDraftModel.class));
    }

    @Test
    void snapshotsOnlySongsOwnedByTheAccountAndKeepsTheirCurrentData() {
        UUID songId = UUID.randomUUID();
        LibrarySong song = new LibrarySong(songId, "Song title", "Artist", null, null, 210, 0);
        when(songs.findOwned(accountId, List.of(songId))).thenReturn(List.of(song));
        when(snapshots.save(any(RepertoireSnapshotModel.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(saved.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        RepertoireDraftModel draft = new RepertoireDraftModel();
        draft.setDurationMinutes(60);
        draft.setSetCount(1);
        draft.setSongs(List.of(RepertoireDraftModel.SongSelection.of(songId, 1)));

        when(drafts.findByAccountId(accountId)).thenReturn(Optional.of(draft));
        var saved = service.createSnapshot(accountId, new com.fazpramim.repertoire.adapters.web.RepertoireTitleRecordDto("Show teste"));

        assertEquals("Song title", saved.getSongs().getFirst().getTitle());
        assertEquals("Show teste", saved.getTitle());
        assertEquals(210, saved.getSongs().getFirst().getDurationSeconds());
        verify(snapshots).save(any(RepertoireSnapshotModel.class));
    }

    @Test
    void rejectsSnapshotContainingSongFromAnotherAccount() {
        UUID songId = UUID.randomUUID();
        when(songs.findOwned(accountId, List.of(songId))).thenReturn(List.of());
        RepertoireDraftModel draft = new RepertoireDraftModel();
        draft.setDurationMinutes(60);
        draft.setSetCount(1);
        draft.setSongs(List.of(RepertoireDraftModel.SongSelection.of(songId, 1)));

        when(drafts.findByAccountId(accountId)).thenReturn(Optional.of(draft));
        assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> service.createSnapshot(accountId,
                new com.fazpramim.repertoire.adapters.web.RepertoireTitleRecordDto("Show teste")));
    }
}



