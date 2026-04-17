package io.acme.config.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Configuracion del agente (UN SOLO AGENTE por aplicacion).
 * Basado en el formato del archivo de tu jefe.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class AgentConfig {

    @JsonProperty("$schema")
    private String schema;

    @JsonProperty("version")
    private String version = "1.0";

    @JsonProperty("agent")
    private AgentDefinition agent;

    public AgentConfig() {
    }

    public AgentConfig(AgentDefinition agent) {
        this.agent = agent;
    }

    public String getSchema() {
        return schema;
    }

    public void setSchema(String schema) {
        this.schema = schema;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public AgentDefinition getAgent() {
        return agent;
    }

    public void setAgent(AgentDefinition agent) {
        this.agent = agent;
    }

    @Override
    public String toString() {
        return "AgentConfig{" +
                "schema='" + schema + '\'' +
                ", version='" + version + '\'' +
                ", agent=" + agent +
                '}';
    }
}
