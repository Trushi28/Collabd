package io.collabd.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "collabd")
public record CollabdProperties(
        Snapshot snapshot,
        Redis redis
) {
    public CollabdProperties {
        snapshot = snapshot == null ? new Snapshot("collabd-data") : snapshot;
        redis = redis == null ? new Redis(false) : redis;
    }

    public record Snapshot(String rootDir) {
        public Snapshot {
            rootDir = (rootDir == null || rootDir.isBlank()) ? "collabd-data" : rootDir;
        }
    }

    public record Redis(boolean enabled) {}
}
