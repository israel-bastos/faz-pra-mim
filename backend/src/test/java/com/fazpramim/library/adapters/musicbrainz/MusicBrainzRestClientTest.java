package com.fazpramim.library.adapters.musicbrainz;

import com.fazpramim.library.domain.MusicBrainzMetadata;
import com.fazpramim.library.domain.MusicBrainzRecording;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

class MusicBrainzRestClientTest {
    private MockRestServiceServer server;
    private MusicBrainzRestClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new MusicBrainzRestClient(builder.build(), new JsonMapper(), "FazPraMim/0.1.0 (https://example.test)", URI.create("https://musicbrainz.test/ws/2"));
    }

    @Test
    void searchesRecordingsByTitleAndArtistAndMapsDuration() {
        server.expect(request -> {
                    var uri = request.getURI();
                    assertEquals("/ws/2/recording", uri.getPath());
                    org.junit.jupiter.api.Assertions.assertTrue(uri.getQuery().contains("recording"));
                    org.junit.jupiter.api.Assertions.assertTrue(uri.getQuery().contains("artist"));
                })
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("User-Agent", "FazPraMim/0.1.0 (https://example.test)"))
                .andRespond(withSuccess("""
                        {"recordings":[{"id":"a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11","title":"Evidências","score":100,"length":255000,"artist-credit":[{"name":"Chitãozinho & Xororó"}]}]}
                        """, org.springframework.http.MediaType.APPLICATION_JSON));

        List<MusicBrainzRecording> recordings = client.search("Evidências", "Chitãozinho & Xororó");

        assertEquals(1, recordings.size());
        assertEquals("Evidências", recordings.getFirst().title());
        assertEquals("Chitãozinho & Xororó", recordings.getFirst().artist());
        assertEquals(255, recordings.getFirst().durationSeconds());
        assertEquals(100, recordings.getFirst().score());
        server.verify();
    }

    @Test
    void looksUpGenresAndWritingCreditsForASelectedRecording() {
        server.expect(request -> {
                    var uri = request.getURI();
                    assertEquals("/ws/2/recording/a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11", uri.getPath());
                    org.junit.jupiter.api.Assertions.assertTrue(uri.getQuery().contains("genres"));
                    org.junit.jupiter.api.Assertions.assertTrue(uri.getQuery().contains("work-rels"));
                })
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {"id":"a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11","title":"Evidências","length":255000,"genres":[{"name":"sertanejo"}],"relations":[{"type":"composer","artist":{"name":"José Augusto"}},{"type":"lyricist","artist":{"name":"Paulo Sérgio Valle"}}]}
                        """, org.springframework.http.MediaType.APPLICATION_JSON));

        MusicBrainzMetadata metadata = client.lookup("a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11");

        assertEquals("Evidências", metadata.title());
        assertEquals("José Augusto, Paulo Sérgio Valle", metadata.author());
        assertEquals("sertanejo", metadata.genre());
        assertEquals(255, metadata.durationSeconds());
        server.verify();
    }

    @Test
    void retriesOnceWhenMusicBrainzTemporarilyReturnsServiceUnavailable() {
        String response = """
                {"recordings":[{"id":"a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11","title":"Song","score":100,"artist-credit":[{"name":"Artist"}]}]}
                """;
        server.expect(request -> assertEquals("/ws/2/recording", request.getURI().getPath()))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        server.expect(request -> assertEquals("/ws/2/recording", request.getURI().getPath()))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(response, org.springframework.http.MediaType.APPLICATION_JSON));

        List<MusicBrainzRecording> recordings = client.search("Song", "Artist");

        assertEquals(1, recordings.size());
        assertEquals("a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11", recordings.getFirst().recordingId());
        server.verify();
    }

    @Test
    void startsSequentialRequestsAtLeastTwelveHundredMillisecondsApart() {
        String response = "{\"recordings\":[]}";
        server.expect(request -> assertEquals("/ws/2/recording", request.getURI().getPath()))
                .andRespond(withSuccess(response, org.springframework.http.MediaType.APPLICATION_JSON));
        server.expect(request -> assertEquals("/ws/2/recording", request.getURI().getPath()))
                .andRespond(withSuccess(response, org.springframework.http.MediaType.APPLICATION_JSON));

        long startedAt = System.nanoTime();
        client.search("Song", "Artist");
        client.search("Song", "Artist");
        long elapsedMillis = java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);

        org.junit.jupiter.api.Assertions.assertTrue(elapsedMillis >= 1_100,
                () -> "Two MusicBrainz requests started in " + elapsedMillis + "ms");
        server.verify();
    }

    @Test
    void returnsStableUnavailableCodeAfterServiceUnavailabilityRetries() {
        for (int attempt = 0; attempt < 3; attempt++) {
            server.expect(request -> assertEquals("/ws/2/recording", request.getURI().getPath()))
                    .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        }

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> client.search("Song", "Artist"));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
        assertEquals("MUSICBRAINZ_UNAVAILABLE", exception.getReason());
        server.verify();
    }
}
