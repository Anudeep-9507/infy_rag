package com.passportsahayak.rag.chat;

import com.passportsahayak.rag.prompt.RagPrompt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * Service to interact with the Azure OpenAI ChatModel using RagPrompt.
 */
@Service
public class AzureChatService {

    private static final Logger log = LoggerFactory.getLogger(AzureChatService.class);

    private final ChatModel chatModel;

    public AzureChatService(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    /**
     * Sends a RagPrompt to the LLM and returns the response.
     * 
     * @param ragPrompt the constructed grounded prompt.
     * @return the RagLlmResponse containing the answer or error details.
     */
    public RagLlmResponse chat(RagPrompt ragPrompt) {
        if (ragPrompt == null || ragPrompt.isEmpty()) {
            log.warn("Received null or empty RagPrompt. Skipping LLM invocation.");
            return new RagLlmResponse(null, false, "RagPrompt is null or empty");
        }

        try {
            Message systemMessage = new SystemMessage(ragPrompt.getSystemPrompt());
            Message userMessage = new UserMessage(ragPrompt.getUserPrompt());
            Prompt prompt = new Prompt(List.of(systemMessage, userMessage));

            ChatResponse response = chatModel.call(prompt);

            if (response == null || response.getResult() == null || response.getResult().getOutput() == null) {
                log.warn("Received empty response structure from LLM");
                return new RagLlmResponse(null, false, "Received empty response from LLM");
            }

            String answer = response.getResult().getOutput().getText();
            if (!StringUtils.hasText(answer)) {
                log.warn("Received empty content from LLM answer");
                return new RagLlmResponse(null, false, "Received empty content from LLM");
            }

            return new RagLlmResponse(answer, true, null);

        } catch (Exception e) {
            log.error("Failed to invoke Azure OpenAI chat model: {}", e.getMessage(), e);
            return new RagLlmResponse(null, false, "ChatModel invocation failed: " + e.getMessage());
        }
    }

    /**
     * Streams the response from the LLM for the given RagPrompt.
     *
     * @param ragPrompt the constructed grounded prompt.
     * @return a Flux of ChatResponse representing the streaming answer.
     */
    public reactor.core.publisher.Flux<ChatResponse> streamChat(RagPrompt ragPrompt) {
        if (ragPrompt == null || ragPrompt.isEmpty()) {
            log.warn("Received null or empty RagPrompt. Skipping LLM invocation.");
            return reactor.core.publisher.Flux.error(new IllegalArgumentException("RagPrompt is null or empty"));
        }

        Message systemMessage = new SystemMessage(ragPrompt.getSystemPrompt());
        Message userMessage = new UserMessage(ragPrompt.getUserPrompt());
        Prompt prompt = new Prompt(List.of(systemMessage, userMessage));

        return chatModel.stream(prompt);
    }
}
