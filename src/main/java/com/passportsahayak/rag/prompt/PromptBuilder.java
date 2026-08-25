package com.passportsahayak.rag.prompt;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.ai.chat.prompt.PromptTemplate;

/**
 * Constructs a grounded prompt to be sent to the LLM.
 */
@Component
public class PromptBuilder {

    private final String systemInstruction;
    private final Resource userPromptResource;

    public PromptBuilder(
            @Value("classpath:prompts/rag-system.st") Resource systemPromptResource,
            @Value("classpath:prompts/rag-user.st") Resource userPromptResource) throws IOException {
        this.systemInstruction = StreamUtils.copyToString(systemPromptResource.getInputStream(), StandardCharsets.UTF_8).trim();
        this.userPromptResource = userPromptResource;
    }

    public RagPrompt buildPrompt(String userQuery, RagContext context) {
        if (userQuery == null || userQuery.trim().isEmpty()) {
            throw new IllegalArgumentException("User query cannot be null or blank");
        }

        if (context == null || context.isEmpty() || context.getContextText() == null || context.getContextText().trim().isEmpty()) {
            return new RagPrompt(null, null, true);
        }

        PromptTemplate userTemplate = new PromptTemplate(userPromptResource);
        String userPrompt = userTemplate.render(Map.of(
            "context", context.getContextText(),
            "question", userQuery.trim()
        ));
        
        // For backwards compatibility and the requested structure
        String combinedPrompt = String.format("""
                SYSTEM:
                %s
                
                %s""", systemInstruction, userPrompt);

        return new RagPrompt(systemInstruction, combinedPrompt, false);
    }
}
