package com.fazpramim.repertoire.application;

import com.fazpramim.library.application.LibrarySong;
import com.fazpramim.library.application.LibrarySongQuery;
import com.fazpramim.repertoire.adapters.persistence.AiRepertoireDraftModel;
import com.fazpramim.repertoire.adapters.persistence.AiRepertoireDraftRepository;
import com.fazpramim.repertoire.adapters.persistence.RepertoireSnapshotRepository;
import com.fazpramim.repertoire.application.SavedRepertoireService;
import com.fazpramim.repertoire.adapters.web.AiPlannerRecordDto;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AiPlannerServiceTest {
    @Test
    void rejectsThreeHourShowWhenLibraryHasOnlyTwoAndAHalfHoursOfKnownMusic() {
        UUID accountId = UUID.randomUUID();
        AiRepertoireDraftModel draft = new AiRepertoireDraftModel();
        draft.setAccountId(accountId);
        draft.setDurationMinutes(180);
        draft.setSetCount(3);
        AiRepertoireDraftRepository drafts = mock(AiRepertoireDraftRepository.class);
        when(drafts.findByAccountId(accountId)).thenReturn(Optional.of(draft));
        List<LibrarySong> library = java.util.stream.IntStream.range(0, 10)
                .mapToObj(index -> new LibrarySong(UUID.randomUUID(), "Song " + index, "Artist", null, null, 900, 0))
                .toList();
        LibrarySongQuery songs = mock(LibrarySongQuery.class);
        when(songs.findAllOwned(accountId)).thenReturn(library);
        SuggestionProvider provider = mock(SuggestionProvider.class);
        when(provider.isAvailable()).thenReturn(true);
        AiPlannerService service = new AiPlannerService(drafts, mock(RepertoireSnapshotRepository.class), songs,
                provider, mock(SavedRepertoireService.class));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> service.generate(accountId));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("LIBRARY_DURATION_INSUFFICIENT", exception.getReason());
        verify(provider, never()).suggest(anyString());
    }

    @Test
    void rejectsTwoHourShowWhenThirtyTwoMinuteSongsProvideOnlyOneHour() {
        UUID accountId = UUID.randomUUID();
        AiRepertoireDraftModel draft = new AiRepertoireDraftModel();
        draft.setAccountId(accountId);
        draft.setDurationMinutes(120);
        draft.setSetCount(2);
        AiRepertoireDraftRepository drafts = mock(AiRepertoireDraftRepository.class);
        when(drafts.findByAccountId(accountId)).thenReturn(Optional.of(draft));
        List<LibrarySong> library = java.util.stream.IntStream.range(0, 30)
                .mapToObj(index -> new LibrarySong(UUID.randomUUID(), "Song " + index, "Artist", null, null, 120, 0))
                .toList();
        LibrarySongQuery songs = mock(LibrarySongQuery.class);
        when(songs.findAllOwned(accountId)).thenReturn(library);
        SuggestionProvider provider = mock(SuggestionProvider.class);
        when(provider.isAvailable()).thenReturn(true);
        AiPlannerService service = new AiPlannerService(drafts, mock(RepertoireSnapshotRepository.class), songs,
                provider, mock(SavedRepertoireService.class));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> service.generate(accountId));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("LIBRARY_DURATION_INSUFFICIENT", exception.getReason());
        verify(provider, never()).suggest(anyString());
    }

    @Test
    void acceptsOneHourShowWhenFiveFifteenMinuteSongsCoverItsDuration() {
        UUID accountId = UUID.randomUUID();
        AiRepertoireDraftModel draft = new AiRepertoireDraftModel();
        draft.setAccountId(accountId);
        draft.setDurationMinutes(60);
        draft.setSetCount(1);
        AiRepertoireDraftRepository drafts = mock(AiRepertoireDraftRepository.class);
        when(drafts.findByAccountId(accountId)).thenReturn(Optional.of(draft));
        List<LibrarySong> library = java.util.stream.IntStream.range(0, 5)
                .mapToObj(index -> new LibrarySong(UUID.randomUUID(), "Song " + index, "Artist", null, null, 900, 0))
                .toList();
        LibrarySongQuery songs = mock(LibrarySongQuery.class);
        when(songs.findAllOwned(accountId)).thenReturn(library);
        when(songs.findOwned(accountId, library.stream().map(LibrarySong::songId).toList())).thenReturn(library);
        SuggestionProvider provider = mock(SuggestionProvider.class);
        when(provider.isAvailable()).thenReturn(true);
        String responseSongs = library.stream().map(song -> "{\"songId\":\"" + song.songId() + "\",\"stage\":1,\"setNumber\":1}")
                .collect(java.util.stream.Collectors.joining(","));
        when(provider.suggest(anyString())).thenReturn("{\"songs\":[" + responseSongs + "]}");
        when(drafts.save(any())).thenAnswer(call -> call.getArgument(0));
        AiPlannerService service = new AiPlannerService(drafts, mock(RepertoireSnapshotRepository.class), songs,
                provider, mock(SavedRepertoireService.class));

        var result = service.generate(accountId);

        assertEquals(5, result.getSongs().size());
    }

    @Test
    void rejectsAiSuggestionWhoseSelectedSongsDoNotCoverRequestedDuration() {
        UUID accountId = UUID.randomUUID();
        AiRepertoireDraftModel draft = new AiRepertoireDraftModel();
        draft.setAccountId(accountId);
        draft.setDurationMinutes(60);
        draft.setSetCount(1);
        AiRepertoireDraftRepository drafts = mock(AiRepertoireDraftRepository.class);
        when(drafts.findByAccountId(accountId)).thenReturn(Optional.of(draft));
        List<LibrarySong> library = java.util.stream.IntStream.range(0, 10)
                .mapToObj(index -> new LibrarySong(UUID.randomUUID(), "Song " + index, "Artist", null, null, 900, 0))
                .toList();
        LibrarySongQuery songs = mock(LibrarySongQuery.class);
        when(songs.findAllOwned(accountId)).thenReturn(library);
        List<LibrarySong> selectedSongs = library.subList(0, 2);
        when(songs.findOwned(accountId, selectedSongs.stream().map(LibrarySong::songId).toList())).thenReturn(selectedSongs);
        SuggestionProvider provider = mock(SuggestionProvider.class);
        when(provider.isAvailable()).thenReturn(true);
        String responseSongs = selectedSongs.stream().map(song -> "{\"songId\":\"" + song.songId() + "\",\"stage\":1,\"setNumber\":1}")
                .collect(java.util.stream.Collectors.joining(","));
        when(provider.suggest(anyString())).thenReturn("{\"songs\":[" + responseSongs + "]}");
        AiPlannerService service = new AiPlannerService(drafts, mock(RepertoireSnapshotRepository.class), songs,
                provider, mock(SavedRepertoireService.class));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> service.generate(accountId));

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatusCode());
        assertEquals("AI_SUGGESTION_DURATION_INSUFFICIENT", exception.getReason());
        verify(drafts, never()).save(any());
    }

    @Test
    void savesAiStageInSeparateDraftWithoutChangingLibraryClassification() {
        UUID accountId = UUID.randomUUID(); UUID songId = UUID.randomUUID();
        LibrarySong song = new LibrarySong(songId, "Title", "Artist", null, null, null, 0);
        LibrarySongQuery songs = mock(LibrarySongQuery.class);
        when(songs.findOwned(accountId, List.of(songId))).thenReturn(List.of(song));
        AiRepertoireDraftRepository drafts = mock(AiRepertoireDraftRepository.class);
        when(drafts.findByAccountId(accountId)).thenReturn(Optional.empty());
        when(drafts.save(any())).thenAnswer(call -> call.getArgument(0));
        AiPlannerService service = new AiPlannerService(drafts, mock(RepertoireSnapshotRepository.class), songs,
                mock(SuggestionProvider.class), mock(SavedRepertoireService.class));

        var result = service.saveDraft(accountId, new AiPlannerRecordDto(60, 1, "rock", null, null,
                List.of(new AiPlannerRecordDto.SongSelectionRecordDto(songId, 4, 1))));

        assertEquals(4, result.getSongs().get(0).getStage());
        assertEquals(0, song.stage());
    }

    @Test
    void rejectsStageThatDoesNotFitTheSelectedSet() {
        UUID accountId = UUID.randomUUID(); UUID songId = UUID.randomUUID();
        LibrarySong song = new LibrarySong(songId, "Title", "Artist", null, null, null, 0);
        LibrarySongQuery songs = mock(LibrarySongQuery.class);
        when(songs.findOwned(accountId, List.of(songId))).thenReturn(List.of(song));
        AiPlannerService service = new AiPlannerService(mock(AiRepertoireDraftRepository.class), mock(RepertoireSnapshotRepository.class),
                songs, mock(SuggestionProvider.class), mock(SavedRepertoireService.class));

        assertThrows(IllegalArgumentException.class, () -> service.saveDraft(accountId, new AiPlannerRecordDto(60, 2, null, null, null,
                List.of(new AiPlannerRecordDto.SongSelectionRecordDto(songId, 3, 1)))));
    }

    @Test
    void mapsProviderFailureToStableCodeAndPreservesTheCurrentDraft() {
        UUID accountId = UUID.randomUUID();
        AiRepertoireDraftRepository drafts = mock(AiRepertoireDraftRepository.class);
        AiRepertoireDraftModel draft = new AiRepertoireDraftModel();
        draft.setAccountId(accountId);
        draft.setDurationMinutes(120);
        draft.setSetCount(2);
        when(drafts.findByAccountId(accountId)).thenReturn(Optional.of(draft));
        LibrarySongQuery songs = mock(LibrarySongQuery.class);
        when(songs.findAllOwned(accountId)).thenReturn(List.of(
                new LibrarySong(UUID.randomUUID(), "Title", "Artist", null, null, 7201, 0)));
        SuggestionProvider provider = mock(SuggestionProvider.class);
        when(provider.isAvailable()).thenReturn(true);
        when(provider.suggest(anyString())).thenThrow(new IllegalStateException("provider down"));
        AiPlannerService service = new AiPlannerService(drafts, mock(RepertoireSnapshotRepository.class), songs, provider, mock(SavedRepertoireService.class));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> service.generate(accountId));

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatusCode());
        assertEquals("AI_SUGGESTION_FAILED", exception.getReason());
        assertEquals(120, draft.getDurationMinutes());
        verify(drafts, never()).save(any());
    }

    @Test
    void returnsStableConfigurationErrorWithoutChangingTheDraft() {
        UUID accountId = UUID.randomUUID();
        AiRepertoireDraftRepository drafts = mock(AiRepertoireDraftRepository.class);
        AiRepertoireDraftModel draft = new AiRepertoireDraftModel();
        draft.setAccountId(accountId);
        when(drafts.findByAccountId(accountId)).thenReturn(Optional.of(draft));
        LibrarySongQuery songs = mock(LibrarySongQuery.class);
        when(songs.findAllOwned(accountId)).thenReturn(List.of(
                new LibrarySong(UUID.randomUUID(), "Title", "Artist", null, null, 3601, 0)));
        SuggestionProvider provider = mock(SuggestionProvider.class);
        when(provider.isAvailable()).thenReturn(false);
        AiPlannerService service = new AiPlannerService(drafts, mock(RepertoireSnapshotRepository.class), songs, provider, mock(SavedRepertoireService.class));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> service.generate(accountId));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
        assertEquals("AI_NOT_CONFIGURED", exception.getReason());
        verify(provider, never()).suggest(anyString());
        verify(drafts, never()).save(any());
    }

    @Test
    void rejectsInvalidProviderResponseAndPreservesTheCurrentDraft() {
        UUID accountId = UUID.randomUUID();
        AiRepertoireDraftRepository drafts = mock(AiRepertoireDraftRepository.class);
        AiRepertoireDraftModel draft = new AiRepertoireDraftModel();
        draft.setAccountId(accountId);
        draft.setDurationMinutes(60);
        draft.setSetCount(1);
        when(drafts.findByAccountId(accountId)).thenReturn(Optional.of(draft));
        LibrarySongQuery songs = mock(LibrarySongQuery.class);
        when(songs.findAllOwned(accountId)).thenReturn(List.of(
                new LibrarySong(UUID.randomUUID(), "Title", "Artist", null, null, 3601, 0)));
        SuggestionProvider provider = mock(SuggestionProvider.class);
        when(provider.isAvailable()).thenReturn(true);
        when(provider.suggest(anyString())).thenReturn("{invalid json}");
        AiPlannerService service = new AiPlannerService(drafts, mock(RepertoireSnapshotRepository.class), songs, provider, mock(SavedRepertoireService.class));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> service.generate(accountId));

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatusCode());
        assertEquals("AI_SUGGESTION_FAILED", exception.getReason());
        verify(drafts, never()).save(any());
    }

    @Test
    void rejectsForeignDuplicateAndStageIncompatibleProviderSongs() {
        UUID ownedSongId = UUID.randomUUID();
        UUID foreignSongId = UUID.randomUUID();

        assertRejectedSuggestion("{\"songs\":[{\"songId\":\"" + foreignSongId
                + "\",\"stage\":1,\"setNumber\":1}]}", ownedSongId);
        assertRejectedSuggestion("{\"songs\":[{\"songId\":\"" + ownedSongId
                + "\",\"stage\":1,\"setNumber\":1},{\"songId\":\"" + ownedSongId
                + "\",\"stage\":1,\"setNumber\":1}]}", ownedSongId);
        assertRejectedSuggestion("{\"songs\":[{\"songId\":\"" + ownedSongId
                + "\",\"stage\":3,\"setNumber\":1}]}", ownedSongId);
    }

    @Test
    void sendsUnknownDurationAsNullAndAcceptsOnlyTheLibrarySongId() {
        UUID accountId = UUID.randomUUID();
        UUID knownSongId = UUID.randomUUID();
        UUID unknownSongId = UUID.randomUUID();
        AiRepertoireDraftRepository drafts = mock(AiRepertoireDraftRepository.class);
        AiRepertoireDraftModel draft = new AiRepertoireDraftModel();
        draft.setAccountId(accountId);
        draft.setDurationMinutes(60);
        draft.setSetCount(1);
        when(drafts.findByAccountId(accountId)).thenReturn(Optional.of(draft));
        LibrarySong knownSong = new LibrarySong(knownSongId, "Known duration", "Artist", null, null, 3601, 0);
        LibrarySong unknownSong = new LibrarySong(unknownSongId, "Unknown duration", "Artist", null, null, null, null);
        LibrarySongQuery songs = mock(LibrarySongQuery.class);
        when(songs.findAllOwned(accountId)).thenReturn(List.of(knownSong, unknownSong));
        when(songs.findOwned(accountId, List.of(knownSongId))).thenReturn(List.of(knownSong));
        SuggestionProvider provider = mock(SuggestionProvider.class);
        when(provider.isAvailable()).thenReturn(true);
        when(provider.suggest(anyString())).thenReturn("{\"songs\":[{\"songId\":\"" + knownSongId
                + "\",\"stage\":1,\"setNumber\":1}]}");
        when(drafts.save(any())).thenAnswer(call -> call.getArgument(0));
        AiPlannerService service = new AiPlannerService(drafts, mock(RepertoireSnapshotRepository.class), songs, provider, mock(SavedRepertoireService.class));

        var suggestion = service.generate(accountId);

        assertEquals(knownSongId, suggestion.getSongs().getFirst().getSongId());
        verify(provider).suggest(org.mockito.ArgumentMatchers.argThat(prompt -> prompt.contains("\"durationSeconds\":null")
                && prompt.contains("\"targetSongCount\":15") && prompt.contains("ultrapasse a duração-alvo")));
    }

    private void assertRejectedSuggestion(String response, UUID ownedSongId) {
        UUID accountId = UUID.randomUUID();
        AiRepertoireDraftRepository drafts = mock(AiRepertoireDraftRepository.class);
        AiRepertoireDraftModel draft = new AiRepertoireDraftModel();
        draft.setAccountId(accountId);
        draft.setDurationMinutes(60);
        draft.setSetCount(1);
        when(drafts.findByAccountId(accountId)).thenReturn(Optional.of(draft));
        LibrarySongQuery songs = mock(LibrarySongQuery.class);
        when(songs.findAllOwned(accountId)).thenReturn(List.of(
                new LibrarySong(ownedSongId, "Title", "Artist", null, null, 3601, 0)));
        SuggestionProvider provider = mock(SuggestionProvider.class);
        when(provider.isAvailable()).thenReturn(true);
        when(provider.suggest(anyString())).thenReturn(response);
        AiPlannerService service = new AiPlannerService(drafts, mock(RepertoireSnapshotRepository.class), songs, provider, mock(SavedRepertoireService.class));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> service.generate(accountId));

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatusCode());
        assertEquals("AI_SUGGESTION_FAILED", exception.getReason());
        verify(drafts, never()).save(any());
    }
}




