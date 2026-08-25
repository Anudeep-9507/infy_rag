package com.passportsahayak.rag.transform;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class QueryTransformationServiceTest {

    @Mock
    private RewriteQueryTransformer rewriteQueryTransformer;

    @Mock
    private CompressionQueryTransformer compressionQueryTransformer;

    @Mock
    private TranslationQueryTransformer translationQueryTransformer;

    @Mock
    private MultiQueryExpanderTransformer multiQueryExpanderTransformer;

    private QueryTransformationService service;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        service = new QueryTransformationService(
                rewriteQueryTransformer,
                compressionQueryTransformer,
                translationQueryTransformer,
                multiQueryExpanderTransformer
        );
    }

    @Test
    void transform_shouldExecuteAllTransformersInOrder() {
        String query = "Original Query";
        String history = "Some history";

        String rewritten = "Rewritten Query";
        String compressed = "Compressed Query";
        String translated = "Translated Query";
        List<String> expanded = List.of("Expanded 1", "Expanded 2");

        when(rewriteQueryTransformer.transform(query, history)).thenReturn(rewritten);
        when(compressionQueryTransformer.transform(rewritten)).thenReturn(compressed);
        when(translationQueryTransformer.transform(compressed)).thenReturn(translated);
        when(multiQueryExpanderTransformer.expand(translated)).thenReturn(expanded);

        List<String> result = service.transform(query, history);

        assertEquals(expanded, result);

        verify(rewriteQueryTransformer).transform(query, history);
        verify(compressionQueryTransformer).transform(rewritten);
        verify(translationQueryTransformer).transform(compressed);
        verify(multiQueryExpanderTransformer).expand(translated);
    }
}
