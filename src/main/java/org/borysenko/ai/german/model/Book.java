package org.borysenko.ai.german.model;

import java.time.Instant;

public record Book(String id, String title, int pageCount, int chapterCount, Instant uploadedAt) {
}
