package com.fazpramim.common.adapters.web;

import java.time.Instant;
import java.util.Map;

public record ApiError(
        Instant timestamp,
        int status,
        String code,
        String path,
        Map<String, Object> details
) {
}
