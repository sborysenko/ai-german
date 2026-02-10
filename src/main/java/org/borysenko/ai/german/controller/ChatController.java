package org.borysenko.ai.german.controller;

import org.borysenko.ai.german.model.Chapter;
import org.borysenko.ai.german.model.ChatRequest;
import org.borysenko.ai.german.model.ChatResponse;
import org.borysenko.ai.german.service.ChapterService;
import org.borysenko.ai.german.service.TutorChatService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final TutorChatService tutorChatService;
    private final ChapterService chapterService;

    public ChatController(TutorChatService tutorChatService, ChapterService chapterService) {
        this.tutorChatService = tutorChatService;
        this.chapterService = chapterService;
    }

    @PostMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> chat(@RequestBody ChatRequest request) {
        Chapter chapter = chapterService.getChapter(request.bookId(), request.chapterId());
        if (chapter == null) {
            return Flux.error(new IllegalArgumentException("Chapter not found"));
        }

        return tutorChatService.chat(
                request.bookId(),
                chapter,
                request.message(),
                request.history()
        );
    }

    @PostMapping("/sync")
    public ResponseEntity<ChatResponse> chatSync(@RequestBody ChatRequest request) {
        Chapter chapter = chapterService.getChapter(request.bookId(), request.chapterId());
        if (chapter == null) {
            return ResponseEntity.notFound().build();
        }

        String response = tutorChatService.chatSync(
                request.bookId(),
                chapter,
                request.message(),
                request.history()
        );

        return ResponseEntity.ok(new ChatResponse(response));
    }
}
