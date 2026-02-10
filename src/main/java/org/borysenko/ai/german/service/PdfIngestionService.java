package org.borysenko.ai.german.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.pdf.config.PdfDocumentReaderConfig;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PdfIngestionService {

    private static final Logger log = LoggerFactory.getLogger(PdfIngestionService.class);

    private final SimpleVectorStore vectorStore;

    public PdfIngestionService(SimpleVectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public List<Document> ingestPdf(String bookId, Resource pdfResource) {
        log.info("Ingesting PDF for book: {}", bookId);

        PagePdfDocumentReader reader = new PagePdfDocumentReader(pdfResource,
                PdfDocumentReaderConfig.builder()
                        .withPagesPerDocument(1)
                        .build());

        List<Document> pages = reader.read();
        log.info("Read {} pages from PDF", pages.size());

        // Tag each page with bookId and page number
        for (int i = 0; i < pages.size(); i++) {
            pages.get(i).getMetadata().put("book_id", bookId);
            pages.get(i).getMetadata().put("page_number", i + 1);
        }

        // Split into smaller chunks for embedding
        TokenTextSplitter splitter = new TokenTextSplitter(800, 350, 5, 10000, true);
        List<Document> chunks = splitter.apply(pages);
        log.info("Split into {} chunks", chunks.size());

        // Store in vector store
        vectorStore.add(chunks);
        log.info("Added chunks to vector store");

        return pages;
    }

    public void tagChunksWithChapter(String bookId, String chapterId, int startPage, int endPage) {
        // Re-tag existing documents with chapter_id based on page range
        // SimpleVectorStore doesn't support in-place metadata updates,
        // so we track chapter-page mappings in ChapterService instead
        // and use page-based filtering at query time
    }
}
