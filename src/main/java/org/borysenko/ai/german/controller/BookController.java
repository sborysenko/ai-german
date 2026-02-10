package org.borysenko.ai.german.controller;

import org.borysenko.ai.german.model.*;
import org.borysenko.ai.german.service.ChapterDetectionService;
import org.borysenko.ai.german.service.ChapterService;
import org.borysenko.ai.german.service.PdfIngestionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/books")
public class BookController {

    private static final Logger log = LoggerFactory.getLogger(BookController.class);

    private final PdfIngestionService pdfIngestionService;
    private final ChapterDetectionService chapterDetectionService;
    private final ChapterService chapterService;
    private final Map<String, Book> books = new ConcurrentHashMap<>();

    public BookController(PdfIngestionService pdfIngestionService,
                          ChapterDetectionService chapterDetectionService,
                          ChapterService chapterService) {
        this.pdfIngestionService = pdfIngestionService;
        this.chapterDetectionService = chapterDetectionService;
        this.chapterService = chapterService;
    }

    @PostMapping("/upload")
    public ResponseEntity<BookUploadResponse> uploadBook(@RequestParam("pdf") MultipartFile file) {
        log.info("Uploading book: {}", file.getOriginalFilename());

        try {
            String bookId = UUID.randomUUID().toString();
            ByteArrayResource resource = new ByteArrayResource(file.getBytes());

            // 1. Ingest PDF into vector store
            List<Document> pages = pdfIngestionService.ingestPdf(bookId, resource);

            // 2. Detect chapters
            List<Chapter> chapters = chapterDetectionService.detectChapters(bookId, pages);
            chapterService.saveChapters(bookId, chapters);

            // 3. Store book metadata
            String title = file.getOriginalFilename() != null
                    ? file.getOriginalFilename().replaceAll("\\.pdf$", "")
                    : "Uploaded Book";
            Book book = new Book(bookId, title, pages.size(), chapters.size(), Instant.now());
            books.put(bookId, book);

            // 4. Build response
            List<ChapterSummary> chapterSummaries = chapters.stream()
                    .map(c -> new ChapterSummary(c.id(), c.number(), c.title()))
                    .toList();

            return ResponseEntity.ok(new BookUploadResponse(bookId, title, chapterSummaries));

        } catch (Exception e) {
            log.error("Failed to process uploaded PDF", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/{bookId}")
    public ResponseEntity<Book> getBook(@PathVariable String bookId) {
        Book book = books.get(bookId);
        if (book == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(book);
    }
}
