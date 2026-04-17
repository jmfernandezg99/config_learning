package io.acme.app.service;

/**
 * Interface del agente AI.
 *
 * Este agente:
 * - Se instancia DINAMICAMENTE en runtime por DynamicAgentFactory
 * - Usa un ChatModel con la API key configurada por el usuario
 * - Delega el descubrimiento de herramientas MCP a quarkus-langchain4j-mcp
 *
 * La magia de MCP (descubrimiento de herramientas, ejecucion, etc.)
 * esta completamente delegada a quarkus-langchain4j-mcp.
 */
public interface AgentAssistant {

    /**
     * Chat con el agente.
     *
     * @param conversationId ID de conversacion (para memoria/contexto)
     * @param message Mensaje del usuario
     * @return Respuesta del agente
     */
    String chat(String conversationId, String message);

    /**
     * Obtiene el numero de herramientas MCP disponibles.
     */
    int getToolCount();
}
