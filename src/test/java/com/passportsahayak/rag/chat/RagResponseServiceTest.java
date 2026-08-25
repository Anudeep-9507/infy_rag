package com.passportsahayak.rag.chat;

import com.passportsahayak.rag.citation.Citation;
import com.passportsahayak.rag.citation.CitationBuilder;
import com.passportsahayak.rag.prompt.RagContext;
import com.passportsahayak.rag.retrieval.RetrievedChunk;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RagResponseServiceTest {

    private CitationBuilder citationBuilder;
    private RagResponseService ragResponseService;

    @BeforeEach
    void setUp() {
        citationBuilder = mock(CitationBuilder.class);
        ragResponseService = new RagResponseService(citationBuilder);
    }

    @Test
    void assembleResponse_successfulLlmResponse_createsRagResponse() {
        RagLlmResponse llmResponse = new RagLlmResponse("Valid answer", true, null);
        RagContext context = new RagContext("context text", Collections.singletonList(new RetrievedChunk()), false);
        
        List<Citation> expectedCitations = Collections.singletonList(new Citation());
        when(citationBuilder.buildCitations(context.getChunksUsed())).thenReturn(expectedCitations);

        RagResponse response = ragResponseService.assembleResponse(llmResponse, context);

        assertFalse(response.isEscalated());
        assertEquals("Valid answer", response.getAnswer());
        assertEquals(expectedCitations, response.getCitations());
        verify(citationBuilder, times(1)).buildCitations(context.getChunksUsed());
    }

    @Test
    void assembleResponse_emptyContext_returnsFallbackAndEscalated() {
        RagLlmResponse llmResponse = new RagLlmResponse("Azure answer should not be used", true, null);
        RagContext emptyContext = new RagContext("", Collections.emptyList(), true);

        RagResponse response = ragResponseService.assembleResponse(llmResponse, emptyContext);

        assertTrue(response.isEscalated());
        assertEquals(RagResponseService.EMPTY_CONTEXT_FALLBACK, response.getAnswer());
        assertTrue(response.getCitations().isEmpty());
        // Empty context does not invoke citation builder or azure in higher layer, but we test service directly
        verifyNoInteractions(citationBuilder);
    }
    
    @Test
    void assembleResponse_nullContext_returnsFallbackAndEscalated() {
        RagLlmResponse llmResponse = new RagLlmResponse("Azure answer should not be used", true, null);

        RagResponse response = ragResponseService.assembleResponse(llmResponse, null);

        assertTrue(response.isEscalated());
        assertEquals(RagResponseService.EMPTY_CONTEXT_FALLBACK, response.getAnswer());
        assertTrue(response.getCitations().isEmpty());
        verifyNoInteractions(citationBuilder);
    }

    @Test
    void assembleResponse_failedLlmResponse_handledCleanly() {
        RagLlmResponse failedResponse = new RagLlmResponse(null, false, "Timeout error");
        RagContext context = new RagContext("context text", Collections.singletonList(new RetrievedChunk()), false);

        RagResponse response = ragResponseService.assembleResponse(failedResponse, context);

        assertTrue(response.isEscalated());
        assertEquals(RagResponseService.ERROR_FALLBACK, response.getAnswer());
        assertTrue(response.getCitations().isEmpty());
        verifyNoInteractions(citationBuilder);
    }

    @Test
    void assembleResponse_citationsComeFromRetrievedChunkOnly() {
        RagLlmResponse llmResponse = new RagLlmResponse("According to KB-FAKE...", true, null);
        RetrievedChunk chunk = new RetrievedChunk();
        chunk.setDocumentCode("KB-REAL");
        RagContext context = new RagContext("context text", Collections.singletonList(chunk), false);

        Citation realCitation = new Citation();
        realCitation.setDocumentCode("KB-REAL");
        when(citationBuilder.buildCitations(context.getChunksUsed())).thenReturn(Collections.singletonList(realCitation));

        RagResponse response = ragResponseService.assembleResponse(llmResponse, context);

        assertEquals(1, response.getCitations().size());
        assertEquals("KB-REAL", response.getCitations().get(0).getDocumentCode());
        // Note: Fake document code in LLM answer has no effect on citations
    }
}
