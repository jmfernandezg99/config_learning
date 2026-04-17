package io.acme.app.dto;

/**
 * DTO para respuestas de configuracion.
 */
public class ConfigResponse {

    private boolean success;
    private String message;
    private String configJson;
    private int mcpServerCount;

    public ConfigResponse() {
    }

    public static ConfigResponse success(String message, String configJson, int mcpServerCount) {
        ConfigResponse response = new ConfigResponse();
        response.setSuccess(true);
        response.setMessage(message);
        response.setConfigJson(configJson);
        response.setMcpServerCount(mcpServerCount);
        return response;
    }

    public static ConfigResponse error(String message) {
        ConfigResponse response = new ConfigResponse();
        response.setSuccess(false);
        response.setMessage(message);
        return response;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getConfigJson() {
        return configJson;
    }

    public void setConfigJson(String configJson) {
        this.configJson = configJson;
    }

    public int getMcpServerCount() {
        return mcpServerCount;
    }

    public void setMcpServerCount(int mcpServerCount) {
        this.mcpServerCount = mcpServerCount;
    }
}
