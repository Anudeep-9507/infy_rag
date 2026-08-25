package com.passportsahayak.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.passportsahayak.dto.ChatRequest;
import com.passportsahayak.rag.chat.RagChatService;
import com.passportsahayak.rag.chat.RagResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ChatController.class)
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RagChatService ragChatService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void chat_validRequest_returnsRagResponse() throws Exception {
        ChatRequest request = new ChatRequest("What are the fees?");
        RagResponse response = new RagResponse("The fees are 1500.", Collections.emptyList(), false);

        when(ragChatService.chat(eq("What are the fees?"), eq("APPLICANT"), any(), any())).thenReturn(response);

        mockMvc.perform(post("/ai/passport/chat/sync")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("The fees are 1500."))
                .andExpect(jsonPath("$.escalated").value(false));
    }

    @Test
    void chat_missingRoleHeader_defaultsToApplicant() throws Exception {
        ChatRequest request = new ChatRequest("Query");
        RagResponse response = new RagResponse("Answer", Collections.emptyList(), false);

        when(ragChatService.chat(eq("Query"), eq("APPLICANT"), any(), any())).thenReturn(response);

        mockMvc.perform(post("/ai/passport/chat/sync")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    void chat_withRoleHeader_passesRoleToService() throws Exception {
        ChatRequest request = new ChatRequest("Query");
        RagResponse response = new RagResponse("Answer", Collections.emptyList(), false);

        when(ragChatService.chat(eq("Query"), eq("OFFICIAL"), any(), any())).thenReturn(response);

        mockMvc.perform(post("/ai/passport/chat/sync")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-User-Role", "OFFICIAL")
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    void chat_withAdminRoleHeader_passesRoleToService() throws Exception {
        ChatRequest request = new ChatRequest("Query");
        RagResponse response = new RagResponse("Answer", Collections.emptyList(), false);

        when(ragChatService.chat(eq("Query"), eq("ADMIN"), any(), any())).thenReturn(response);

        mockMvc.perform(post("/ai/passport/chat/sync")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-User-Role", "ADMIN")
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    void chat_blankQuery_returnsBadRequest() throws Exception {
        ChatRequest request = new ChatRequest("   ");

        mockMvc.perform(post("/ai/passport/chat/sync")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
    
    @Test
    void chat_noBody_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/ai/passport/chat/sync")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }
    @Test
    void chat_invalidRoleHeader_returnsBadRequest() throws Exception {
        ChatRequest request = new ChatRequest("Query");

        mockMvc.perform(post("/ai/passport/chat/sync")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-User-Role", "INVALID_ROLE")
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Invalid X-User-Role header. Must be APPLICANT, OFFICIAL, or ADMIN."));
    }

    @Test
    void chatAsync_validRequest_returnsStream() throws Exception {
        ChatRequest request = new ChatRequest("What are the fees?");
        
        when(ragChatService.streamChat(eq("What are the fees?"), eq("APPLICANT"), any(), any()))
            .thenReturn(reactor.core.publisher.Flux.just(
                org.springframework.http.codec.ServerSentEvent.builder("token").event("token").build()
            ));

        mockMvc.perform(post("/ai/passport/chat/async")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM));
    }
}
