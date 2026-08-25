package com.passportsahayak.rag.transform;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class MultiQueryExpanderTransformer {

    private final ChatModel chatModel;
    private final Resource promptResource;

    public MultiQueryExpanderTransformer(
            ChatModel chatModel,
            @Value("classpath:prompts/multi-query-expansion.st") Resource promptResource) {
        this.chatModel = chatModel;
        this.promptResource = promptResource;
    }

    public List<String> expand(String query) {
        PromptTemplate template = new PromptTemplate(promptResource);
        Prompt prompt = template.create(Map.of("query", query));

        String result = chatModel.call(prompt).getResult().getOutput().getText();
        
        if (result == null || result.isBlank()) {
            return List.of(query);
        }

        List<String> variations = Arrays.stream(result.split("\n"))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .collect(Collectors.toList());

        if (variations.isEmpty()) {
            return List.of(query);
        }
        
        return variations;
    }
}
