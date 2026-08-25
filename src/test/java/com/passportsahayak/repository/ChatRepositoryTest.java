package com.passportsahayak.repository;

import com.passportsahayak.entity.ChatMessage;
import com.passportsahayak.entity.ChatMessageRole;
import com.passportsahayak.entity.ChatSession;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Disabled("No embedded database available in pom.xml to run DataJpaTest")
public class ChatRepositoryTest {

    @Autowired
    private ChatSessionRepository chatSessionRepository;

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    @Test
    public void testSaveChatSessionAndMessages() {
        UUID userId = UUID.randomUUID();
        
        ChatSession session = new ChatSession();
        session.setUserId(userId);
        session.setStatus("ACTIVE");

        ChatMessage message1 = new ChatMessage();
        message1.setRole(ChatMessageRole.USER);
        message1.setContent("How to apply for a passport?");
        session.addMessage(message1);

        ChatMessage message2 = new ChatMessage();
        message2.setRole(ChatMessageRole.ASSISTANT);
        message2.setContent("You can apply online...");
        session.addMessage(message2);

        ChatSession savedSession = chatSessionRepository.saveAndFlush(session);
        
        assertThat(savedSession.getId()).isNotNull();
        assertThat(savedSession.getStartedAt()).isNotNull();
        assertThat(savedSession.getMessages()).hasSize(2);

        List<ChatMessage> messages = chatMessageRepository.findBySessionIdOrderByTimestampAsc(savedSession.getId());
        assertThat(messages).hasSize(2);
        assertThat(messages.get(0).getRole()).isEqualTo(ChatMessageRole.USER);
        assertThat(messages.get(1).getRole()).isEqualTo(ChatMessageRole.ASSISTANT);
    }
    
    @Test
    public void testMessageCascadingAndOrphanRemoval() {
        ChatSession session = new ChatSession();
        
        ChatMessage message1 = new ChatMessage();
        message1.setRole(ChatMessageRole.USER);
        message1.setContent("Message 1");
        session.addMessage(message1);
        
        ChatSession savedSession = chatSessionRepository.saveAndFlush(session);
        assertThat(chatMessageRepository.count()).isEqualTo(1);
        
        // Remove message
        savedSession.removeMessage(savedSession.getMessages().get(0));
        chatSessionRepository.saveAndFlush(savedSession);
        
        assertThat(chatMessageRepository.count()).isEqualTo(0);
    }
}
