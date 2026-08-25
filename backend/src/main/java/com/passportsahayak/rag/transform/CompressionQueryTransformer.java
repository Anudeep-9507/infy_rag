package com.passportsahayak.rag.transform;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class CompressionQueryTransformer {

    private final ChatModel chatModel;
    private final Resource promptResource;

    public CompressionQueryTransformer(
            ChatModel chatModel,
            @Value("classpath:prompts/query-compression.st") Resource promptResource) {
        this.chatModel = chatModel;
        this.promptResource = promptResource;
    }

    public String transform(String query) {
        PromptTemplate template = new PromptTemplate(promptResource);
        Prompt prompt = template.create(Map.of("query", query));

        String compressed = chatModel.call(prompt).getResult().getOutput().getText();
        return compressed != null ? compressed.trim() : query;
    }
}
