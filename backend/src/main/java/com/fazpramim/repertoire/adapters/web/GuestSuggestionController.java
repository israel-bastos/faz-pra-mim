package com.fazpramim.repertoire.adapters.web;

import com.fazpramim.repertoire.application.GuestSuggestionService;
import com.fazpramim.repertoire.domain.GuestRepertoireSuggestion;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.UUID;

@RestController
@RequestMapping("/api/repertoire-suggestions")
public class GuestSuggestionController {
    private static final String VISITOR_COOKIE = "guest-suggestion-id";
    private final GuestSuggestionService service;
    private final GuestSuggestionVisitor identity;
    private final boolean secureCookies;

    public GuestSuggestionController(GuestSuggestionService service, GuestSuggestionVisitor identity,
            @Value("${app.cookies-secure:true}") boolean secureCookies) {
        this.service = service;
        this.identity = identity;
        this.secureCookies = secureCookies;
    }

    @PostMapping
    public ResponseEntity<GuestRepertoireSuggestion> suggest(@RequestBody @Valid GuestSuggestionRecordDto input,
            @CookieValue(name = VISITOR_COOKIE, required = false) String cookie,
            @CookieValue(name = "XSRF-TOKEN") String csrfCookie, HttpServletResponse response) {
        var knownVisitor = identity.readCookie(cookie);
        UUID visitor = knownVisitor.orElseGet(() -> identity.fromCsrfCookie(csrfCookie));
        if (knownVisitor.isEmpty()) {
            response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(VISITOR_COOKIE, identity.writeCookie(visitor))
                    .httpOnly(true).secure(secureCookies).sameSite("Lax")
                    .path("/api/repertoire-suggestions").maxAge(Duration.ofDays(2)).build().toString());
        }
        return ResponseEntity.status(HttpStatus.OK).body(service.suggest(input, visitor));
    }
}
