package com.fazpramim.library.application;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public final class TxtSongImportParser {
    private static final int MAX_LINES = 50;

    public List<ImportedSong> parse(String text) {
        List<ImportedSong> parsed = new ArrayList<>();
        List<Integer> invalidLines = new ArrayList<>();
        Set<String> titles = new HashSet<>();
        int nonblankCount = 0;
        String[] lines = (text == null ? "" : text).split("\\R", -1);
        for (int index = 0; index < lines.length; index++) {
            String line = lines[index];
            if (line.isBlank()) continue;
            nonblankCount++;
            if (nonblankCount > MAX_LINES) {
                throw new TxtSongImportException("TOO_MANY_IMPORT_LINES", List.of());
            }
            List<String> fields = parseCsvLine(line);
            if (fields == null || fields.size() != 2 || fields.get(0).isBlank() || fields.get(1).isBlank()) {
                invalidLines.add(index + 1);
                continue;
            }
            String title = fields.get(0).strip();
            String artist = fields.get(1).strip();
            if (titles.add(normalizeTitle(title))) parsed.add(new ImportedSong(title, artist));
        }
        if (nonblankCount == 0) throw new TxtSongImportException("EMPTY_IMPORT_FILE", List.of());
        if (!invalidLines.isEmpty()) throw new TxtSongImportException("INVALID_IMPORT_FORMAT", invalidLines);
        return List.copyOf(parsed);
    }

    public String normalizeTitle(String title) {
        return title.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private List<String> parseCsvLine(String line) {
        List<String> fields = new ArrayList<>(2);
        int position = 0;
        while (position <= line.length()) {
            StringBuilder field = new StringBuilder();
            if (position < line.length() && line.charAt(position) == '"') {
                position++;
                boolean closed = false;
                while (position < line.length()) {
                    char current = line.charAt(position++);
                    if (current == '"') {
                        if (position < line.length() && line.charAt(position) == '"') {
                            field.append('"');
                            position++;
                        } else {
                            closed = true;
                            break;
                        }
                    } else field.append(current);
                }
                if (!closed) return null;
                while (position < line.length() && Character.isWhitespace(line.charAt(position))) position++;
                if (position < line.length() && line.charAt(position) != ',') return null;
            } else {
                while (position < line.length() && line.charAt(position) != ',') {
                    char current = line.charAt(position++);
                    if (current == '"') return null;
                    field.append(current);
                }
            }
            fields.add(field.toString());
            if (position == line.length()) break;
            if (line.charAt(position) != ',') return null;
            position++;
            if (position == line.length()) {
                fields.add("");
                break;
            }
        }
        return fields;
    }
}
