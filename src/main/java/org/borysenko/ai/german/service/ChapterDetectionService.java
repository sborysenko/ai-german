package org.borysenko.ai.german.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.borysenko.ai.german.model.Chapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ChapterDetectionService {

    private static final Logger log = LoggerFactory.getLogger(ChapterDetectionService.class);
    private static final Pattern CHAPTER_PATTERN = Pattern.compile(
            "(?i)^\\s*(Kapitel|Lektion|Einheit|Modul|Thema)\\s+(\\d+)\\b[:\\s.-]*(.*)$",
            Pattern.MULTILINE
    );

    private final ChatClient chatClient;
    private final ObjectMapper objectMapper;
    private final String chapterDetectionPrompt;

    public ChapterDetectionService(ChatClient chatClient, ObjectMapper objectMapper,
                                   @Value("classpath:prompts/chapter-detection-prompt.txt") Resource promptResource)
            throws IOException {
        this.chatClient = chatClient;
        this.objectMapper = objectMapper;
        this.chapterDetectionPrompt = promptResource.getContentAsString(StandardCharsets.UTF_8);
    }

    public List<Chapter> detectChapters(String bookId, List<Document> pages) {
        // Try heuristic detection first
        List<Chapter> chapters = heuristicDetection(bookId, pages);
        if (!chapters.isEmpty()) {
            log.info("Heuristic detection found {} chapters", chapters.size());
            return chapters;
        }

        // Fall back to AI-based detection
        log.info("Heuristic detection found no chapters, using AI detection");
        return aiDetection(bookId, pages);
    }

    private List<Chapter> heuristicDetection(String bookId, List<Document> pages) {
        List<Chapter> chapters = new ArrayList<>();

        for (int i = 0; i < pages.size(); i++) {
            String text = pages.get(i).getText();
            // Only check the first 500 chars of each page
            String preview = text.substring(0, Math.min(500, text.length()));

            Matcher matcher = CHAPTER_PATTERN.matcher(preview);
            if (matcher.find()) {
                int number = Integer.parseInt(matcher.group(2));
                String title = matcher.group(3).trim();
                if (title.isEmpty()) {
                    title = matcher.group(1) + " " + number;
                }

                chapters.add(new Chapter(
                        UUID.randomUUID().toString(),
                        bookId,
                        number,
                        title,
                        i + 1,  // startPage (1-indexed)
                        0,      // endPage - will be filled below
                        ""
                ));
            }
        }

        // Fill in end pages
        for (int i = 0; i < chapters.size(); i++) {
            int endPage = (i + 1 < chapters.size())
                    ? chapters.get(i + 1).startPage() - 1
                    : pages.size();
            chapters.set(i, new Chapter(
                    chapters.get(i).id(),
                    chapters.get(i).bookId(),
                    chapters.get(i).number(),
                    chapters.get(i).title(),
                    chapters.get(i).startPage(),
                    endPage,
                    chapters.get(i).topicSummary()
            ));
        }

        return chapters;
    }

    private List<Chapter> aiDetection(String bookId, List<Document> pages) {
        StringBuilder pageIndex = new StringBuilder();
        for (int i = 0; i < pages.size(); i++) {
            String text = pages.get(i).getText();
            String preview = text.substring(0, Math.min(150, text.length()))
                    .replaceAll("\\s+", " ");
            pageIndex.append("Page ").append(i + 1).append(": ").append(preview).append("\n");
        }

        try {
            String response = chatClient.prompt()
                    .system(chapterDetectionPrompt)
                    .user(pageIndex.toString())
                    .call()
                    .content();

            // Extract JSON from response (may be wrapped in markdown code block)
            String json = extractJson(response);
            List<ChapterDto> dtos = objectMapper.readValue(json, new TypeReference<>() {});

            return dtos.stream()
                    .map(dto -> new Chapter(
                            UUID.randomUUID().toString(),
                            bookId,
                            dto.number(),
                            dto.title(),
                            dto.startPage(),
                            dto.endPage(),
                            dto.topics() != null ? dto.topics() : ""
                    ))
                    .toList();

        } catch (Exception e) {
            log.error("AI chapter detection failed, using fallback", e);
            return fallbackDetection(bookId, pages);
        }
    }

    private List<Chapter> fallbackDetection(String bookId, List<Document> pages) {
        // Split into equal sections of ~20 pages each
        int pagesPerChapter = 20;
        int numChapters = Math.max(1, (pages.size() + pagesPerChapter - 1) / pagesPerChapter);
        List<Chapter> chapters = new ArrayList<>();

        for (int i = 0; i < numChapters; i++) {
            int startPage = i * pagesPerChapter + 1;
            int endPage = Math.min((i + 1) * pagesPerChapter, pages.size());
            chapters.add(new Chapter(
                    UUID.randomUUID().toString(),
                    bookId,
                    i + 1,
                    "Section " + (i + 1),
                    startPage,
                    endPage,
                    ""
            ));
        }
        return chapters;
    }

    private String extractJson(String response) {
        // Try to extract JSON array from markdown code block
        int start = response.indexOf('[');
        int end = response.lastIndexOf(']');
        if (start >= 0 && end > start) {
            return response.substring(start, end + 1);
        }
        return response;
    }

    private record ChapterDto(int number, String title, int startPage, int endPage, String topics) {}
}
