package com.fazpramim.library.application;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TxtSongImportParserTest {
    private final TxtSongImportParser parser = new TxtSongImportParser();

    @Test
    void parsesQuotedCommasAndOmitsNormalizedTitleDuplicates() {
        var songs = parser.parse("\"Tempo, Rei\", Gilberto Gil\n\" tempo,  rei \", Outra Banda\nOutra, Artista");
        assertEquals(2, songs.size());
        assertEquals("Tempo, Rei", songs.getFirst().title());
        assertEquals("Gilberto Gil", songs.getFirst().artist());
    }

    @Test
    void rejectsTheWholeFileAndReportsMalformedLineNumbers() {
        TxtSongImportException error = assertThrows(TxtSongImportException.class,
                () -> parser.parse("Bom, Artista\n\"sem fechar, Artista\nRuim,Artista,Extra"));
        assertEquals(java.util.List.of(2, 3), error.getInvalidLines());
    }

    @Test
    void rejectsFilesWithoutNonblankLines() {
        TxtSongImportException error = assertThrows(TxtSongImportException.class, () -> parser.parse(" \r\n\t\n"));
        assertEquals("EMPTY_IMPORT_FILE", error.getCode());
    }

    @Test
    void keepsAccentsDistinctAndEnforcesTheFiftyNonblankLineLimit() {
        assertEquals(2, parser.parse("Ação, Banda\nacao, Banda").size());
        String fiftyLines = java.util.stream.IntStream.range(0, 50)
                .mapToObj(index -> "Música " + index + ", Banda").collect(java.util.stream.Collectors.joining("\n"));
        assertEquals(50, parser.parse(fiftyLines).size());
        TxtSongImportException error = assertThrows(TxtSongImportException.class,
                () -> parser.parse(fiftyLines + "\nMúsica 51, Banda"));
        assertEquals("TOO_MANY_IMPORT_LINES", error.getCode());
    }
}
