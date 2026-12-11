package com.fazpramim.library.adapters.musicbrainz;

import com.fazpramim.library.application.MusicBrainzCatalog;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class MusicBrainzConfiguration {
    @Bean
    MusicBrainzCatalog musicBrainzCatalog(@Value("${integrations.musicbrainz.base-url}") String baseUrl,
            @Value("${integrations.musicbrainz.user-agent}") String userAgent) {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(8));
        RestClient restClient = RestClient.builder().requestFactory(requestFactory).build();
        return new MusicBrainzRestClient(restClient, new JsonMapper(), userAgent, URI.create(baseUrl));
    }
}
