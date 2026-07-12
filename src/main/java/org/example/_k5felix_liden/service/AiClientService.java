package org.example._k5felix_liden.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.validation.Validator;
import org.example._k5felix_liden.dto.AiResponseDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

@Service
public class AiClientService {

    private static final Logger log = LoggerFactory.getLogger(AiClientService.class);
    private static final int MAX_RETRY_ATTEMPTS = 3;
    private static final long INITIAL_RETRY_DELAY_MILLIS = 1000;
    private static final AiResponseDto FALLBACK_RESPONSE = new AiResponseDto(
            "AI service is temporarily unavailable.",
            "OTHER",
            "NEUTRAL",
            0.0,
            0,
            false
    );
    private static final double TEMPERATURE = 0.1;
    private static final String SYSTEM_PROMPT = """
            You are a strict JSON API.
            Return only valid JSON. Do not return markdown, code fences, ```json, comments, or conversational text.
            The response must match this exact schema:
            {
              "summary": "string, max 280 characters",
              "category": "GENERAL | TECHNICAL | SECURITY | BUSINESS | OTHER",
              "sentiment": "POSITIVE | NEUTRAL | NEGATIVE",
              "confidence": 0.0,
              "riskScore": 0,
              "actionRequired": true
            }
            Use confidence as a number from 0.0 to 1.0.
            Use riskScore as an integer from 0 to 100.
            If the input is unclear, use category OTHER, sentiment NEUTRAL, low confidence, and a short factual summary.
            """;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final Validator validator;
    private final String apiUrl;
    private final String apiKey;
    private final String model;
    private final int connectTimeoutMs;
    private final int readTimeoutMs;

    public AiClientService(
            Validator validator,
            @Value("${openai.api.url}") String apiUrl,
            @Value("${openai.api.key}") String apiKey,
            @Value("${openai.model}") String model,
            @Value("${openai.connect-timeout-ms:2000}") int connectTimeoutMs,
            @Value("${openai.read-timeout-ms:8000}") int readTimeoutMs
    ) {
        this.objectMapper = new ObjectMapper();
        this.validator = validator;
        this.apiUrl = apiUrl;
        this.apiKey = apiKey;
        this.model = model;
        this.connectTimeoutMs = connectTimeoutMs;
        this.readTimeoutMs = readTimeoutMs;
        this.restClient = createRestClient();
    }

    @PostConstruct
    void validateApiKey() {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("CRITICAL: API key is missing.");
        }
    }

    public AiResponseDto sendUserPrompt(String userInput) {
        ChatCompletionRequest request = new ChatCompletionRequest(
                model,
                TEMPERATURE,
                List.of(
                        new ChatMessage("system", SYSTEM_PROMPT),
                        new ChatMessage("user", userInput)
                )
        );

        String responseBody = sendWithRetry(request);
        return parseAndValidate(responseBody);
    }

    private String sendWithRetry(ChatCompletionRequest request) {
        long delay = INITIAL_RETRY_DELAY_MILLIS;

        for (int attempt = 1; attempt <= MAX_RETRY_ATTEMPTS; attempt++) {
            try {
                AiHttpResponse response = executeRequest(request);

                if (response.isSuccessful()) {
                    return response.body();
                }

                if (response.statusCode() == HttpStatus.TOO_MANY_REQUESTS.value()) {
                    log.warn("AI service returned HTTP 429. Retry attempt {}/{}.", attempt, MAX_RETRY_ATTEMPTS);
                    delay = sleepBeforeRetry(attempt, delay);
                    continue;
                }

                log.warn("AI service returned HTTP {}. Returning fallback response.", response.statusCode());
                return fallbackJson();
            } catch (RestClientException exception) {
                log.warn("AI service request failed on attempt {}/{}.", attempt, MAX_RETRY_ATTEMPTS, exception);
                delay = sleepBeforeRetry(attempt, delay);
            }
        }

        return fallbackJson();
    }

    private RestClient createRestClient() {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(connectTimeoutMs));
        requestFactory.setReadTimeout(Duration.ofMillis(readTimeoutMs));

        return RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }

    private AiHttpResponse executeRequest(ChatCompletionRequest request) {
        return restClient.post()
                .uri(apiUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .headers(headers -> headers.setBearerAuth(apiKey))
                .body(request)
                .exchange((httpRequest, httpResponse) -> new AiHttpResponse(
                        httpResponse.getStatusCode().value(),
                        new String(httpResponse.getBody().readAllBytes(), StandardCharsets.UTF_8)
                ));
    }

    private long sleepBeforeRetry(int attempt, long delay) {
        if (attempt >= MAX_RETRY_ATTEMPTS) {
            return delay;
        }

        try {
            Thread.sleep(delay);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return delay;
        }

        return delay * 2;
    }

    private AiResponseDto parseAndValidate(String responseBody) {
        try {
            String jsonPayload = extractJsonPayload(responseBody);
            AiResponseDto dto = objectMapper.readValue(jsonPayload, AiResponseDto.class);

            if (!validator.validate(dto).isEmpty()) {
                log.warn("AI response failed DTO validation. Returning fallback response.");
                return FALLBACK_RESPONSE;
            }

            return dto;
        } catch (JsonProcessingException exception) {
            log.warn("AI response could not be parsed as valid JSON. Returning fallback response.", exception);
            return FALLBACK_RESPONSE;
        }
    }

    private String extractJsonPayload(String responseBody) throws JsonProcessingException {
        JsonNode root = objectMapper.readTree(responseBody);
        JsonNode choices = root.path("choices");

        if (choices.isArray() && !choices.isEmpty()) {
            JsonNode content = choices.get(0).path("message").path("content");
            if (content.isTextual()) {
                return content.asText();
            }
        }

        return responseBody;
    }

    private String fallbackJson() {
        try {
            return objectMapper.writeValueAsString(FALLBACK_RESPONSE);
        } catch (JsonProcessingException exception) {
            log.warn("Fallback response serialization failed.", exception);
            return "{\"summary\":\"AI service is temporarily unavailable.\",\"category\":\"OTHER\",\"sentiment\":\"NEUTRAL\",\"confidence\":0.0,\"riskScore\":0,\"actionRequired\":false}";
        }
    }

    private record ChatCompletionRequest(String model, double temperature, List<ChatMessage> messages) {
    }

    private record ChatMessage(String role, String content) {
    }

    private record AiHttpResponse(int statusCode, String body) {

        private boolean isSuccessful() {
            return statusCode >= 200 && statusCode < 300;
        }
    }
}
