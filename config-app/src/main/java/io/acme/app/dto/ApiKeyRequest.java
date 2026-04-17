package io.acme.app.dto;

/**
 * DTO para requests de API key.
 */
public class ApiKeyRequest {

    private String apiKey;

    public ApiKeyRequest() {
    }

    public ApiKeyRequest(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }
}
