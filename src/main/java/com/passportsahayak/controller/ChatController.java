package com.passportsahayak.controller;

import com.passportsahayak.dto.ChatRequest;
import com.passportsahayak.rag.chat.RagChatService;
import com.passportsahayak.rag.chat.RagResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/ai/passport/chat")
public class ChatController {

    private final RagChatService ragChatService;

    public ChatController(RagChatService ragChatService) {
        this.ragChatService = ragChatService;
    }

    @PostMapping(value = "/sync", consumes = "application/json", produces = "application/json")
    public ResponseEntity<?> chat(@RequestBody(required = false) ChatRequest request,
                                  @RequestHeader(value = "X-User-Role", defaultValue = "APPLICANT") String userRole,
                                  @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId) {
        
        if (request == null || !StringUtils.hasText(request.getQuery())) {
            return ResponseEntity.badRequest().body("Query cannot be null or blank");
        }

        if (userRole != null && 
            !userRole.equalsIgnoreCase("APPLICANT") && 
            !userRole.equalsIgnoreCase("OFFICIAL") && 
            !userRole.equalsIgnoreCase("ADMIN")) {
            return ResponseEntity.badRequest().body("Invalid X-User-Role header. Must be APPLICANT, OFFICIAL, or ADMIN.");
        }

        String traceId = StringUtils.hasText(correlationId) ? correlationId : java.util.UUID.randomUUID().toString();

        try {
            RagResponse response = ragChatService.chat(request.getQuery(), userRole, request.getSessionId(), traceId);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("An error occurred processing the chat request.");
        }
    }
    @PostMapping(value = "/async", consumes = "application/json", produces = org.springframework.http.MediaType.TEXT_EVENT_STREAM_VALUE)
    public reactor.core.publisher.Flux<org.springframework.http.codec.ServerSentEvent<String>> chatAsync(
            @RequestBody(required = false) ChatRequest request,
            @RequestHeader(value = "X-User-Role", defaultValue = "APPLICANT") String userRole,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId) {
            
        if (request == null || !StringUtils.hasText(request.getQuery())) {
            return reactor.core.publisher.Flux.error(new IllegalArgumentException("Query cannot be null or blank"));
        }

        if (userRole != null && 
            !userRole.equalsIgnoreCase("APPLICANT") && 
            !userRole.equalsIgnoreCase("OFFICIAL") && 
            !userRole.equalsIgnoreCase("ADMIN")) {
            return reactor.core.publisher.Flux.error(new IllegalArgumentException("Invalid X-User-Role header. Must be APPLICANT, OFFICIAL, or ADMIN."));
        }

        String traceId = StringUtils.hasText(correlationId) ? correlationId : java.util.UUID.randomUUID().toString();

        return ragChatService.streamChat(request.getQuery(), userRole, request.getSessionId(), traceId);
    }
}
