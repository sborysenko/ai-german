package org.borysenko.ai.german.model;

public record Chapter(String id, String bookId, int number, String title,
                      int startPage, int endPage, String topicSummary) {
}
