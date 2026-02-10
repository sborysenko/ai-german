package org.borysenko.ai.german.controller;

import org.borysenko.ai.german.model.Chapter;
import org.borysenko.ai.german.model.ChapterSummary;
import org.borysenko.ai.german.service.ChapterService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/books/{bookId}/chapters")
public class ChapterController {

    private final ChapterService chapterService;

    public ChapterController(ChapterService chapterService) {
        this.chapterService = chapterService;
    }

    @GetMapping
    public ResponseEntity<List<ChapterSummary>> listChapters(@PathVariable String bookId) {
        List<Chapter> chapters = chapterService.getChapters(bookId);
        if (chapters.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        List<ChapterSummary> summaries = chapters.stream()
                .map(c -> new ChapterSummary(c.id(), c.number(), c.title()))
                .toList();
        return ResponseEntity.ok(summaries);
    }

    @GetMapping("/{chapterId}")
    public ResponseEntity<Chapter> getChapter(@PathVariable String bookId,
                                              @PathVariable String chapterId) {
        Chapter chapter = chapterService.getChapter(bookId, chapterId);
        if (chapter == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(chapter);
    }
}
