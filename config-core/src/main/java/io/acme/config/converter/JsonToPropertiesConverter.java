package io.acme.config.converter;

import io.acme.config.model.AgentConfig;
import io.acme.config.model.AgentDefinition;
import io.acme.config.model.McpConfig;
import io.acme.config.model.McpServerConfig;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

import java.util.*;

/**
 * Convierte AgentConfig a propiedades Quarkus.
 *
 * Genera las propiedades quarkus.langchain4j.mcp.* necesarias
 * para que @McpToolBox de quarkus-langchain4j-mcp descubra
 * y registre automaticamente los servidores MCP.
 *
 * IMPORTANTE: NO simula nada. Solo convierte JSON a propiedades
 * en el formato que quarkus-langchain4j-mcp espera.
 */
@ApplicationScoped
public class JsonToPropertiesConverter {

    private static final Logger LOG = Logger.getLogger(JsonToPropertiesConverter.class);

    // Prefijo para propiedades MCP de Quarkus
    private static final String MCP_PREFIX = "quarkus.langchain4j.mcp.";

    // Propiedades globales de MCP
    private static final String MCP_ENABLED = MCP_PREFIX + "enabled";

    public JsonToPropertiesConverter() {
    }

    /**
     * Convierte un AgentConfig a un mapa de propiedades Quarkus.
     *
     * El mapa contiene propiedades en el formato:
     * - quarkus.langchain4j.mcp.{client-name}.transport-type=streamable-http
     * - quarkus.langchain4j.mcp.{client-name}.url={url}
     * - quarkus.langchain4j.mcp.{client-name}.log-requests=true
     * - quarkus.langchain4j.mcp.{client-name}.log-responses=true
     *
     * @param config Configuracion del agente
     * @return Mapa de propiedades (nombre -> valor)
     */
    public Map<String, String> convert(AgentConfig config) {
        LOG.info("Convirtiendo configuracion JSON a propiedades Quarkus...");

        Map<String, String> properties = new LinkedHashMap<>();

        if (config == null || config.getAgent() == null) {
            LOG.warn("Configuracion nula o sin agente, retornando mapa vacio");
            return properties;
        }

        AgentDefinition agent = config.getAgent();

        // Configurar si MCP esta habilitado
        properties.put(MCP_ENABLED, String.valueOf(agent.hasMcpServers()));

        // Convertir servidores MCP
        if (agent.hasMcpServers()) {
            Set<String> usedNames = new HashSet<>();
            List<McpServerConfig> servers = agent.getMcp().getServers();

            for (McpServerConfig server : servers) {
                String clientName = generateUniqueClientName(server, usedNames);
                usedNames.add(clientName);

                // Propiedades estandar de quarkus-langchain4j-mcp
                properties.put(MCP_PREFIX + clientName + ".transport-type", server.getTransportType());
                properties.put(MCP_PREFIX + clientName + ".url", server.getUrl());
                properties.put(MCP_PREFIX + clientName + ".log-requests", "true");
                properties.put(MCP_PREFIX + clientName + ".log-responses", "true");

                LOG.infof("  - Servidor MCP: %s -> %s (url=%s)",
                        server.getName(), clientName, server.getUrl());
            }
        }

        LOG.infof("Conversion completa: %d propiedades generadas", properties.size());
        return properties;
    }

    /**
     * Genera un nombre de cliente unico para evitar colisiones.
     */
    private String generateUniqueClientName(McpServerConfig server, Set<String> usedNames) {
        String baseName = server.toClientName();

        if (!usedNames.contains(baseName)) {
            return baseName;
        }

        // Agregar sufijo numerico si hay colision
        int counter = 1;
        String newName;
        do {
            newName = baseName + "_" + counter;
            counter++;
        } while (usedNames.contains(newName));

        return newName;
    }

    /**
     * Convierte el mapa de propiedades a una cadena de texto
     * en formato properties (nombre=valor, una por linea).
     *
     * @param properties Mapa de propiedades
     * @return Cadena en formato properties
     */
    public String toPropertiesString(Map<String, String> properties) {
        StringBuilder sb = new StringBuilder();

        sb.append("# Propiedades MCP generadas por JsonToPropertiesConverter\n");
        sb.append("# NO EDITAR MANUALMENTE - Se generan automaticamente\n\n");

        properties.forEach((key, value) -> {
            sb.append(key).append("=").append(value).append("\n");
        });

        return sb.toString();
    }

    /**
     * Convierte las propiedades a una lista de strings para debug.
     */
    public List<String> toPropertyList(Map<String, String> properties) {
        return properties.entrySet().stream()
                .map(e -> e.getKey() + "=" + e.getValue())
                .toList();
    }
}
