package io.acme.app.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

/**
 * Servicio de chat que interactua con el agente AI.
 *
 * Este servicio:
 * - Obtiene el agente de DynamicAgentFactory (creado en runtime con API key del usuario)
 * - Pasa los mensajes del usuario al agente
 * - Maneja errores de manera amigable
 *
 * La magia de MCP (descubrimiento de herramientas, ejecucion, etc.)
 * esta completamente delegada a quarkus-langchain4j-mcp.
 */
@ApplicationScoped
public class ChatService {

    private static final Logger LOG = Logger.getLogger(ChatService.class);

    @Inject
    DynamicAgentFactory agentFactory;

    @Inject
    DynamicConfigService configService;

    @Inject
    ConfigReloadService reloadService;

    /**
     * Envia un mensaje al agente y obtiene la respuesta.
     *
     * @param conversationId ID de conversacion
     * @param message Mensaje del usuario
     * @return Respuesta del agente
     */
    public String chat(String conversationId, String message) {
        LOG.infof("Chat request: conversationId=%s, messageLength=%d",
                conversationId, message != null ? message.length() : 0);

        // Verificar si hay API key configurada
        if (!configService.hasApiKey()) {
            LOG.warn("No hay API key configurada");
            return "Error: No hay API key configurada. Por favor, configura tu API key de Gemini.";
        }

        // Verificar si se necesita recarga de configuracion MCP
        if (reloadService.needsReload()) {
            LOG.info("Ejecutando recarga de configuracion MCP antes del chat");
            reloadService.executeReload();
            // Invalidar el agente cacheado para que se recree con la nueva config
            agentFactory.invalidateAgent();
        }

        try {
            // Obtener el agente del factory (lo crea si es necesario)
            AgentAssistant agent = agentFactory.getAgent();

            // Llamar al agente
            String response = agent.chat(conversationId, message);

            LOG.infof("Chat response: length=%d", response != null ? response.length() : 0);
            return response;

        } catch (IllegalStateException e) {
            // Error de inicializacion del agente
            LOG.error("Error de inicializacion del agente", e);
            return "Error: " + e.getMessage();

        } catch (Exception e) {
            LOG.error("Error durante el chat", e);
            return "Error al procesar tu mensaje: " + e.getMessage();
        }
    }

    /**
     * Verifica si el agente esta listo para chatear.
     */
    public boolean isReady() {
        return configService.hasApiKey();
    }

    /**
     * Obtiene informacion del agente actual.
     */
    public AgentInfo getAgentInfo() {
        DynamicAgentFactory.AgentInfo factoryInfo = agentFactory.getAgentInfo();
        return new AgentInfo(
                configService.getCurrentConfig() != null ?
                        configService.getCurrentConfig().getAgent().getName() : "Unknown",
                configService.hasMcpServers(),
                configService.getMcpServerCount(),
                factoryInfo.isInitialized()
        );
    }

    /**
     * Record de informacion del agente.
     */
    public record AgentInfo(
            String name,
            boolean hasMcpServers,
            int mcpServerCount,
            boolean isInitialized
    ) {}
}
