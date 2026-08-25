package com.passportsahayak.rag.transform;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class RewriteQueryTransformer {

    private final ChatModel chatModel;
    private final Resource promptResource;

    public RewriteQueryTransformer(
            ChatModel chatModel,
            @Value("classpath:prompts/query-rewrite.st") Resource promptResource) {
        this.chatModel = chatModel;
        this.promptResource = promptResource;
    }

    public String transform(String query, String conversationHistory) {
        if (conversationHistory == null || conversationHistory.isBlank()) {
            return query; // Nothing to rewrite based on history
        }

        PromptTemplate template = new PromptTemplate(promptResource);
        Prompt prompt = template.create(Map.of(
                "history", conversationHistory,
                "query", query
        ));

        String rewritten = chatModel.call(prompt).getResult().getOutput().getText();
        return rewritten != null ? rewritten.trim() : query;
    }
}
