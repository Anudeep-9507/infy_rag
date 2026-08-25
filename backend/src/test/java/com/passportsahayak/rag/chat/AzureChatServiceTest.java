package com.passportsahayak.rag.chat;

import com.passportsahayak.rag.prompt.RagPrompt;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AzureChatServiceTest {

    private ChatModel chatModel;
    private AzureChatService azureChatService;

    @BeforeEach
    void setUp() {
        chatModel = mock(ChatModel.class);
        azureChatService = new AzureChatService(chatModel);
    }

    @Test
    void testValidRagPromptProducesResponse() {
        RagPrompt ragPrompt = new RagPrompt("System instructions", "User query context", false);

        Generation generation = new Generation(new AssistantMessage("Mocked Answer"));
        ChatResponse chatResponse = new ChatResponse(List.of(generation));
        when(chatModel.call(any(Prompt.class))).thenReturn(chatResponse);

        RagLlmResponse response = azureChatService.chat(ragPrompt);

        assertTrue(response.isSuccess());
        assertEquals("Mocked Answer", response.getAnswer());
        assertNull(response.getErrorMessage());

        // Verify prompt structure
        ArgumentCaptor<Prompt> promptCaptor = ArgumentCaptor.forClass(Prompt.class);
        verify(chatModel, times(1)).call(promptCaptor.capture());

        Prompt capturedPrompt = promptCaptor.getValue();
        List<Message> messages = capturedPrompt.getInstructions();
        assertEquals(2, messages.size());

        assertTrue(messages.get(0) instanceof SystemMessage);
        assertEquals("System instructions", messages.get(0).getText());

        assertTrue(messages.get(1) instanceof UserMessage);
        assertEquals("User query context", messages.get(1).getText());
    }

    @Test
    void testNullRagPromptDoesNotInvokeAzure() {
        RagLlmResponse response = azureChatService.chat(null);

        assertFalse(response.isSuccess());
        assertEquals("RagPrompt is null or empty", response.getErrorMessage());
        assertNull(response.getAnswer());

        verify(chatModel, never()).call(any(Prompt.class));
    }

    @Test
    void testEmptyRagPromptDoesNotInvokeAzure() {
        RagPrompt emptyPrompt = new RagPrompt("Sys", "User", true);
        RagLlmResponse response = azureChatService.chat(emptyPrompt);

        assertFalse(response.isSuccess());
        assertEquals("RagPrompt is null or empty", response.getErrorMessage());
        assertNull(response.getAnswer());

        verify(chatModel, never()).call(any(Prompt.class));
    }

    @Test
    void testChatModelExceptionIsHandled() {
        RagPrompt ragPrompt = new RagPrompt("System instructions", "User query", false);

        when(chatModel.call(any(Prompt.class))).thenThrow(new RuntimeException("API Timeout"));

        RagLlmResponse response = azureChatService.chat(ragPrompt);

        assertFalse(response.isSuccess());
        assertNull(response.getAnswer());
        assertTrue(response.getErrorMessage().contains("API Timeout"));
    }

    @Test
    void testEmptyLlmResponseIsHandled() {
        RagPrompt ragPrompt = new RagPrompt("System instructions", "User query context", false);

        // Empty Generation
        Generation generation = new Generation(new AssistantMessage(""));
        ChatResponse chatResponse = new ChatResponse(List.of(generation));
        when(chatModel.call(any(Prompt.class))).thenReturn(chatResponse);

        RagLlmResponse response = azureChatService.chat(ragPrompt);

        assertFalse(response.isSuccess());
        assertNull(response.getAnswer());
        assertEquals("Received empty content from LLM", response.getErrorMessage());
    }

    @Test
    void testNullOutputContentIsHandled() {
        RagPrompt ragPrompt = new RagPrompt("System", "User", false);

        Generation generation = new Generation(new AssistantMessage(""));
        ChatResponse chatResponse = new ChatResponse(List.of(generation));
        when(chatModel.call(any(Prompt.class))).thenReturn(chatResponse);

        RagLlmResponse response = azureChatService.chat(ragPrompt);

        assertFalse(response.isSuccess());
        assertNull(response.getAnswer());
        assertEquals("Received empty content from LLM", response.getErrorMessage());
    }
}
