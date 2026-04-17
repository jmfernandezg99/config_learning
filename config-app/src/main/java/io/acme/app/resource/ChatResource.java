package io.acme.app.resource;

import io.acme.app.dto.ChatRequest;
import io.acme.app.dto.ChatResponse;
import io.acme.app.service.ChatService;
import io.acme.app.service.DynamicConfigService;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;

import java.util.Map;
import java.util.UUID;

/**
 * Endpoint REST para chat con el agente.
 */
@Path("/api/chat")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ChatResource {

    private static final Logger LOG = Logger.getLogger(ChatResource.class);

    @Inject
    ChatService chatService;

    @Inject
    DynamicConfigService configService;

    /**
     * Chat con el agente especificado.
     *
     * @param agentName Nombre del agente con el que chatear
     * @param request Mensaje del usuario
     * @return Respuesta del agente
     */
    @POST
    @Path("/{agentName}")
    public Response chat(@PathParam("agentName") String agentName, ChatRequest request) {
        LOG.infof("POST /api/chat/{%s}", agentName);

        if (request == null || request.getMessage() == null || request.getMessage().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(ChatResponse.error("Mensaje no puede estar vacio"))
                    .build();
        }

        // Generar conversationId si no se proporciona
        String conversationId = request.getConversationId();
        if (conversationId == null || conversationId.isBlank()) {
            conversationId = UUID.randomUUID().toString();
        }

        // Verificar que el agente existe
        var currentAgent = configService.getCurrentConfig();
        if (currentAgent == null || currentAgent.getAgent() == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(ChatResponse.error("Configuracion no cargada"))
                    .build();
        }

        // Verificar que el nombre del agente coincida
        if (!currentAgent.getAgent().getName().equals(agentName)) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(ChatResponse.error("Agente no encontrado: " + agentName))
                    .build();
        }

        // Verificar API key
        if (!configService.hasApiKey()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(ChatResponse.error("API key no configurada. Usa POST /api/config/apikey"))
                    .build();
        }

        try {
            String reply = chatService.chat(conversationId, request.getMessage());
            return Response.ok(ChatResponse.success(conversationId, reply)).build();

        } catch (Exception e) {
            LOG.error("Error durante el chat", e);
            return Response.serverError()
                    .entity(ChatResponse.error("Error interno: " + e.getMessage()))
                    .build();
        }
    }

    /**
     * Obtiene informacion del agente.
     */
    @GET
    @Path("/info")
    public Response getAgentInfo() {
        LOG.debug("GET /api/chat/info");

        var info = chatService.getAgentInfo();

        return Response.ok(Map.of(
                "agentName", info.name(),
                "hasMcpServers", info.hasMcpServers(),
                "mcpServerCount", info.mcpServerCount(),
                "isReady", chatService.isReady()
        )).build();
    }

    /**
     * Verifica si el agente esta listo.
     */
    @GET
    @Path("/ready")
    public Response isReady() {
        LOG.debug("GET /api/chat/ready");

        return Response.ok(Map.of(
                "ready", chatService.isReady(),
                "hasApiKey", configService.hasApiKey()
        )).build();
    }
}
