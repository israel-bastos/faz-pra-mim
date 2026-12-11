package com.fazpramim.library.application;

import java.util.List;

public final class TxtSongImportException extends RuntimeException {
    private final String code;
    private final List<Integer> invalidLines;

    public TxtSongImportException(String code, List<Integer> invalidLines) {
        super(code);
        this.code = code;
        this.invalidLines = List.copyOf(invalidLines);
    }
    public String getCode() { return code; }
    public List<Integer> getInvalidLines() { return invalidLines; }
}
