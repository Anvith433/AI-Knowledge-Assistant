package com.anvith.ai_knowledge_assistant.chat.dto;

import java.time.LocalDateTime;

public class ChatHistoryResponse {

    private Long id;
    private String question;
    private String answer;
    private LocalDateTime createdAt;
    private String documentName;

    public ChatHistoryResponse() {
    }

    public ChatHistoryResponse(Long id,
                               String question,
                               String answer,
                               LocalDateTime createdAt,
                               String documentName) 
    {
        this.id = id;
        this.question = question;
        this.answer = answer;
        this.createdAt = createdAt;
        this.documentName = documentName;
    }

    public Long getId() 
    {
        return id;
    }

    public void setId(Long id) 
    {
        this.id = id;
    }

    public String getQuestion() 
    {
        return question;
    }

    public void setQuestion(String question) 
    {
        this.question = question;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) 
    {
        this.answer = answer;
    }

    public LocalDateTime getCreatedAt() 
    {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) 
    {
        this.createdAt = createdAt;
    }

    public String getDocumentName() 
    {
        return documentName;
    }

    public void setDocumentName(String documentName) 
    {
        this.documentName = documentName;
    }
}