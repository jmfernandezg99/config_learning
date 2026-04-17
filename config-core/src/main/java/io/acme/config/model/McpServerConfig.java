package io.acme.config.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Representa la configuracion de un servidor MCP.
 * Cada servidor MCP se convertira en propiedades Quarkus:
 * quarkus.langchain4j.mcp.{name}.transport-type=streamable-http
 * quarkus.langchain4j.mcp.{name}.url={url}
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class McpServerConfig {

    private String id;
    private String name;

    @JsonProperty("url")
    private String url;

    @JsonProperty("type")
    private String transportType = "streamable-http";

    public McpServerConfig() {
    }

    public McpServerConfig(String id, String name, String url, String transportType) {
        this.id = id;
        this.name = name;
        this.url = url;
        this.transportType = transportType;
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

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getTransportType() {
        return transportType;
    }

    public void setTransportType(String transportType) {
        this.transportType = transportType;
    }

    /**
     * Genera el nombre de cliente unico para las propiedades Quarkus.
     * Reemplaza espacios y caracteres especiales con guiones bajos.
     */
    public String toClientName() {
        if (name == null || name.isEmpty()) {
            return "mcp_server";
        }
        return name.toLowerCase()
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
    }

    @Override
    public String toString() {
        return "McpServerConfig{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", url='" + url + '\'' +
                ", transportType='" + transportType + '\'' +
                '}';
    }
}
