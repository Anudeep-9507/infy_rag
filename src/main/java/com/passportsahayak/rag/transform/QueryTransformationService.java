package com.passportsahayak.rag.transform;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class QueryTransformationService {

    private final RewriteQueryTransformer rewriteQueryTransformer;
    private final CompressionQueryTransformer compressionQueryTransformer;
    private final TranslationQueryTransformer translationQueryTransformer;
    private final MultiQueryExpanderTransformer multiQueryExpanderTransformer;

    public QueryTransformationService(
            RewriteQueryTransformer rewriteQueryTransformer,
            CompressionQueryTransformer compressionQueryTransformer,
            TranslationQueryTransformer translationQueryTransformer,
            MultiQueryExpanderTransformer multiQueryExpanderTransformer) {
        this.rewriteQueryTransformer = rewriteQueryTransformer;
        this.compressionQueryTransformer = compressionQueryTransformer;
        this.translationQueryTransformer = translationQueryTransformer;
        this.multiQueryExpanderTransformer = multiQueryExpanderTransformer;
    }

    public List<String> transform(String query, String conversationHistory) {
        // 1. Rewrite with history
        String rewritten = rewriteQueryTransformer.transform(query, conversationHistory);
        // 2. Compress conversational elements
        String compressed = compressionQueryTransformer.transform(rewritten);
        // 3. Translate to English
        String translated = translationQueryTransformer.transform(compressed);
        // 4. Expand for recall
        return multiQueryExpanderTransformer.expand(translated);
    }
}
