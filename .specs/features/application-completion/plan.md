# Finalizar a aplicação Faz Pra Mim

**Approved**:

> Implement this plan with **tlc-implement**. Every criterion becomes a check
> with proof; no open question is settled by the builder.

## Problem

The application already has connected account, library, manual planning, AI
planning, and history flows. The account and JWT rules are documented, but the
end-to-end session lifecycle still needs a conformance pass. MusicBrainz and
Gemini have initial adapters, while domain ownership and provider boundaries
remain incomplete. Saved repertoires currently behave as immutable snapshots:
they have no required title, edit/delete lifecycle, or metrics. The domain map
and architecture notes also describe some capabilities as future work even
though code now exists.

As a result, an artist cannot manage titled saved repertoires or use the agreed
history metrics, and future changes can continue to couple business rules to
JPA and provider details.

When this plan ships, an artist can use a verified account session, manage
titled repertories under the agreed edit rules, see history-based rotation
metrics, and use MusicBrainz and Gemini through testable contracts while the
current interface layout remains in place.

## Shape

This reuses the current account and library flows, the existing manual/AI
drafts, the MusicBrainz catalog port, and the current interface. Backend rules
stay in application/domain services covered by tests; deterministic metric
calculations use a dedicated tested frontend module over account-scoped
occurrence data.

1. Account requests enter `account` (exists); session services issue and
   validate the configured cookies and JWT claims before protected calls.
2. Library operations enter `library` (exists); it owns songs, genres, imports,
   and the MusicBrainz catalog port and adapter.
3. Manual/AI repertoire operations enter `repertoire` (door 1); it consumes
   songs through a library-owned query contract, owns drafts and saved
   repertories, and calls a suggestion-provider port implemented by Gemini.
4. Creating a saved repertoire writes its current editable form and one
   immutable occurrence (door 2); edits and deletion affect only the current
   form, while the occurrence remains available to metrics.
5. `frontend/src/app/library.tsx` (exists) loads the user's current library and occurrences; a pure metrics
   module derives “Toda hora”, “Faz tempo”, frequency, periodicity, and artist
   counts without changing stored history.

```mermaid
sequenceDiagram
    participant UI as Frontend
    participant A as Account
    participant L as Music Library
    participant R as Repertoire
    participant DB as PostgreSQL
    UI->>A: 1. Login, refresh, or protected request
    A-->>UI: 1. Session cookies and authenticated account scope
    UI->>R: 3. Save manual or AI draft with required title
    R->>L: 3. Resolve/validate account-owned song selections
    L-->>R: 3. Library song contract
    R->>DB: 4. Save editable repertoire and immutable occurrence
    UI->>R: 5. Read active repertories and occurrences
    R->>DB: 5. Account-scoped read
    DB-->>UI: 5. Current repertories and occurrence records
```

**Domain grouping proposed for this plan**

- `account` owns the shared artist/band account, profile, local credentials,
  email tokens, and sessions.
- `library` owns songs, genre catalog, TXT import, and metadata enrichment.
  MusicBrainz remains behind its existing `MusicBrainzCatalog` port.
- `repertoire` owns manual and AI drafts, saved repertories, immutable
  occurrences, and their metrics. History/metrics stay inside this context
  because they use the same occurrence lifecycle and language.
- `common` stays limited to stable cross-cutting HTTP/error types and shared
  technical behavior. It does not own product rules.
- The backend remains one synchronous modular application. No separate
  services, queue, or asynchronous processing are introduced.

Gemini moves behind a repertoire-owned suggestion-provider port and an adapter
that translates provider requests/responses. Domain services validate account
ownership, duplicate IDs, stage/set compatibility, and response shape. The
MusicBrainz adapter continues translating provider data into library-owned
types, enforcing the 1.2-second request interval and preserving manual values.

**Changes underneath**

| Front | What changes |
| --- | --- |
| domain | `library` currently contains planner services and persistence models. Move repertoire behavior to `repertoire`; other modules consume explicit contracts, never another module's JPA models or repositories. |
| stored data | Add mutable saved repertory data with `title VARCHAR(100) NOT NULL`; retain immutable occurrence records and copied song facts. Remove existing pre-launch test repertory records before the new lifecycle is applied; account and library rows remain. |
| readers | `/library` reads active saved repertories and occurrence records; print uses the current saved version; metrics use immutable occurrences, including occurrences whose operational repertory was deleted. |
| integrations | Keep MusicBrainz behind its existing catalog port; move Gemini provider calls and response parsing behind a repertoire-owned port/adapter. |
| documentation | Reconcile `docs/arquitetura.md` and `docs/mapa-dominios.md` with the shipped modules and distinguish decisions from future deployment/licensing work. |

```mermaid
erDiagram
    ACCOUNT_PROFILE ||--o{ SONG : owns
    ACCOUNT_PROFILE ||--o{ SAVED_REPERTOIRE : owns
    SAVED_REPERTOIRE ||--|{ SAVED_REPERTOIRE_SONG : contains
    ACCOUNT_PROFILE ||--o{ REPERTOIRE_OCCURRENCE : records
    REPERTOIRE_OCCURRENCE ||--|{ REPERTOIRE_OCCURRENCE_SONG : copies
    SAVED_REPERTOIRE o|--o| REPERTOIRE_OCCURRENCE : originated
```

New: `SavedRepertoire` and its copied current song rows; immutable
`RepertoireOccurrence` and its copied occurrence song rows. Occurrence song
rows keep song ID, title, artist, author, genre, duration, stage, set, and
position so later library edits/deletion do not rewrite history. No stored
metric aggregates are added. One-way constraints: saved title is non-null and
at most 100 characters (door 2); each initial repertory creation produces one
immutable occurrence; deleting the current repertory nulls its optional source
reference but never deletes its occurrence.

```mermaid
stateDiagram-v2
    [*] --> Active : create with required title
    Active --> Active : edit title, same-classification songs, or order
    Active --> Deleted : delete operational repertory
    Active --> OccurrenceRecorded : initial creation records occurrence
    OccurrenceRecorded --> OccurrenceRecorded : edits/deletion preserve it
```

## Surface

| Route | In | Out | Status | Who |
| --- | --- | --- | --- | --- |
| `POST /api/account-sessions` (exists) | email, password | session cookies | `200`, invalid credentials `401` | Anyone; protected data remains account-scoped |
| `POST /api/refresh-tokens` (exists) | refresh cookie, CSRF header | rotated cookies | `200`, invalid/expired token `401`, CSRF `403` | Anyone with a valid refresh cookie |
| `GET /api/repertoires` (contract changes) | none | active saved repertories with title and current songs | `200`, unauthenticated `401` | Authenticated account only |
| `POST /api/repertoires` (input changes) | required title, 1–100 characters | created manual saved repertory | `201`, invalid title/draft `400`, unauthenticated `401`, CSRF `403` | Authenticated account only |
| `GET /api/repertoires/{id}` (new) | repertory ID | current saved repertory | `200`, missing/foreign `404`, unauthenticated `401` | Authenticated owner only |
| `PUT /api/repertoires/{id}` (new) | title, ordered song IDs | updated current repertory | `200`, invalid edit `400`, missing/foreign `404`, unauthenticated `401`, CSRF `403` | Authenticated owner only |
| `DELETE /api/repertoires/{id}` (new) | repertory ID | no body | `200`, missing/foreign `404`, unauthenticated `401`, CSRF `403` | Authenticated owner only |
| `POST /api/ai-repertoire-drafts/snapshots` (input changes) | required title, 1–100 characters | created AI saved repertory | `201`, invalid title/draft `400`, unauthenticated `401`, CSRF `403` | Authenticated account only |
| `GET /api/repertoire-occurrences` (new) | none | account-scoped immutable occurrence records | `200` (empty list when none), unauthenticated `401` | Authenticated account only |

All mutations require the existing CSRF cookie/header pair. Existing login,
refresh, repertoire draft, library, MusicBrainz, and Gemini paths otherwise keep
their current purpose. The frontend updates with the same API contract change.

## Landing

| One-way door | Literal shape | Alternative rejected |
| --- | --- | --- |
| Domain module boundaries | Keep one backend process; establish `account`, `library`, and `repertoire` ownership and forbid imports of another context's adapters/persistence. | Separate deployable services; rejected because the approved architecture is one synchronous modular application and no independent operations need exists. |
| Current repertory versus historical occurrence | `SavedRepertoire` is mutable; `RepertoireOccurrence` is immutable. Its optional source reference uses `ON DELETE SET NULL`; account ID and copied songs remain. | Mutate one snapshot row for edits; rejected because it would rewrite the first-saved occurrence used by metrics. |
| Required title and legacy rows | `title VARCHAR(100) NOT NULL`; remove existing pre-launch saved-repertoire test data before applying this lifecycle. Do not delete account or library rows. | Invent a title for legacy test snapshots; rejected by the user's instruction that those repertories will be deleted. |
| API contract | Reuse `/api/repertoires` for the active saved collection, adding item CRUD; add `/api/repertoire-occurrences` for immutable metric history. | Keep treating snapshots as current repertories; rejected because edits/deletion and original occurrence have different lifecycles. |

- No other part of this work is hard to reverse.

## Criteria

### S1: Account sessions match the approved lifecycle (P1)

The existing login and JWT flows match ADR-003/004 across API and frontend.

**Acceptance Criteria**

1. WHEN a confirmed account logs in with valid credentials THEN the API SHALL return `200`, set an `ACCESS-TOKEN` HttpOnly cookie for 15 minutes, set a rotated opaque `REFRESH-TOKEN` HttpOnly cookie for 30 days, and store only the refresh-token hash.
2. IF credentials are invalid or the email is unconfirmed THEN the API SHALL return `401` and SHALL NOT create an authenticated session.
3. WHEN a valid refresh token is used THEN the API SHALL revoke it and issue a new one; IF the old token is reused THEN the API SHALL return `401`.
4. WHEN a user logs out THEN the API SHALL revoke only that session's refresh token and clear its cookies; an issued access JWT MAY remain valid for no longer than 15 minutes.
5. WHEN a password reset succeeds THEN the API SHALL increment `credentialVersion`, revoke every refresh session, and reject every older access JWT on its next protected request.
6. IF a state-changing authenticated request has no valid CSRF header THEN the API SHALL return `403` and SHALL NOT apply the mutation.
7. WHEN the browser refreshes an authenticated route with a valid refresh cookie THEN the frontend SHALL restore the session and current account; IF refresh fails THEN it SHALL return to the login route.

### S2: Domain and provider boundaries are explicit (P1)

Account, library, repertoire, and provider behavior can change behind owned
contracts in the existing modular monolith.

**Acceptance Criteria**

1. WHEN the domain map is updated THEN it SHALL assign profile/session, library/import/metadata, and planning/saved-repertoire/occurrence/metrics responsibilities to the three contexts described in `Shape`.
2. WHEN a repertoire use case reads a song THEN it SHALL use the library query contract and SHALL NOT import `library.adapters.persistence` or a library repository.
3. WHEN an architecture boundary check runs THEN it SHALL fail if `account` imports `library` or `repertoire`, if a context imports another context's persistence/adapters, or if `common` imports a product context.
4. WHEN MusicBrainz returns a candidate THEN the library SHALL link only a normalized exact title-and-artist match, fill only empty author/genre/duration fields, and preserve every manually supplied value.
5. WHILE the MusicBrainz adapter sends requests THEN it SHALL start requests at least 1.2 seconds apart; IF unavailable THEN it SHALL return `MUSICBRAINZ_UNAVAILABLE` and keep the frontend queue resumable.
6. WHEN MusicBrainz returns no valid exact match THEN the song SHALL remain in the library without an MBID or imported metadata.
7. WHEN Gemini returns a suggestion THEN the repertoire use case SHALL accept only unique IDs from that account's library, valid stage/set combinations, and unknown duration as `null`.
8. IF Gemini is unconfigured, unavailable, or returns invalid data THEN the API SHALL return a stable error code, preserve the AI draft, and tests SHALL use a fake provider without paid calls.

### S3: Saved repertories have separate editable and historical lifecycles (P1)

An artist creates a titled repertory, edits only the allowed fields, and can
remove its operational version without losing its original metric occurrence.

**Acceptance Criteria**

1. WHEN a user creates a manual or AI repertory with a nonblank 1–100-character title THEN the API SHALL return `201`, save the current repertory, and create exactly one immutable occurrence with copied song facts.
2. IF a title is blank or longer than 100 characters THEN the API SHALL return `400 INVALID_REPERTOIRE_TITLE` and SHALL create neither record.
3. WHEN the owner edits a saved repertory THEN the API SHALL allow only title changes, reordering within existing sets, or replacement by an account-owned library song with the same saved classification; it SHALL keep set, moment, song count, duration, genre, intention, and notes unchanged.
4. WHEN a saved song is replaced THEN the API SHALL preserve its set and moment and SHALL NOT reject the edit because total duration exceeds the original target.
5. WHEN a saved repertory is edited or deleted THEN its occurrence SHALL retain the first-saved song IDs, titles, artists, and timestamp and SHALL NOT be updated or duplicated.
6. WHEN the owner deletes a saved repertory THEN the API SHALL remove it from `GET /api/repertoires`, delete its current song rows, and retain its occurrence in `GET /api/repertoire-occurrences`.
7. IF a user reads, edits, or deletes another account's repertory THEN the API SHALL return `404` and SHALL NOT disclose or change it.
8. WHEN the versioned migration establishes the new lifecycle THEN it SHALL remove only pre-launch saved-repertoire test records and SHALL preserve account, credential, and library records.
9. WHEN the database starts with the new schema THEN every saved repertory row SHALL have a non-null title of at most 100 characters.

### S4: History metrics show rotation for songs and artists (P1)

The history area in the current interface shows the agreed “Toda hora” and
“Faz tempo” views with deterministic metrics.

**Acceptance Criteria**

1. WHEN a user opens history metrics THEN the frontend SHALL use only that account's current library songs and immutable occurrence records.
2. WHEN a song appears in an occurrence THEN its count SHALL increase once for that occurrence; editing/deleting the current repertory SHALL NOT change the count.
3. WHEN an artist has one or more songs in an occurrence THEN the artist SHALL count once for that repertory regardless of song count; “songs by artist” SHALL count distinct songs in the current library.
4. WHEN artist values differ only by case or external/repeated whitespace THEN metrics SHALL group them together; accents and punctuation SHALL remain significant and original labels SHALL remain unchanged.
5. WHILE a song or artist has at least five appearances THEN it SHALL appear in “Toda hora”; at exactly five song appearances the interface SHALL show the repetition alert.
6. WHEN “Faz tempo” is shown THEN songs and artists SHALL be ordered with never-recorded items first, followed by the oldest last appearance.
7. WHEN an item has at least two occurrence timestamps THEN its periodicity SHALL equal the arithmetic mean elapsed days between consecutive appearances rounded to one decimal place; with fewer than two it SHALL be omitted.
8. WHEN the account has no occurrences THEN “Toda hora” SHALL be empty and “Faz tempo” SHALL show current library songs/artists as never recorded.

### S5: The current interface completes the main journeys (P1)

The product retains its current visual layout while making the account,
repertoire, and metrics flows understandable and accessible.

**Acceptance Criteria**

1. WHEN a user saves a manual or AI draft THEN the current interface SHALL request a required title before sending the create request and SHALL show that title after a `201` response.
2. WHEN a user opens a saved repertory THEN the interface SHALL display its title and current songs and SHALL expose only title, same-classification replacement, and reordering within each set for editing.
3. WHEN a user prints a saved repertory after editing THEN the printed view SHALL contain the current title and song order while its metric occurrence remains unchanged.
4. WHEN a user selects “Toda hora” or “Faz tempo” THEN the interface SHALL show both song and artist results, relevant counts/last appearance, and periodicity only when defined.
5. WHILE an affected screen is loading, empty, unauthorized, or in error THEN the interface SHALL show that state using central pt-BR catalog keys and preserve saved user data.
6. WHEN affected screens render at viewport widths 360 and 1280 pixels THEN they SHALL have no horizontal page overflow and all actions SHALL remain keyboard-operable with accessible labels.
7. WHEN a user completes registration, email confirmation, login, library editing/import, manual and AI saves, saved-repertory edit/delete, printing, and metric viewing THEN each operation SHALL use that account's data and display a catalog-backed result.

## Out of scope

| Excluded | Why |
| --- | --- |
| Render, Vercel, Neon production setup, deployment, and importing local data | The user explicitly deferred publication until the application is consolidated. |
| MusicBrainz commercial plan/licensing purchase | Required before a commercial public launch, but it is an external go-live prerequisite rather than application code. |
| Social login, per-member identities/roles, streaming, and native app-store release | Outside the approved first-version product scope. |
| Additional file formats, PDF/OCR import, actual concert confirmation, and AI-created metrics | Product documentation leaves these outside the current MVP. |
| Visual redesign or using `/demo` as the required layout | User confirmed the layout currently in use is ready and should be preserved. |
| Live paid Gemini calls in tests | Provider behavior is tested with a fake; real provider usage can incur cost and is not needed for deterministic checks. |

## Assumptions

| Assumption | Chosen default | Rationale | Confirmed? |
| --- | --- | --- | --- |
| Account/JWT behavior | Existing ADR-003/004 rules remain binding; this plan audits and fixes conformance, not product policy. | The user asked to finalize login/JWT and the rules are already approved. | y |
| Domain deployment | Keep `account`, `library`, `repertoire`, and `common` in one synchronous modular backend. | Existing architecture decision; no service split or async infrastructure is approved. | y |
| UI source | Preserve the currently used functional screens; no new `/demo` dependency or redesign. | User explicitly confirmed the current layout is ready. | y |
| Legacy saved repertories | Remove existing pre-launch repertory records during the database lifecycle change; preserve accounts and songs. | User said old repertories will be deleted so new rows can require a title. | y |
| Artist appearance count | Count an artist once per repertoire if at least one song appears; count distinct current-library songs separately. | The user approved this interpretation. | y |
| Metric calculations | Calculate deterministically from the current library plus all immutable occurrences; no metric aggregate tables. | Keeps history authoritative and avoids cache invalidation. | y |
| Test provider calls | Use local fakes/mocks for MusicBrainz and Gemini; do not call paid Gemini in automated tests. | External calls are unstable and Gemini calls can cost money. | y |

**Open questions:** none - the user confirmed artist appearance counting.

## Differences from the source

| Source shows | Product shows | Confirmed |
| --- | --- | --- |
| `docs/decisoes.md` previously directed functional screens to follow `/demo`. | Preserve the layout currently in use; no redesign or `/demo` dependency. | y - AD-009 |

## Sources

- `docs/retomada.md` - current implementation state and new application-first focus.
- `docs/produto.md` - account, library, planning, saved repertory, history, and
  metric behavior.
- `docs/decisoes.md` and ADR-003/004 - approved account/session behavior and
  newly confirmed repertory/metric decisions AD-004–AD-009.
- `docs/arquitetura.md` and `docs/mapa-dominios.md` - approved modular
  architecture and current candidate domain map.
- `backend/src/main/java/com/fazpramim/account/adapters/security/SecurityConfiguration.java`
  and `account/application/AccountAuthenticationService.java` - current JWT,
  cookie, CSRF, and session implementation.
- `backend/src/main/java/com/fazpramim/library/application/MusicBrainzCatalog.java`,
  `library/adapters/musicbrainz/MusicBrainzRestClient.java`, and
  `library/application/AiPlannerService.java` - provider boundaries and current
  integration behavior.
- `backend/src/main/java/com/fazpramim/library/application/PlannerService.java`,
  `library/adapters/persistence/RepertoireSnapshotModel.java`, and
  `frontend/src/app/library.tsx` - current saved-repertoire lifecycle and UI.
- User instructions in this conversation - include metrics, preserve the
  current layout, purge old saved test repertories, require a title, preserve
  the original metric occurrence on edit, and restrict edits as stated above.
