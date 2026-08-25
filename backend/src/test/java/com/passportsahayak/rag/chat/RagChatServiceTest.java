package com.passportsahayak.rag.chat;

import com.passportsahayak.pii.PIIRedactionResult;
import com.passportsahayak.pii.PIIRedactionService;
import com.passportsahayak.pii.PIIType;
import com.passportsahayak.rag.citation.Citation;
import com.passportsahayak.rag.prompt.ContextBuilder;
import com.passportsahayak.rag.prompt.PromptBuilder;
import com.passportsahayak.rag.prompt.RagContext;
import com.passportsahayak.rag.prompt.RagPrompt;
import com.passportsahayak.rag.retrieval.RetrievalService;
import com.passportsahayak.rag.retrieval.RetrievedChunk;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.mockito.MockitoAnnotations;
import org.mockito.ArgumentMatchers;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.passportsahayak.repository.AuditLogRepository;
import com.passportsahayak.repository.ChatMessageRepository;
import com.passportsahayak.repository.ChatSessionRepository;
import com.passportsahayak.rag.transform.QueryTransformationService;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RagChatServiceTest {

    @Mock
    private PIIRedactionService piiRedactionService;
    @Mock
    private QueryTransformationService queryTransformationService;
    @Mock
    private RetrievalService retrievalService;
    @Mock
    private ContextBuilder contextBuilder;
    @Mock
    private PromptBuilder promptBuilder;
    @Mock
    private AzureChatService azureChatService;
    @Mock
    private RagResponseService ragResponseService;
    @Mock
    private ChatSessionRepository chatSessionRepository;
    @Mock
    private ChatMessageRepository chatMessageRepository;
    @Mock
    private AuditLogRepository auditLogRepository;
    @Mock
    private ObjectMapper objectMapper;

    private RagChatService ragChatService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        ragChatService = new RagChatService(piiRedactionService, queryTransformationService, retrievalService, contextBuilder,
                promptBuilder, azureChatService, ragResponseService,
                chatSessionRepository, chatMessageRepository, auditLogRepository, objectMapper);
        
        com.passportsahayak.entity.ChatSession session = new com.passportsahayak.entity.ChatSession();
        session.setId(java.util.UUID.randomUUID());
        lenient().when(chatSessionRepository.save(any(com.passportsahayak.entity.ChatSession.class))).thenReturn(session);
    }

    @Test
    void chat_validQuery_executesCompleteRagFlow() {
        String originalQuery = "My PAN is ABCDE1234F. What are the rules?";
        String redactedQuery = "My PAN is [PAN-REDACTED]. What are the rules?";
        String audience = "APPLICANT";

        when(piiRedactionService.redact(originalQuery))
                .thenReturn(new PIIRedactionResult(redactedQuery, EnumSet.of(PIIType.PAN), 1));

        RetrievedChunk chunk = new RetrievedChunk();
        chunk.setContent("Rule 1");
        List<RetrievedChunk> chunks = List.of(chunk);
        when(queryTransformationService.transform(eq(redactedQuery), anyString())).thenReturn(List.of(redactedQuery));
        when(retrievalService.retrieve(ArgumentMatchers.<List<String>>any(), eq(audience), anyInt())).thenReturn(chunks);

        RagContext context = new RagContext("context string", chunks, false);
        when(contextBuilder.buildContext(chunks)).thenReturn(context);

        RagPrompt prompt = new RagPrompt("sys", "prompt", false);
        when(promptBuilder.buildPrompt(redactedQuery, context)).thenReturn(prompt);

        RagLlmResponse llmResponse = new RagLlmResponse("Answer", true, null);
        when(azureChatService.chat(prompt)).thenReturn(llmResponse);

        RagResponse expectedResponse = new RagResponse("Answer", List.of(new Citation()), false);
        when(ragResponseService.assembleResponse(llmResponse, context)).thenReturn(expectedResponse);

        RagResponse actualResponse = ragChatService.chat(originalQuery, audience, null, "trace");

        assertEquals(expectedResponse, actualResponse);

        verify(piiRedactionService).redact(originalQuery);
        verify(retrievalService).retrieve(ArgumentMatchers.<List<String>>any(), eq(audience), anyInt());
        verify(contextBuilder).buildContext(chunks);
        verify(promptBuilder).buildPrompt(redactedQuery, context);
        verify(azureChatService).chat(prompt);
        verify(ragResponseService).assembleResponse(llmResponse, context);
    }

    @Test
    void chat_blankQuery_throwsException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            ragChatService.chat("   ", "APPLICANT", null, "trace");
        });
        assertEquals("Query cannot be null or blank", ex.getMessage());

        verifyNoInteractions(piiRedactionService, retrievalService, contextBuilder, promptBuilder, azureChatService, ragResponseService);
    }

    @Test
    void chat_emptyRetrievalContext_producesFallback() {
        String query = "Valid query";
        String audience = "APPLICANT";

        when(piiRedactionService.redact(query))
                .thenReturn(new PIIRedactionResult(query, EnumSet.noneOf(PIIType.class), 0));

        when(queryTransformationService.transform(eq(query), anyString())).thenReturn(List.of(query));
        when(retrievalService.retrieve(ArgumentMatchers.<List<String>>any(), eq(audience), anyInt())).thenReturn(Collections.emptyList());

        RagContext emptyContext = new RagContext("", Collections.emptyList(), true);
        when(contextBuilder.buildContext(Collections.emptyList())).thenReturn(emptyContext);

        RagResponse expectedFallback = new RagResponse("No matching policy found. Please contact your nearest PSK/RPO.", Collections.emptyList(), true);
        when(ragResponseService.assembleResponse(null, emptyContext)).thenReturn(expectedFallback);

        RagResponse actualResponse = ragChatService.chat(query, audience, null, "trace");

        assertEquals(expectedFallback, actualResponse);

        verify(piiRedactionService).redact(query);
        verify(retrievalService).retrieve(ArgumentMatchers.<List<String>>any(), eq(audience), anyInt());
        verify(contextBuilder).buildContext(Collections.emptyList());
        
        // Azure should not be called when context is empty
        verifyNoInteractions(promptBuilder, azureChatService);
        verify(ragResponseService).assembleResponse(null, emptyContext);
    }

    @Test
    void chat_azureFailure_resultsInEscalated() {
        String query = "Valid query";
        String audience = "APPLICANT";

        when(piiRedactionService.redact(query))
                .thenReturn(new PIIRedactionResult(query, EnumSet.noneOf(PIIType.class), 0));

        RetrievedChunk chunk = new RetrievedChunk();
        List<RetrievedChunk> chunks = List.of(chunk);
        when(queryTransformationService.transform(eq(query), anyString())).thenReturn(List.of(query));
        when(retrievalService.retrieve(ArgumentMatchers.<List<String>>any(), eq(audience), anyInt())).thenReturn(chunks);

        RagContext context = new RagContext("context string", chunks, false);
        when(contextBuilder.buildContext(chunks)).thenReturn(context);

        RagPrompt prompt = new RagPrompt("sys", "prompt", false);
        when(promptBuilder.buildPrompt(query, context)).thenReturn(prompt);

        RagLlmResponse llmResponse = new RagLlmResponse(null, false, "Azure error");
        when(azureChatService.chat(prompt)).thenReturn(llmResponse);

        RagResponse expectedResponse = new RagResponse("An error occurred while generating the response. Please try again later.", Collections.emptyList(), true);
        when(ragResponseService.assembleResponse(llmResponse, context)).thenReturn(expectedResponse);

        RagResponse actualResponse = ragChatService.chat(query, audience, null, "trace");

        assertEquals(expectedResponse, actualResponse);
    }
}
