package io.acme.config.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Definicion de un agente.
 * Contiene toda la informacion necesaria para configurar el agente:
 * - Identificacion (id, name)
 * - Configuracion de IA (model, temperature)
 * - Servidores MCP disponibles
 * - System prompt
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class AgentDefinition {

    @JsonProperty("id")
    private String id;

    @JsonProperty("name")
    private String name;

    @JsonProperty("description")
    private String description;

    @JsonProperty("mode")
    private String mode = "primary";

    @JsonProperty("model")
    private String model = "gemini-2.5-flash";

    @JsonProperty("temperature")
    private double temperature = 0.2;

    @JsonProperty("systemPrompt")
    private String systemPrompt;

    @JsonProperty("mcp")
    private McpConfig mcp;

    public AgentDefinition() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public double getTemperature() {
        return temperature;
    }

    public void setTemperature(double temperature) {
        this.temperature = temperature;
    }

    public String getSystemPrompt() {
        return systemPrompt;
    }

    public void setSystemPrompt(String systemPrompt) {
        this.systemPrompt = systemPrompt;
    }

    public McpConfig getMcp() {
        return mcp;
    }

    public void setMcp(McpConfig mcp) {
        this.mcp = mcp;
    }

    /**
     * Obtiene el system prompt, con un valor por defecto si no esta definido.
     */
    public String getEffectiveSystemPrompt() {
        if (systemPrompt != null && !systemPrompt.isEmpty()) {
            return systemPrompt;
        }
        return "Eres un asistente util que puede usar herramientas MCP cuando sea necesario para ayudar al usuario.";
    }

    /**
     * Verifica si el agente tiene servidores MCP configurados y habilitados.
     */
    public boolean hasMcpServers() {
        return mcp != null && mcp.isEnabled() &&
                mcp.getServers() != null && !mcp.getServers().isEmpty();
    }

    @Override
    public String toString() {
        return "AgentDefinition{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", description='" + description + '\'' +
                ", mode='" + mode + '\'' +
                ", model='" + model + '\'' +
                ", temperature=" + temperature +
                ", mcp=" + mcp +
                '}';
    }
}
