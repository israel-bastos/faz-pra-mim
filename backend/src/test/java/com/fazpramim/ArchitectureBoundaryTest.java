package com.fazpramim;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ArchitectureBoundaryTest {
    private static final Path SOURCE_ROOT = Path.of("src/main/java/com/fazpramim");

    @Test
    void productContextsDoNotDependOnOtherContextAdaptersOrPersistence() throws IOException {
        List<String> violations = new ArrayList<>();
        try (var files = Files.walk(SOURCE_ROOT)) {
            files.filter(path -> path.toString().endsWith(".java"))
                    .forEach(path -> inspectImports(path, violations));
        }

        assertTrue(violations.isEmpty(), () -> "Forbidden context dependencies:\n" + String.join("\n", violations));
    }

    @Test
    void commonDoesNotDependOnProductContexts() throws IOException {
        List<String> violations = new ArrayList<>();
        try (var files = Files.walk(SOURCE_ROOT.resolve("common"))) {
            files.filter(path -> path.toString().endsWith(".java"))
                    .forEach(path -> {
                        try {
                            String source = Files.readString(path);
                            if (source.contains("import com.fazpramim.account.")
                                    || source.contains("import com.fazpramim.library.")
                                    || source.contains("import com.fazpramim.repertoire.")) {
                                violations.add(path + " imports a product context");
                            }
                        } catch (IOException exception) {
                            throw new IllegalStateException(exception);
                        }
                    });
        }

        assertTrue(violations.isEmpty(), () -> String.join("\n", violations));
    }

    @Test
    void repertoireReadsSongsThroughTheLibraryOwnedQueryContract() throws IOException {
        List<Path> useCases;
        try (var files = Files.walk(SOURCE_ROOT.resolve("repertoire/application"))) {
            useCases = files.filter(path -> path.toString().endsWith("Service.java")).toList();
        }
        assertTrue(!useCases.isEmpty(), "Repertoire application services must exist");
        for (Path useCase : useCases) {
            String source = Files.readString(useCase);
            if (useCase.getFileName().toString().equals("GuestSuggestionService.java")) {
                assertTrue(!source.contains("SongRepository") && !source.contains("library.adapters.persistence"),
                        () -> useCase + " must not access persisted library data for transient guest songs");
                continue;
            }
            assertTrue(source.contains("LibrarySongQuery"), () -> useCase + " must use LibrarySongQuery");
            assertTrue(!source.contains("library.adapters.persistence") && !source.contains("SongRepository"),
                    () -> useCase + " must not import library persistence");
        }
    }

    private void inspectImports(Path path, List<String> violations) {
        try {
            String source = Files.readString(path);
            String packageName = source.lines().filter(line -> line.startsWith("package "))
                    .map(line -> line.substring("package ".length(), line.length() - 1)).findFirst().orElse("");
            String remainder = packageName.startsWith("com.fazpramim.")
                    ? packageName.substring("com.fazpramim.".length()) : "";
            if (remainder.isEmpty()) return;
            String context = remainder.split("\\.")[0];
            if (!List.of("account", "library", "repertoire").contains(context)) return;
            for (String line : source.lines().filter(value -> value.startsWith("import com.fazpramim." )).toList()) {
                String imported = line.substring("import ".length());
                if (imported.startsWith("com.fazpramim." + context + ".")) continue;
                if (imported.startsWith("com.fazpramim.common.")) continue;
                if (context.equals("account") || imported.contains(".adapters.") || imported.contains(".persistence.")) {
                    violations.add(path + " -> " + imported);
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
