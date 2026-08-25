package com.passportsahayak.rag.chat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.passportsahayak.entity.AuditLog;
import com.passportsahayak.entity.ChatMessage;
import com.passportsahayak.entity.ChatMessageRole;
import com.passportsahayak.entity.ChatSession;
import com.passportsahayak.pii.PIIRedactionService;
import com.passportsahayak.rag.prompt.ContextBuilder;
import com.passportsahayak.rag.prompt.PromptBuilder;
import com.passportsahayak.rag.prompt.RagContext;
import com.passportsahayak.rag.prompt.RagPrompt;
import com.passportsahayak.rag.retrieval.RetrievalService;
import com.passportsahayak.rag.retrieval.RetrievedChunk;
import com.passportsahayak.rag.transform.QueryTransformationService;
import com.passportsahayak.repository.AuditLogRepository;
import com.passportsahayak.repository.ChatMessageRepository;
import com.passportsahayak.repository.ChatSessionRepository;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Flux;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class RagChatService {

    private final PIIRedactionService piiRedactionService;
    private final QueryTransformationService queryTransformationService;
    private final RetrievalService retrievalService;
    private final ContextBuilder contextBuilder;
    private final PromptBuilder promptBuilder;
    private final AzureChatService azureChatService;
    private final RagResponseService ragResponseService;
    private final ChatSessionRepository chatSessionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    public RagChatService(PIIRedactionService piiRedactionService,
                          QueryTransformationService queryTransformationService,
                          RetrievalService retrievalService,
                          ContextBuilder contextBuilder,
                          PromptBuilder promptBuilder,
                          AzureChatService azureChatService,
                          RagResponseService ragResponseService,
                          ChatSessionRepository chatSessionRepository,
                          ChatMessageRepository chatMessageRepository,
                          AuditLogRepository auditLogRepository,
                          ObjectMapper objectMapper) {
        this.piiRedactionService = piiRedactionService;
        this.queryTransformationService = queryTransformationService;
        this.retrievalService = retrievalService;
        this.contextBuilder = contextBuilder;
        this.promptBuilder = promptBuilder;
        this.azureChatService = azureChatService;
        this.ragResponseService = ragResponseService;
        this.chatSessionRepository = chatSessionRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.auditLogRepository = auditLogRepository;
        this.objectMapper = objectMapper;
    }

    public RagResponse chat(String query, String audience, String requestedSessionId, String traceId) {
        if (!StringUtils.hasText(query)) {
            throw new IllegalArgumentException("Query cannot be null or blank");
        }

        ChatSession session = handleSession(requestedSessionId);
        String sessionUuidStr = session.getId().toString();

        logAudit(traceId, "CHAT_REQUEST", "CHAT_SESSION", sessionUuidStr, 
                "role=" + audience + ", query redacted status=pending");

        // 1. Redact PII
        String redactedQuery = piiRedactionService.redact(query).getRedactedText();
        
        saveChatMessage(session, ChatMessageRole.USER, redactedQuery, null);

        // 2. Build history for follow-up context
        String history = buildConversationHistory(session);

        try {
            // 3. Transform Query
            List<String> transformedQueries = queryTransformationService.transform(redactedQuery, history);

            // 4. Retrieve chunks using transformed queries
            List<RetrievedChunk> chunks = retrievalService.retrieve(transformedQueries, audience, 5);
            logAudit(traceId, "RETRIEVAL", "CHAT_SESSION", sessionUuidStr, 
                    "retrieved chunks=" + (chunks != null ? chunks.size() : 0));

            // 5. Build context
            RagContext context = contextBuilder.buildContext(chunks);

            RagResponse response;
            // 6. Check for empty context
            if (context.isEmpty()) {
                response = ragResponseService.assembleResponse(null, context);
            } else {
                // 7. Build Grounded Prompt
                RagPrompt prompt = promptBuilder.buildPrompt(redactedQuery, context);

                // 8. Call Azure OpenAI
                RagLlmResponse llmResponse = azureChatService.chat(prompt);

                // 9. Assemble final response
                response = ragResponseService.assembleResponse(llmResponse, context);
            }

            response.setSessionId(sessionUuidStr);

            String serializedCitations = null;
            if (response.getCitations() != null && !response.getCitations().isEmpty()) {
                try {
                    serializedCitations = objectMapper.writeValueAsString(response.getCitations());
                } catch (Exception e) {
                    // Ignore serialization failure
                }
            }
            saveChatMessage(session, ChatMessageRole.ASSISTANT, response.getAnswer(), serializedCitations);
            
            logAudit(traceId, "CHAT_RESPONSE", "CHAT_SESSION", sessionUuidStr, 
                    "status=success, citations=" + response.getCitations().size() + ", escalated=" + response.isEscalated());

            return response;

        } catch (Exception ex) {
            logAudit(traceId, "CHAT_RESPONSE", "CHAT_SESSION", sessionUuidStr, 
                    "status=error, error=" + ex.getClass().getSimpleName());
            throw ex;
        } finally {
            session.setStatus("ACTIVE");
            chatSessionRepository.save(session);
        }
    }

    public Flux<ServerSentEvent<String>> streamChat(String query, String audience, String requestedSessionId, String traceId) {
        if (!StringUtils.hasText(query)) {
            return Flux.error(new IllegalArgumentException("Query cannot be null or blank"));
        }

        ChatSession session = handleSession(requestedSessionId);
        String sessionUuidStr = session.getId().toString();

        logAudit(traceId, "CHAT_REQUEST", "CHAT_SESSION", sessionUuidStr, 
                "role=" + audience + ", streaming=true");

        // 1. Redact PII
        String redactedQuery = piiRedactionService.redact(query).getRedactedText();
        saveChatMessage(session, ChatMessageRole.USER, redactedQuery, null);

        // 2. Build history
        String history = buildConversationHistory(session);

        try {
            // 3. Transform
            List<String> transformedQueries = queryTransformationService.transform(redactedQuery, history);

            // 4. Retrieve
            List<RetrievedChunk> chunks = retrievalService.retrieve(transformedQueries, audience, 5);
            logAudit(traceId, "RETRIEVAL", "CHAT_SESSION", sessionUuidStr, 
                    "retrieved chunks=" + (chunks != null ? chunks.size() : 0));

            // 5. Build context
            RagContext context = contextBuilder.buildContext(chunks);

            if (context.isEmpty()) {
                RagResponse response = ragResponseService.assembleResponse(null, context);
                response.setSessionId(sessionUuidStr);
                saveChatMessage(session, ChatMessageRole.ASSISTANT, response.getAnswer(), "[]");
                
                logAudit(traceId, "CHAT_RESPONSE", "CHAT_SESSION", sessionUuidStr, 
                        "status=success, citations=0, escalated=true");
                        
                return Flux.just(
                    ServerSentEvent.builder(response.getAnswer()).event("token").build(),
                    ServerSentEvent.builder("[]").event("citations").build(),
                    ServerSentEvent.builder("{\"sessionId\":\"" + sessionUuidStr + "\", \"escalated\":true}").event("complete").build()
                );
            }

            RagPrompt prompt = promptBuilder.buildPrompt(redactedQuery, context);
            StringBuilder answerBuilder = new StringBuilder();

            return azureChatService.streamChat(prompt)
                .map(chatResponse -> {
                    String token = (chatResponse.getResult() != null && chatResponse.getResult().getOutput() != null && chatResponse.getResult().getOutput().getText() != null) 
                                   ? chatResponse.getResult().getOutput().getText() : "";
                    if (token != null) {
                        answerBuilder.append(token);
                    }
                    return ServerSentEvent.builder(token != null ? token : "").event("token").build();
                })
                .concatWith(Flux.defer(() -> {
                    RagResponse response = ragResponseService.assembleResponse(new RagLlmResponse(answerBuilder.toString(), true, null), context);
                    response.setSessionId(sessionUuidStr);
                    
                    String serializedCitations = "[]";
                    try {
                        serializedCitations = objectMapper.writeValueAsString(response.getCitations());
                    } catch (Exception e) {}
                    
                    saveChatMessage(session, ChatMessageRole.ASSISTANT, answerBuilder.toString(), serializedCitations);
                    logAudit(traceId, "CHAT_RESPONSE", "CHAT_SESSION", sessionUuidStr, 
                            "status=success, citations=" + response.getCitations().size() + ", escalated=" + response.isEscalated());
                    
                    return Flux.just(
                        ServerSentEvent.builder(serializedCitations).event("citations").build(),
                        ServerSentEvent.builder("{\"sessionId\":\"" + sessionUuidStr + "\", \"escalated\":false}").event("complete").build()
                    );
                }))
                .onErrorResume(ex -> {
                    logAudit(traceId, "CHAT_RESPONSE", "CHAT_SESSION", sessionUuidStr, 
                            "status=error, error=" + ex.getClass().getSimpleName());
                    return Flux.just(ServerSentEvent.builder("Error generating response: " + ex.getMessage()).event("error").build());
                })
                .doFinally(signalType -> {
                    session.setStatus("ACTIVE");
                    chatSessionRepository.save(session);
                });

        } catch (Exception ex) {
            logAudit(traceId, "CHAT_RESPONSE", "CHAT_SESSION", sessionUuidStr, 
                    "status=error, error=" + ex.getClass().getSimpleName());
            return Flux.error(ex);
        }
    }

    private String buildConversationHistory(ChatSession session) {
        if (session.getMessages() == null || session.getMessages().isEmpty()) {
            return "";
        }
        return session.getMessages().stream()
                .sorted(Comparator.comparing(ChatMessage::getTimestamp))
                .limit(10) // Get the last 10 messages for context
                .map(msg -> msg.getRole() + ": " + msg.getContent())
                .collect(Collectors.joining("\n"));
    }

    private ChatSession handleSession(String requestedSessionId) {
        if (StringUtils.hasText(requestedSessionId)) {
            try {
                UUID uuid = UUID.fromString(requestedSessionId);
                return chatSessionRepository.findById(uuid)
                        .orElseThrow(() -> new IllegalArgumentException("Session ID not found"));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid Session ID format or not found");
            }
        } else {
            ChatSession session = new ChatSession();
            session.setStatus("ACTIVE");
            return chatSessionRepository.save(session);
        }
    }
    
    private void saveChatMessage(ChatSession session, ChatMessageRole role, String content, String citations) {
        ChatMessage message = new ChatMessage();
        message.setSession(session);
        message.setRole(role);
        message.setContent(content);
        message.setCitations(citations);
        chatMessageRepository.save(message);
    }
    
    private void logAudit(String traceId, String action, String resource, String resourceId, String details) {
        AuditLog auditLog = new AuditLog();
        auditLog.setTraceId(traceId);
        auditLog.setAction(action);
        auditLog.setResource(resource);
        auditLog.setResourceId(resourceId);
        auditLog.setDetails(details);
        auditLogRepository.save(auditLog);
    }
}
