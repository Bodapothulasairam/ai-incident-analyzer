package com.incidentanalyzer.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class OpenAIService {
    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String baseUrl;
    private final String model;
    private final String embeddingModel;
    private final int maxTokens;
    private final double temperature;

    public OpenAIService(
            @Value("${openai.api-key}") String apiKey,
            @Value("${openai.base-url}") String baseUrl,
            @Value("${openai.model}") String model,
            @Value("${openai.embedding-model}") String embeddingModel,
            @Value("${openai.max-tokens:4000}") int maxTokens,
            @Value("${openai.temperature:0.3}") double temperature) {
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
        this.model = model;
        this.embeddingModel = embeddingModel;
        this.maxTokens = maxTokens;
        this.temperature = temperature;
        this.objectMapper = new ObjectMapper();
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .build();
    }

    public List<Double> generateEmbedding(String text) throws IOException {
        String url = baseUrl + "/embeddings";
        
        String requestBody = objectMapper.writeValueAsString(
            new EmbeddingRequest(embeddingModel, text)
        );

        Request request = new Request.Builder()
                .url(url)
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .post(RequestBody.create(requestBody, MediaType.get("application/json")))
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("Unexpected code: " + response);
            }

            JsonNode jsonResponse = objectMapper.readTree(response.body().string());
            JsonNode embedding = jsonResponse.get("data").get(0).get("embedding");
            
            return objectMapper.convertValue(embedding, 
                objectMapper.getTypeFactory().constructCollectionType(List.class, Double.class));
        }
    }

    public String generateAnalysis(String systemPrompt, String userPrompt) throws IOException {
        String url = baseUrl + "/chat/completions";
        
        String requestBody = objectMapper.writeValueAsString(
            new ChatRequest(model, systemPrompt, userPrompt, maxTokens, temperature)
        );

        Request request = new Request.Builder()
                .url(url)
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .post(RequestBody.create(requestBody, MediaType.get("application/json")))
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String errorBody = response.body() != null ? response.body().string() : "No error body";
                log.error("OpenAI API error: {} - {}", response.code(), errorBody);
                throw new IOException("OpenAI API error: " + response.code());
            }

            JsonNode jsonResponse = objectMapper.readTree(response.body().string());
            return jsonResponse.get("choices").get(0).get("message").get("content").asText();
        }
    }

    // Request/Response DTOs
    private static class EmbeddingRequest {
        public String model;
        public String input;

        public EmbeddingRequest(String model, String input) {
            this.model = model;
            this.input = input;
        }
    }

    private static class ChatRequest {
        public String model;
        public List<Message> messages;
        public int max_tokens;
        public double temperature;

        public ChatRequest(String model, String systemPrompt, String userPrompt, 
                         int maxTokens, double temperature) {
            this.model = model;
            this.messages = List.of(
                new Message("system", systemPrompt),
                new Message("user", userPrompt)
            );
            this.max_tokens = maxTokens;
            this.temperature = temperature;
        }
    }

    private static class Message {
        public String role;
        public String content;

        public Message(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }
}
