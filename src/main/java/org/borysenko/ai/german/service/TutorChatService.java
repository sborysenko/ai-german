package org.borysenko.ai.german.service;

import org.borysenko.ai.german.model.Chapter;
import org.borysenko.ai.german.model.ChatMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionTextParser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class TutorChatService {

    private static final Logger log = LoggerFactory.getLogger(TutorChatService.class);

    private final ChatClient chatClient;
    private final SimpleVectorStore vectorStore;
    private final String systemPromptTemplate;

    public TutorChatService(ChatClient chatClient, SimpleVectorStore vectorStore,
                            @Value("classpath:prompts/tutor-system-prompt.txt") Resource promptResource)
            throws IOException {
        this.chatClient = chatClient;
        this.vectorStore = vectorStore;
        this.systemPromptTemplate = promptResource.getContentAsString(StandardCharsets.UTF_8);
    }

    public Flux<String> chat(String bookId, Chapter chapter, String userMessage,
                             List<ChatMessage> history) {
        log.info("Chat request for book={}, chapter={}: {}", bookId, chapter.id(),
                userMessage.substring(0, Math.min(50, userMessage.length())));

        // Build RAG advisor filtered to the chapter's page range
        String filterExpr = String.format(
                "book_id == '%s' && page_number >= %d && page_number <= %d",
                bookId, chapter.startPage(), chapter.endPage());
        Filter.Expression filter = new FilterExpressionTextParser().parse(filterExpr);

        var retriever = VectorStoreDocumentRetriever.builder()
                .vectorStore(vectorStore)
                .similarityThreshold(0.5)
                .topK(5)
                .filterExpression(filter)
                .build();

        var ragAdvisor = RetrievalAugmentationAdvisor.builder()
                .documentRetriever(retriever)
                .build();

        // Build system prompt with chapter info
        String systemPrompt = systemPromptTemplate
                .replace("{chapterNumber}", String.valueOf(chapter.number()))
                .replace("{chapterTitle}", chapter.title());

        // Convert history to Spring AI messages
        List<Message> messages = new ArrayList<>();
        if (history != null) {
            for (ChatMessage msg : history) {
                if ("user".equals(msg.role())) {
                    messages.add(new UserMessage(msg.content()));
                } else if ("assistant".equals(msg.role())) {
                    messages.add(new AssistantMessage(msg.content()));
                }
            }
        }

        return chatClient.prompt()
                .system(systemPrompt)
                .messages(messages)
                .user(userMessage)
                .advisors(ragAdvisor)
                .stream()
                .content();
    }

    public String chatSync(String bookId, Chapter chapter, String userMessage,
                           List<ChatMessage> history) {
        log.info("Sync chat request for book={}, chapter={}", bookId, chapter.id());

        String filterExpr = String.format(
                "book_id == '%s' && page_number >= %d && page_number <= %d",
                bookId, chapter.startPage(), chapter.endPage());
        Filter.Expression filter = new FilterExpressionTextParser().parse(filterExpr);

        var retriever = VectorStoreDocumentRetriever.builder()
                .vectorStore(vectorStore)
                .similarityThreshold(0.5)
                .topK(5)
                .filterExpression(filter)
                .build();

        var ragAdvisor = RetrievalAugmentationAdvisor.builder()
                .documentRetriever(retriever)
                .build();

        String systemPrompt = systemPromptTemplate
                .replace("{chapterNumber}", String.valueOf(chapter.number()))
                .replace("{chapterTitle}", chapter.title());

        List<Message> messages = new ArrayList<>();
        if (history != null) {
            for (ChatMessage msg : history) {
                if ("user".equals(msg.role())) {
                    messages.add(new UserMessage(msg.content()));
                } else if ("assistant".equals(msg.role())) {
                    messages.add(new AssistantMessage(msg.content()));
                }
            }
        }

        return chatClient.prompt()
                .system(systemPrompt)
                .messages(messages)
                .user(userMessage)
                .advisors(ragAdvisor)
                .call()
                .content();
    }
}
