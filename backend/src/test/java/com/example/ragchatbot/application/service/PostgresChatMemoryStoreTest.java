package com.example.ragchatbot.application.service;

import com.example.ragchatbot.domain.entity.Conversation;
import com.example.ragchatbot.domain.entity.Message;
import com.example.ragchatbot.domain.entity.MessageRole;
import com.example.ragchatbot.domain.entity.User;
import com.example.ragchatbot.infrastructure.persistence.ConversationRepository;
import com.example.ragchatbot.infrastructure.persistence.MessageRepository;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PostgresChatMemoryStoreTest {

    @Mock
    private MessageRepository messageRepository;

    @Mock
    private ConversationRepository conversationRepository;

    private PostgresChatMemoryStore store;

    @BeforeEach
    void setUp() {
        store = new PostgresChatMemoryStore(messageRepository, conversationRepository);
    }

    // --- getMessages tests ---

    @Test
    void getMessages_withNoMessages_shouldReturnEmptyList() {
        UUID conversationId = UUID.randomUUID();
        when(messageRepository.findTop20ByConversationIdOrderByCreatedAtAsc(conversationId))
                .thenReturn(Collections.emptyList());

        List<ChatMessage> result = store.getMessages(conversationId);

        assertTrue(result.isEmpty());
    }

    @Test
    void getMessages_withUserMessage_shouldReturnUserMessage() {
        UUID conversationId = UUID.randomUUID();
        Conversation conversation = new Conversation();
        conversation.setId(conversationId);

        Message message = new Message(conversation, MessageRole.USER, "Hello");
        when(messageRepository.findTop20ByConversationIdOrderByCreatedAtAsc(conversationId))
                .thenReturn(List.of(message));

        List<ChatMessage> result = store.getMessages(conversationId);

        assertEquals(1, result.size());
        assertInstanceOf(UserMessage.class, result.get(0));
        assertEquals("Hello", ((UserMessage) result.get(0)).singleText());
    }

    @Test
    void getMessages_withAiMessage_shouldReturnAiMessage() {
        UUID conversationId = UUID.randomUUID();
        Conversation conversation = new Conversation();
        conversation.setId(conversationId);

        Message message = new Message(conversation, MessageRole.AI, "Hi there!");
        when(messageRepository.findTop20ByConversationIdOrderByCreatedAtAsc(conversationId))
                .thenReturn(List.of(message));

        List<ChatMessage> result = store.getMessages(conversationId);

        assertEquals(1, result.size());
        assertInstanceOf(AiMessage.class, result.get(0));
        assertEquals("Hi there!", ((AiMessage) result.get(0)).text());
    }

    @Test
    void getMessages_withMixedMessages_shouldReturnInOrder() {
        UUID conversationId = UUID.randomUUID();
        Conversation conversation = new Conversation();
        conversation.setId(conversationId);

        Message userMsg = new Message(conversation, MessageRole.USER, "Question?");
        Message aiMsg = new Message(conversation, MessageRole.AI, "Answer!");

        when(messageRepository.findTop20ByConversationIdOrderByCreatedAtAsc(conversationId))
                .thenReturn(List.of(userMsg, aiMsg));

        List<ChatMessage> result = store.getMessages(conversationId);

        assertEquals(2, result.size());
        assertInstanceOf(UserMessage.class, result.get(0));
        assertInstanceOf(AiMessage.class, result.get(1));
        assertEquals("Question?", ((UserMessage) result.get(0)).singleText());
        assertEquals("Answer!", ((AiMessage) result.get(1)).text());
    }

    @Test
    void getMessages_withStringMemoryId_shouldParseUUID() {
        UUID conversationId = UUID.randomUUID();
        when(messageRepository.findTop20ByConversationIdOrderByCreatedAtAsc(conversationId))
                .thenReturn(Collections.emptyList());

        List<ChatMessage> result = store.getMessages(conversationId.toString());

        assertTrue(result.isEmpty());
        verify(messageRepository).findTop20ByConversationIdOrderByCreatedAtAsc(conversationId);
    }

    // --- updateMessages tests ---

    @Test
    void updateMessages_withNewMessages_shouldPersistOnlyNew() {
        UUID conversationId = UUID.randomUUID();
        User user = new User("testuser", "hash");
        Conversation conversation = new Conversation(user);
        conversation.setId(conversationId);

        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(conversation));
        // Existing: 0 messages
        when(messageRepository.findTop20ByConversationIdOrderByCreatedAtAsc(conversationId))
                .thenReturn(Collections.emptyList());

        List<ChatMessage> messages = List.of(
                UserMessage.from("Hello"),
                AiMessage.from("Hi there!")
        );

        store.updateMessages(conversationId, messages);

        verify(messageRepository, times(2)).save(any(Message.class));
        verify(conversationRepository).save(conversation);
    }

    @Test
    void updateMessages_withExistingMessages_shouldPersistOnlyNewOnes() {
        UUID conversationId = UUID.randomUUID();
        User user = new User("testuser", "hash");
        Conversation conversation = new Conversation(user);
        conversation.setId(conversationId);

        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(conversation));

        // Existing: 2 messages already stored
        Message existingUser = new Message(conversation, MessageRole.USER, "Hello");
        Message existingAi = new Message(conversation, MessageRole.AI, "Hi there!");
        when(messageRepository.findTop20ByConversationIdOrderByCreatedAtAsc(conversationId))
                .thenReturn(List.of(existingUser, existingAi));

        // LangChain4j passes all messages (existing + new)
        List<ChatMessage> messages = List.of(
                UserMessage.from("Hello"),
                AiMessage.from("Hi there!"),
                UserMessage.from("New question"),
                AiMessage.from("New answer")
        );

        store.updateMessages(conversationId, messages);

        // Only 2 new messages should be saved
        verify(messageRepository, times(2)).save(any(Message.class));
        verify(conversationRepository).save(conversation);
    }

    @Test
    void updateMessages_withNoNewMessages_shouldNotPersist() {
        UUID conversationId = UUID.randomUUID();
        User user = new User("testuser", "hash");
        Conversation conversation = new Conversation(user);
        conversation.setId(conversationId);

        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(conversation));

        Message existing = new Message(conversation, MessageRole.USER, "Hello");
        when(messageRepository.findTop20ByConversationIdOrderByCreatedAtAsc(conversationId))
                .thenReturn(List.of(existing));

        // Same message count as existing
        List<ChatMessage> messages = List.of(UserMessage.from("Hello"));

        store.updateMessages(conversationId, messages);

        verify(messageRepository, never()).save(any(Message.class));
        verify(conversationRepository, never()).save(any(Conversation.class));
    }

    @Test
    void updateMessages_withNonExistentConversation_shouldDoNothing() {
        UUID conversationId = UUID.randomUUID();
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.empty());

        List<ChatMessage> messages = List.of(UserMessage.from("Hello"));

        store.updateMessages(conversationId, messages);

        verify(messageRepository, never()).save(any(Message.class));
    }

    @Test
    void updateMessages_shouldSetCorrectRolesOnSave() {
        UUID conversationId = UUID.randomUUID();
        User user = new User("testuser", "hash");
        Conversation conversation = new Conversation(user);
        conversation.setId(conversationId);

        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(conversation));
        when(messageRepository.findTop20ByConversationIdOrderByCreatedAtAsc(conversationId))
                .thenReturn(Collections.emptyList());

        List<ChatMessage> messages = List.of(
                UserMessage.from("question"),
                AiMessage.from("answer")
        );

        ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);

        store.updateMessages(conversationId, messages);

        verify(messageRepository, times(2)).save(captor.capture());
        List<Message> saved = captor.getAllValues();

        assertEquals(MessageRole.USER, saved.get(0).getRole());
        assertEquals("question", saved.get(0).getContent());
        assertEquals(MessageRole.AI, saved.get(1).getRole());
        assertEquals("answer", saved.get(1).getContent());
    }

    // --- deleteMessages tests ---

    @Test
    void deleteMessages_withExistingMessages_shouldDeleteAll() {
        UUID conversationId = UUID.randomUUID();
        Conversation conversation = new Conversation();
        conversation.setId(conversationId);

        Message msg1 = new Message(conversation, MessageRole.USER, "Hello");
        Message msg2 = new Message(conversation, MessageRole.AI, "Hi");
        List<Message> messages = List.of(msg1, msg2);

        when(messageRepository.findTop20ByConversationIdOrderByCreatedAtAsc(conversationId))
                .thenReturn(messages);

        store.deleteMessages(conversationId);

        verify(messageRepository).deleteAll(messages);
    }

    @Test
    void deleteMessages_withNoMessages_shouldNotCallDelete() {
        UUID conversationId = UUID.randomUUID();
        when(messageRepository.findTop20ByConversationIdOrderByCreatedAtAsc(conversationId))
                .thenReturn(Collections.emptyList());

        store.deleteMessages(conversationId);

        verify(messageRepository, never()).deleteAll(any());
    }

    @Test
    void deleteMessages_withStringMemoryId_shouldWorkCorrectly() {
        UUID conversationId = UUID.randomUUID();
        when(messageRepository.findTop20ByConversationIdOrderByCreatedAtAsc(conversationId))
                .thenReturn(Collections.emptyList());

        store.deleteMessages(conversationId.toString());

        verify(messageRepository).findTop20ByConversationIdOrderByCreatedAtAsc(conversationId);
    }
}
