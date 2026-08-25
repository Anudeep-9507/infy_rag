package com.passportsahayak.rag.chat;

import com.passportsahayak.rag.prompt.RagPrompt;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(classes = com.passportsahayak.PassportsahayakAiApplication.class)
@EnabledIfSystemProperty(named = "azure.integration", matches = "true")
@TestPropertySource(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,org.springframework.ai.autoconfigure.vectorstore.mariadb.MariaDbVectorStoreAutoConfiguration"
})
public class AzureChatIntegrationTest {

    @Autowired
    private AzureChatService azureChatService;

    @Test
    public void testRealAzureCall() {
        // Arrange
        RagPrompt prompt = new RagPrompt(
                "You are PassportSahayak AI. Answer using only the provided context.",
                "Context: The standard passport fee is 1500 INR.\nQuestion: What is the fee?",
                false
        );

        // Act
        RagLlmResponse response = azureChatService.chat(prompt);

        // Assert
        assertTrue(response.isSuccess(), "Expected success response, but got error: " + response.getErrorMessage());
        assertNotNull(response.getAnswer());
        assertTrue(response.getAnswer().contains("1500"));
    }
}
