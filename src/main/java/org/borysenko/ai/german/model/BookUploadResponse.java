package org.borysenko.ai.german.model;

import java.util.List;

public record BookUploadResponse(String bookId, String title, List<ChapterSummary> chapters) {
}
