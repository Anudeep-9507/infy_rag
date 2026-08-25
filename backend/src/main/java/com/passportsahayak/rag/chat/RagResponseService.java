package com.passportsahayak.rag.chat;

import com.passportsahayak.rag.citation.Citation;
import com.passportsahayak.rag.citation.CitationBuilder;
import com.passportsahayak.rag.prompt.RagContext;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Service
public class RagResponseService {

    public static final String EMPTY_CONTEXT_FALLBACK = "No matching policy found. Please contact your nearest PSK/RPO.";
    public static final String ERROR_FALLBACK = "An error occurred while generating the response. Please try again later.";

    private final CitationBuilder citationBuilder;

    public RagResponseService(CitationBuilder citationBuilder) {
        this.citationBuilder = citationBuilder;
    }

    /**
     * Assembles a RagResponse based on RagLlmResponse and RagContext.
     */
    public RagResponse assembleResponse(RagLlmResponse llmResponse, RagContext context) {
        if (context == null || context.isEmpty()) {
            return new RagResponse(EMPTY_CONTEXT_FALLBACK, Collections.emptyList(), true);
        }

        if (llmResponse == null || !llmResponse.isSuccess()) {
            return new RagResponse(ERROR_FALLBACK, Collections.emptyList(), true);
        }

        List<Citation> citations = citationBuilder.buildCitations(context.getChunksUsed());
        return new RagResponse(llmResponse.getAnswer(), citations, false);
    }
}
