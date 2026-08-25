package com.passportsahayak.rag.chat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.passportsahayak.entity.AuditLog;
import com.passportsahayak.entity.ChatMessage;
import com.passportsahayak.entity.ChatSession;
import com.passportsahayak.pii.PIIRedactionService;
import com.passportsahayak.pii.PIIRedactionResult;
import com.passportsahayak.pii.PIIType;
import com.passportsahayak.rag.prompt.ContextBuilder;
import com.passportsahayak.rag.prompt.PromptBuilder;
import com.passportsahayak.rag.prompt.RagContext;
import com.passportsahayak.rag.retrieval.RetrievalService;
import com.passportsahayak.repository.AuditLogRepository;
import com.passportsahayak.repository.ChatMessageRepository;
import com.passportsahayak.repository.ChatSessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.Optional;
import java.util.UUID;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RagChatServiceSessionTest {

    @Mock private PIIRedactionService piiRedactionService;
    @Mock private com.passportsahayak.rag.transform.QueryTransformationService queryTransformationService;
    @Mock private RetrievalService retrievalService;
    @Mock private ContextBuilder contextBuilder;
    @Mock private PromptBuilder promptBuilder;
    @Mock private AzureChatService azureChatService;
    @Mock private RagResponseService ragResponseService;
    @Mock private ChatSessionRepository chatSessionRepository;
    @Mock private ChatMessageRepository chatMessageRepository;
    @Mock private AuditLogRepository auditLogRepository;
    @Mock private ObjectMapper objectMapper;

    @InjectMocks
    private RagChatService ragChatService;

    @BeforeEach
    void setUp() {
    }

    @Test
    void testNewSessionCreatedWhenNoSessionIdProvided() {
        String query = "My passport is lost, my name is John Doe";
        String audience = "APPLICANT";
        String traceId = "trace-123";

        ChatSession mockSession = new ChatSession();
        mockSession.setId(UUID.randomUUID());
        when(chatSessionRepository.save(any(ChatSession.class))).thenReturn(mockSession);
        
        PIIRedactionResult redactedResult = new PIIRedactionResult("My passport is lost, my name is [PERSON_NAME]", java.util.EnumSet.noneOf(PIIType.class), 1);
        when(piiRedactionService.redact(query)).thenReturn(redactedResult);
        
        when(queryTransformationService.transform(eq("My passport is lost, my name is [PERSON_NAME]"), anyString()))
            .thenReturn(List.of("My passport is lost, my name is [PERSON_NAME]"));
        
        RagContext emptyContext = new RagContext("", Collections.emptyList(), true);
        when(contextBuilder.buildContext(any())).thenReturn(emptyContext);
        
        RagResponse fallbackResponse = new RagResponse("I cannot help with that.", Collections.emptyList(), false);
        when(ragResponseService.assembleResponse(null, emptyContext)).thenReturn(fallbackResponse);

        RagResponse response = ragChatService.chat(query, audience, null, traceId);

        assertNotNull(response);
        assertEquals(mockSession.getId().toString(), response.getSessionId());

        verify(chatSessionRepository, times(2)).save(any(ChatSession.class)); // 1 inside handleSession, 1 in finally block
        verify(chatMessageRepository, times(2)).save(any(ChatMessage.class));
        verify(auditLogRepository, times(3)).save(any(AuditLog.class));
    }

    @Test
    void testExistingSessionReused() {
        String query = "My passport is lost";
        String audience = "APPLICANT";
        String traceId = "trace-123";
        UUID existingSessionId = UUID.randomUUID();

        ChatSession mockSession = new ChatSession();
        mockSession.setId(existingSessionId);
        when(chatSessionRepository.findById(existingSessionId)).thenReturn(Optional.of(mockSession));
        
        PIIRedactionResult redactedResult = new PIIRedactionResult("My passport is lost", java.util.EnumSet.noneOf(PIIType.class), 0);
        when(piiRedactionService.redact(query)).thenReturn(redactedResult);
        
        when(queryTransformationService.transform(eq("My passport is lost"), anyString()))
            .thenReturn(List.of("My passport is lost"));
        
        RagContext emptyContext = new RagContext("", Collections.emptyList(), true);
        when(contextBuilder.buildContext(any())).thenReturn(emptyContext);
        
        RagResponse fallbackResponse = new RagResponse("Response", Collections.emptyList(), false);
        when(ragResponseService.assembleResponse(null, emptyContext)).thenReturn(fallbackResponse);

        RagResponse response = ragChatService.chat(query, audience, existingSessionId.toString(), traceId);

        assertEquals(existingSessionId.toString(), response.getSessionId());
        verify(chatSessionRepository, never()).save(argThat(s -> s.getId() == null)); // shouldn't create new
        verify(chatSessionRepository, times(1)).save(mockSession); // update in finally
    }

    @Test
    void testInvalidSessionIdThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> 
            ragChatService.chat("query", "APPLICANT", "invalid-uuid", "trace-123"));
    }
    
    @Test
    void testValidButNonExistentSessionIdThrowsException() {
        UUID randomId = UUID.randomUUID();
        when(chatSessionRepository.findById(randomId)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> 
            ragChatService.chat("query", "APPLICANT", randomId.toString(), "trace-123"));
    }

    @Test
    void testRawPiiNotPersisted() {
        String query = "My SSN is 123-456-7890";
        String redactedText = "My SSN is [SSN]";
        
        ChatSession mockSession = new ChatSession();
        mockSession.setId(UUID.randomUUID());
        when(chatSessionRepository.save(any(ChatSession.class))).thenReturn(mockSession);
        
        when(piiRedactionService.redact(query)).thenReturn(new PIIRedactionResult(redactedText, java.util.EnumSet.noneOf(PIIType.class), 1));
        when(queryTransformationService.transform(eq(redactedText), anyString())).thenReturn(List.of(redactedText));
        
        RagContext emptyContext = new RagContext("", Collections.emptyList(), true);
        when(contextBuilder.buildContext(any())).thenReturn(emptyContext);
        when(ragResponseService.assembleResponse(null, emptyContext)).thenReturn(new RagResponse("Okay", null, false));

        ragChatService.chat(query, "APPLICANT", null, "trace-123");

        ArgumentCaptor<ChatMessage> messageCaptor = ArgumentCaptor.forClass(ChatMessage.class);
        verify(chatMessageRepository, times(2)).save(messageCaptor.capture());
        
        ChatMessage userMessage = messageCaptor.getAllValues().get(0);
        assertEquals(redactedText, userMessage.getContent());
        assertNotEquals(query, userMessage.getContent()); // Raw PII is not there
    }

    @Test
    void testAuditRecordsHaveCorrectSessionIdAndTraceId() {
        String query = "Hello";
        String traceId = "custom-trace-id";
        
        ChatSession mockSession = new ChatSession();
        UUID sessionId = UUID.randomUUID();
        mockSession.setId(sessionId);
        when(chatSessionRepository.save(any(ChatSession.class))).thenReturn(mockSession);
        when(piiRedactionService.redact(query)).thenReturn(new PIIRedactionResult("Hello", java.util.EnumSet.noneOf(PIIType.class), 0));
        when(queryTransformationService.transform(eq("Hello"), anyString())).thenReturn(List.of("Hello"));
        
        RagContext emptyContext = new RagContext("", Collections.emptyList(), true);
        when(contextBuilder.buildContext(any())).thenReturn(emptyContext);
        when(ragResponseService.assembleResponse(null, emptyContext)).thenReturn(new RagResponse("Hi", null, false));

        ragChatService.chat(query, "APPLICANT", null, traceId);

        ArgumentCaptor<AuditLog> auditCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, times(3)).save(auditCaptor.capture());
        
        for (AuditLog log : auditCaptor.getAllValues()) {
            assertEquals(traceId, log.getTraceId());
            assertEquals("CHAT_SESSION", log.getResource());
            assertEquals(sessionId.toString(), log.getResourceId());
        }
    }
}
