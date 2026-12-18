package com.fazpramim.repertoire.application;

import com.fazpramim.repertoire.adapters.web.GuestSuggestionRecordDto;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class GuestSuggestionServiceTest {
    private final UUID visitor = UUID.randomUUID();
    private final GuestSuggestionQuota quota = mock(GuestSuggestionQuota.class);

    private GuestSuggestionService service(SuggestionProvider provider) {
        return new GuestSuggestionService(provider, quota, true, 12, 10000, 400);
    }

    @Test
    void rejectsUnverifiedFreeTierOversizedPromptAndExhaustedQuotaBeforeSending() {
        SuggestionProvider provider = mock(SuggestionProvider.class);
        when(provider.isAvailable()).thenReturn(true);
        var input = new GuestSuggestionRecordDto(60, 1, null, null, null,
                List.of(new GuestSuggestionRecordDto.SongRecordDto(UUID.randomUUID(), "Song", "Artist", 3601)));

        var unverified = new GuestSuggestionService(provider, quota, false, 12, 10000, 400);
        assertEquals("AI_NOT_CONFIGURED", assertThrows(ResponseStatusException.class,
                () -> unverified.suggest(input, visitor)).getReason());
        var smallPrompt = new GuestSuggestionService(provider, quota, true, 12, 1, 400);
        assertEquals("AI_REQUEST_TOO_LARGE", assertThrows(ResponseStatusException.class,
                () -> smallPrompt.suggest(input, visitor)).getReason());
        verifyNoInteractions(quota);

        doThrow(new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "AI_DAILY_LIMIT_REACHED"))
                .when(quota).reserve(visitor, 12);
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, assertThrows(ResponseStatusException.class,
                () -> service(provider).suggest(input, visitor)).getStatusCode());
        verify(provider, never()).suggestGuest(anyString(), anyInt());
    }
    @Test
    void requiresKnownMusicToExceedTotalSetDurationWithoutEnforcingSongCountTargets() {
        SuggestionProvider provider = mock(SuggestionProvider.class);
        var input = new GuestSuggestionRecordDto(60, 2, null, null, null,
                List.of(new GuestSuggestionRecordDto.SongRecordDto(UUID.randomUUID(), "Song", "Artist", 3600)));
        assertEquals("LIBRARY_DURATION_INSUFFICIENT", assertThrows(ResponseStatusException.class,
                () -> service(provider).suggest(input, visitor)).getReason());
        verify(provider, never()).suggestGuest(anyString(), eq(400));
    }
    @Test
    void distinguishesConnectionFailuresFromProviderRejectionAndInvalidSuggestions() {
        SuggestionProvider provider = mock(SuggestionProvider.class);
        when(provider.isAvailable()).thenReturn(true);
        var input = new GuestSuggestionRecordDto(60, 1, null, null, null,
                List.of(new GuestSuggestionRecordDto.SongRecordDto(UUID.randomUUID(), "Song", "Artist", 3601)));
        var service = service(provider);
        doThrow(new org.springframework.web.client.ResourceAccessException("timeout")).when(provider).suggestGuest(anyString(), eq(400));
        assertEquals("AI_CONNECTION_FAILED", assertThrows(ResponseStatusException.class, () -> service.suggest(input, visitor)).getReason());
        doThrow(new IllegalStateException("provider rejected request")).when(provider).suggestGuest(anyString(), eq(400));
        assertEquals("AI_PROVIDER_UNAVAILABLE", assertThrows(ResponseStatusException.class, () -> service.suggest(input, visitor)).getReason());
        doReturn("invalid json").when(provider).suggestGuest(anyString(), eq(400));
        assertEquals("AI_SUGGESTION_FAILED", assertThrows(ResponseStatusException.class, () -> service.suggest(input, visitor)).getReason());
    }
    @Test
    void rejectsWhenKnownSessionMusicCannotCoverSelectedDurationWithoutCallingProvider() {
        SuggestionProvider provider = mock(SuggestionProvider.class);
        when(provider.isAvailable()).thenReturn(true);
        GuestSuggestionService service = service(provider);
        List<GuestSuggestionRecordDto.SongRecordDto> songs = List.of(
                new GuestSuggestionRecordDto.SongRecordDto(UUID.randomUUID(), "Song", "Artist", 900));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.suggest(new GuestSuggestionRecordDto(60, 1, null, null, null, songs), visitor));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("LIBRARY_DURATION_INSUFFICIENT", exception.getReason());
        verify(provider, never()).suggestGuest(anyString(), eq(400));
    }

    @Test
    void returnsOnlyUniqueSelectionsFromTheSubmittedSessionSongsWithoutPersistence() {
        SuggestionProvider provider = mock(SuggestionProvider.class);
        when(provider.isAvailable()).thenReturn(true);
        List<GuestSuggestionRecordDto.SongRecordDto> songs = java.util.stream.IntStream.range(0, 4)
                .mapToObj(index -> new GuestSuggestionRecordDto.SongRecordDto(UUID.randomUUID(), "Song " + index, "Artist", 901))
                .toList();
        String selections = songs.stream().map(song -> "{\"songId\":\"" + song.songId() + "\",\"stage\":1,\"setNumber\":1}")
                .collect(java.util.stream.Collectors.joining(","));
        when(provider.suggestGuest(anyString(), eq(400))).thenReturn("{\"songs\":[" + selections + "]}");
        GuestSuggestionService service = service(provider);

        var result = service.suggest(new GuestSuggestionRecordDto(60, 1, "Rock", null, "Energia", songs), visitor);

        assertEquals(4, result.songs().size());
        assertTrue(result.songs().stream().allMatch(item -> songs.stream().anyMatch(song -> song.songId().equals(item.songId()))));
        var order = inOrder(provider, quota);
        order.verify(provider).isAvailable();
        order.verify(quota).reserve(visitor, 12);
        order.verify(provider).suggestGuest(anyString(), eq(400));
        verifyNoMoreInteractions(provider);
    }

    @Test
    void rejectsProviderSelectionOutsideSessionWithBadGateway() {
        SuggestionProvider provider = mock(SuggestionProvider.class);
        when(provider.isAvailable()).thenReturn(true);
        UUID unknown = UUID.randomUUID();
        List<GuestSuggestionRecordDto.SongRecordDto> songs = java.util.stream.IntStream.range(0, 4)
                .mapToObj(index -> new GuestSuggestionRecordDto.SongRecordDto(UUID.randomUUID(), "Song " + index, "Artist", 901))
                .toList();
        String selections = "{\"songId\":\"" + unknown + "\",\"stage\":1,\"setNumber\":1}," + songs.subList(0, 3).stream()
                .map(song -> "{\"songId\":\"" + song.songId() + "\",\"stage\":1,\"setNumber\":1}")
                .collect(java.util.stream.Collectors.joining(","));
        when(provider.suggestGuest(anyString(), eq(400))).thenReturn("{\"songs\":[" + selections + "]}");
        GuestSuggestionService service = service(provider);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.suggest(new GuestSuggestionRecordDto(60, 1, null, null, null, songs), visitor));

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatusCode());
        assertEquals("AI_SUGGESTION_FAILED", exception.getReason());
    }
}
