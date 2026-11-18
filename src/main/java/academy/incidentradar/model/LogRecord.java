package academy.incidentradar.model;

import java.time.OffsetDateTime;

public record LogRecord(
        String remoteAddr,
        String remoteUser,
        OffsetDateTime timestamp,
        String method,
        String resource,
        String protocol,
        int statusCode,
        long bodyBytesSent,
        String referer,
        String userAgent) {}
