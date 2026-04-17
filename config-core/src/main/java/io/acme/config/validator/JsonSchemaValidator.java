package io.acme.config.validator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

/**
 * Validador de configuracion JSON.
 *
 * Realiza validacion basica de estructura del JSON de configuracion.
 * Para validacion avanzada contra JSON Schema, se puede agregar
 * json-schema-validator como dependencia.
 */
@ApplicationScoped
public class JsonSchemaValidator {

    private static final Logger LOG = Logger.getLogger(JsonSchemaValidator.class);

    private final ObjectMapper objectMapper;

    public JsonSchemaValidator() {
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Valida un JSON string.
     *
     * @param jsonString Cadena JSON a validar
     * @return Resultado de validacion
     */
    public ValidationResult validate(String jsonString) {
        LOG.debug("Validando configuracion JSON...");

        if (jsonString == null || jsonString.isBlank()) {
            return ValidationResult.failure("JSON no puede estar vacio");
        }

        try {
            JsonNode json = objectMapper.readTree(jsonString);
            return basicValidation(json);

        } catch (Exception e) {
            return ValidationResult.failure("JSON invalido: " + e.getMessage());
        }
    }

    /**
     * Validacion basica de estructura.
     */
    private ValidationResult basicValidation(JsonNode json) {
        // Verificar estructura minima: debe tener "agent"
        if (!json.has("agent")) {
            return ValidationResult.failure("JSON debe contener campo 'agent'");
        }

        JsonNode agent = json.get("agent");
        if (!agent.isObject()) {
            return ValidationResult.failure("Campo 'agent' debe ser un objeto");
        }

        // Verificar campos requeridos del agente
        if (!agent.has("name")) {
            return ValidationResult.failure("Agente debe tener campo 'name'");
        }

        String name = agent.get("name").asText();
        if (name == null || name.isBlank()) {
            return ValidationResult.failure("Agente debe tener campo 'name' no vacio");
        }

        if (!agent.has("description")) {
            return ValidationResult.failure("Agente debe tener campo 'description'");
        }

        // Validar estructura MCP si esta presente
        if (agent.has("mcp")) {
            JsonNode mcp = agent.get("mcp");
            if (!mcp.isObject()) {
                return ValidationResult.failure("Campo 'mcp' debe ser un objeto");
            }

            if (mcp.has("servers")) {
                JsonNode servers = mcp.get("servers");
                if (!servers.isArray()) {
                    return ValidationResult.failure("Campo 'mcp.servers' debe ser un array");
                }

                for (int i = 0; i < servers.size(); i++) {
                    JsonNode server = servers.get(i);
                    if (!server.has("name")) {
                        return ValidationResult.failure("Servidor MCP en posicion " + i + " debe tener campo 'name'");
                    }
                    if (!server.has("url")) {
                        return ValidationResult.failure("Servidor MCP '" + server.get("name") + "' debe tener campo 'url'");
                    }
                }
            }
        }

        LOG.debug("Validacion exitosa");
        return ValidationResult.success();
    }

    /**
     * Resultado de validacion.
     */
    public static class ValidationResult {
        private final boolean valid;
        private final String error;

        private ValidationResult(boolean valid, String error) {
            this.valid = valid;
            this.error = error;
        }

        public static ValidationResult success() {
            return new ValidationResult(true, null);
        }

        public static ValidationResult failure(String error) {
            return new ValidationResult(false, error);
        }

        public boolean isValid() {
            return valid;
        }

        public String getError() {
            return error;
        }
    }

    /**
     * Excepcion para errores de validacion.
     */
    public static class SchemaValidationException extends Exception {
        public SchemaValidationException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
