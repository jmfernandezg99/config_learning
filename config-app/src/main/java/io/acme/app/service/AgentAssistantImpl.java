package io.acme.app.service;

import dev.langchain4j.model.chat.ChatModel;
import org.jboss.logging.Logger;

/**
 * Implementacion del agente AI.
 *
 * Este agente:
 * - Se instancia DINAMICAMENTE en runtime por DynamicAgentFactory
 * - Usa un ChatModel con la API key configurada por el usuario
 * - Delega el descubrimiento de herramientas MCP a quarkus-langchain4j-mcp
 *
 * La magia de MCP (descubrimiento de herramientas, ejecucion, etc.)
 * esta completamente delegada a quarkus-langchain4j-mcp.
 */
public class AgentAssistantImpl implements AgentAssistant {

    private static final Logger LOG = Logger.getLogger(AgentAssistantImpl.class);

    private final ChatModel chatModel;
    private final String systemPrompt;
    private final int toolCount;

    /**
     * Constructor privado - solo DynamicAgentFactory puede crear instancias.
     *
     * @param chatModel Modelo de chat con API key configurada
     * @param systemPrompt System prompt para el agente
     * @param toolCount Numero de herramientas MCP disponibles
     */
    AgentAssistantImpl(ChatModel chatModel, String systemPrompt, int toolCount) {
        this.chatModel = chatModel;
        this.systemPrompt = systemPrompt;
        this.toolCount = toolCount;

        LOG.infof("AgentAssistantImpl creado con %d herramientas MCP", toolCount);
    }

    /**
     * Chat con el agente.
     *
     * @param conversationId ID de conversacion (para memoria/contexto)
     * @param message Mensaje del usuario
     * @return Respuesta del agente
     */
    @Override
    public String chat(String conversationId, String message) {
        LOG.debugf("AgentAssistantImpl.chat() - conversationId=%s, messageLength=%d",
                conversationId, message != null ? message.length() : 0);

        try {
            // Construir el mensaje con el system prompt y el mensaje del usuario
            String fullMessage = systemPrompt + "\n\nUser: " + message;

            // Hacer la llamada al modelo
            String response = chatModel.chat(fullMessage);

            LOG.debugf("AgentAssistantImpl.chat() - responseLength=%d",
                    response != null ? response.length() : 0);

            return response;

        } catch (Exception e) {
            LOG.error("Error en AgentAssistantImpl.chat()", e);
            throw new RuntimeException("Error al procesar mensaje: " + e.getMessage(), e);
        }
    }

    /**
     * Obtiene el numero de herramientas MCP disponibles.
     */
    @Override
    public int getToolCount() {
        return toolCount;
    }
}
