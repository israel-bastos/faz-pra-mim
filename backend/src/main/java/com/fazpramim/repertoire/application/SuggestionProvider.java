package com.fazpramim.repertoire.application;

public interface SuggestionProvider {
    boolean isAvailable();
    String suggest(String prompt);
}
