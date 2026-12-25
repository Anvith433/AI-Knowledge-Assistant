package com.anvith.ai_knowledge_assistant.chat.service;

import com.anvith.ai_knowledge_assistant.ai.service.AIService;
import com.anvith.ai_knowledge_assistant.chat.dto.ChatRequest;
import com.anvith.ai_knowledge_assistant.chat.entity.ChatEntity;
import com.anvith.ai_knowledge_assistant.chat.repository.ChatRepository;
import com.anvith.ai_knowledge_assistant.document.entity.DocumentEntity;
import com.anvith.ai_knowledge_assistant.document.repository.DocumentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private AIService aiService;

    @Mock
    private ChatRepository chatRepository;

    @Mock
    private DocumentRepository documentRepository;

    @InjectMocks
    private ChatService chatService;

    @Test
    void savesTheDocumentNameWithTheChat() {
        when(aiService.ask("How many days?")).thenReturn("20 days");
        when(documentRepository.findAll()).thenReturn(
                List.of(DocumentEntity.builder().id(1L).fileName("leave.pdf").build()));

        chatService.chat(new ChatRequest("How many days?"), 42L);

        ChatEntity saved = savedChat();
        assertEquals("leave.pdf", saved.getDocumentName());
        assertEquals(42L, saved.getUserId());
    }

    @Test
    void savesTheChatWhenThereIsNoDocument() {
        when(aiService.ask("Hello")).thenReturn("I could not find this information.");
        when(documentRepository.findAll()).thenReturn(List.of());

        chatService.chat(new ChatRequest("Hello"), 42L);

        assertNull(savedChat().getDocumentName());
    }

    private ChatEntity savedChat() {
        ArgumentCaptor<ChatEntity> captor = ArgumentCaptor.forClass(ChatEntity.class);
        verify(chatRepository).save(captor.capture());
        return captor.getValue();
    }

}
