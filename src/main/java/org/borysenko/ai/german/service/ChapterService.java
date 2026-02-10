package org.borysenko.ai.german.service;

import org.borysenko.ai.german.model.Chapter;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ChapterService {

    private final Map<String, List<Chapter>> chaptersByBook = new ConcurrentHashMap<>();

    public void saveChapters(String bookId, List<Chapter> chapters) {
        chaptersByBook.put(bookId, List.copyOf(chapters));
    }

    public List<Chapter> getChapters(String bookId) {
        return chaptersByBook.getOrDefault(bookId, List.of());
    }

    public Chapter getChapter(String bookId, String chapterId) {
        return getChapters(bookId).stream()
                .filter(c -> c.id().equals(chapterId))
                .findFirst()
                .orElse(null);
    }
}
