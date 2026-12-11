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
    @Test
    void explainsWhenThereAreTooFewSongsToPopulateEverySetWithoutCallingProvider() {
        SuggestionProvider provider = mock(SuggestionProvider.class);
        var input = new GuestSuggestionRecordDto(60, 2, null, null, null,
                List.of(new GuestSuggestionRecordDto.SongRecordDto(UUID.randomUUID(), "Song", "Artist", 3600)));
        assertEquals("LIBRARY_SONGS_INSUFFICIENT", assertThrows(ResponseStatusException.class,
                () -> new GuestSuggestionService(provider).suggest(input)).getReason());
        verify(provider, never()).suggest(anyString());
    }
    @Test
    void distinguishesConnectionFailuresFromProviderRejectionAndInvalidSuggestions() {
        SuggestionProvider provider = mock(SuggestionProvider.class);
        when(provider.isAvailable()).thenReturn(true);
        var input = new GuestSuggestionRecordDto(60, 1, null, null, null,
                List.of(new GuestSuggestionRecordDto.SongRecordDto(UUID.randomUUID(), "Song", "Artist", 3600)));
        var service = new GuestSuggestionService(provider);
        doThrow(new org.springframework.web.client.ResourceAccessException("timeout")).when(provider).suggest(anyString());
        assertEquals("AI_CONNECTION_FAILED", assertThrows(ResponseStatusException.class, () -> service.suggest(input)).getReason());
        doThrow(new IllegalStateException("provider rejected request")).when(provider).suggest(anyString());
        assertEquals("AI_PROVIDER_UNAVAILABLE", assertThrows(ResponseStatusException.class, () -> service.suggest(input)).getReason());
        doReturn("invalid json").when(provider).suggest(anyString());
        assertEquals("AI_SUGGESTION_FAILED", assertThrows(ResponseStatusException.class, () -> service.suggest(input)).getReason());
    }
    @Test
    void rejectsWhenKnownSessionMusicCannotCoverSelectedDurationWithoutCallingProvider() {
        SuggestionProvider provider = mock(SuggestionProvider.class);
        when(provider.isAvailable()).thenReturn(true);
        GuestSuggestionService service = new GuestSuggestionService(provider);
        List<GuestSuggestionRecordDto.SongRecordDto> songs = List.of(
                new GuestSuggestionRecordDto.SongRecordDto(UUID.randomUUID(), "Song", "Artist", 900));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.suggest(new GuestSuggestionRecordDto(60, 1, null, null, null, songs)));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("LIBRARY_DURATION_INSUFFICIENT", exception.getReason());
        verify(provider, never()).suggest(anyString());
    }

    @Test
    void returnsOnlyUniqueSelectionsFromTheSubmittedSessionSongsWithoutPersistence() {
        SuggestionProvider provider = mock(SuggestionProvider.class);
        when(provider.isAvailable()).thenReturn(true);
        List<GuestSuggestionRecordDto.SongRecordDto> songs = java.util.stream.IntStream.range(0, 4)
                .mapToObj(index -> new GuestSuggestionRecordDto.SongRecordDto(UUID.randomUUID(), "Song " + index, "Artist", 900))
                .toList();
        String selections = songs.stream().map(song -> "{\"songId\":\"" + song.songId() + "\",\"stage\":1,\"setNumber\":1}")
                .collect(java.util.stream.Collectors.joining(","));
        when(provider.suggest(anyString())).thenReturn("{\"songs\":[" + selections + "]}");
        GuestSuggestionService service = new GuestSuggestionService(provider);

        var result = service.suggest(new GuestSuggestionRecordDto(60, 1, "Rock", null, "Energia", songs));

        assertEquals(4, result.songs().size());
        assertTrue(result.songs().stream().allMatch(item -> songs.stream().anyMatch(song -> song.songId().equals(item.songId()))));
        verify(provider).isAvailable();
        verify(provider).suggest(anyString());
        verifyNoMoreInteractions(provider);
    }

    @Test
    void rejectsProviderSelectionOutsideSessionWithBadGateway() {
        SuggestionProvider provider = mock(SuggestionProvider.class);
        when(provider.isAvailable()).thenReturn(true);
        UUID unknown = UUID.randomUUID();
        List<GuestSuggestionRecordDto.SongRecordDto> songs = java.util.stream.IntStream.range(0, 4)
                .mapToObj(index -> new GuestSuggestionRecordDto.SongRecordDto(UUID.randomUUID(), "Song " + index, "Artist", 900))
                .toList();
        String selections = "{\"songId\":\"" + unknown + "\",\"stage\":1,\"setNumber\":1}," + songs.subList(0, 3).stream()
                .map(song -> "{\"songId\":\"" + song.songId() + "\",\"stage\":1,\"setNumber\":1}")
                .collect(java.util.stream.Collectors.joining(","));
        when(provider.suggest(anyString())).thenReturn("{\"songs\":[" + selections + "]}");
        GuestSuggestionService service = new GuestSuggestionService(provider);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.suggest(new GuestSuggestionRecordDto(60, 1, null, null, null, songs)));

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatusCode());
        assertEquals("AI_SUGGESTION_FAILED", exception.getReason());
    }
}
