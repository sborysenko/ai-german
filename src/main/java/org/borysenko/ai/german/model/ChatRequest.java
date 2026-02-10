package org.borysenko.ai.german.model;

import java.util.List;

public record ChatRequest(String bookId, String chapterId, String message,
                          List<ChatMessage> history) {
}
