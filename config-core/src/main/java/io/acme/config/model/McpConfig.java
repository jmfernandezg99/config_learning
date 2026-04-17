package io.acme.config.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Configuracion de la seccion MCP dentro de un agente.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class McpConfig {

    @JsonProperty("enabled")
    private boolean enabled = true;

    @JsonProperty("servers")
    private List<McpServerConfig> servers;

    public McpConfig() {
    }

    public McpConfig(boolean enabled, List<McpServerConfig> servers) {
        this.enabled = enabled;
        this.servers = servers;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public List<McpServerConfig> getServers() {
        return servers;
    }

    public void setServers(List<McpServerConfig> servers) {
        this.servers = servers;
    }

    @Override
    public String toString() {
        return "McpConfig{" +
                "enabled=" + enabled +
                ", servers=" + servers +
                '}';
    }
}
