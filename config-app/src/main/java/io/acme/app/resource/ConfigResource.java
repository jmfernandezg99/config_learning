package io.acme.app.resource;

import io.acme.app.dto.ApiKeyRequest;
import io.acme.app.dto.ConfigResponse;
import io.acme.app.dto.ReloadRequest;
import io.acme.app.service.ConfigReloadService;
import io.acme.app.service.DynamicConfigService;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;

import java.util.List;
import java.util.Map;

/**
 * Endpoint REST para gestionar la configuracion del agente.
 */
@Path("/api/config")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ConfigResource {

    private static final Logger LOG = Logger.getLogger(ConfigResource.class);

    @Inject
    DynamicConfigService configService;

    @Inject
    ConfigReloadService reloadService;

    /**
     * Obtiene el estado actual del sistema.
     */
    @GET
    @Path("/status")
    public Response getStatus() {
        LOG.debug("GET /api/config/status");

        var agent = configService.getCurrentConfig();
        int agentCount = (agent != null && agent.getAgent() != null) ? 1 : 0;
        int mcpServers = configService.getMcpServerCount();

        return Response.ok(Map.of(
                "loaded", agentCount > 0,
                "agentCount", agentCount,
                "initializedModels", agentCount,
                "hasApiKey", configService.hasApiKey(),
                "apiKey", configService.hasApiKey() ? "[CONFIGURADA]" : "",
                "hasMcpServers", mcpServers > 0,
                "mcpServerCount", mcpServers,
                "needsReload", reloadService.needsReload()
        )).build();
    }

    /**
     * Obtiene la configuracion JSON actual.
     */
    @GET
    @Path("/json")
    public Response getConfigJson() {
        LOG.debug("GET /api/config/json");

        return Response.ok(Map.of(
                "json", configService.getCurrentJson()
        )).build();
    }

    /**
     * Obtiene las propiedades MCP generadas (para debug).
     */
    @GET
    @Path("/properties")
    public Response getProperties() {
        LOG.debug("GET /api/config/properties");

        return Response.ok(Map.of(
                "properties", configService.getMcpPropertiesList()
        )).build();
    }

    /**
     * Obtiene la lista de agentes disponibles.
     */
    @GET
    @Path("/agents")
    public Response getAgents() {
        LOG.debug("GET /api/config/agents");

        var agent = configService.getCurrentConfig();
        if (agent == null || agent.getAgent() == null) {
            return Response.ok(List.of()).build();
        }

        var agentDef = agent.getAgent();
        var agentDto = Map.of(
                "name", agentDef.getName(),
                "description", agentDef.getDescription() != null ? agentDef.getDescription() : "",
                "model", agentDef.getModel() != null ? agentDef.getModel() : "gemini-2.5-flash",
                "temperature", agentDef.getTemperature(),
                "mode", "primary",
                "hasMcpServers", agentDef.hasMcpServers(),
                "mcpServerCount", agentDef.hasMcpServers() && agentDef.getMcp() != null ?
                        agentDef.getMcp().getServers().size() : 0
        );

        return Response.ok(List.of(agentDto)).build();
    }

    /**
     * Valida un JSON sin guardarlo.
     */
    @POST
    @Path("/validate")
    public Response validateConfig(ReloadRequest request) {
        LOG.info("POST /api/config/validate");

        if (request == null || request.getJson() == null || request.getJson().isBlank()) {
            return Response.ok(Map.of(
                    "valid", false,
                    "error", "JSON no puede estar vacio"
            )).build();
        }

        // Validar sin recargar
        boolean valid = configService.validateOnly(request.getJson());

        if (valid) {
            return Response.ok(Map.of("valid", true)).build();
        } else {
            return Response.ok(Map.of(
                    "valid", false,
                    "error", "JSON invalido o no cumple con el schema"
            )).build();
        }
    }

    /**
     * Recarga la configuracion con un nuevo JSON.
     */
    @POST
    @Path("/reload")
    public Response reloadConfig(ReloadRequest request) {
        LOG.info("POST /api/config/reload");

        if (request == null || request.getJson() == null || request.getJson().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(ConfigResponse.error("JSON no puede estar vacio"))
                    .build();
        }

        boolean success = configService.validateAndReload(request.getJson());

        if (success) {
            // Notificar que se necesita recarga de MCP
            reloadService.notifyReloadNeeded();

            LOG.info("Configuracion recargada exitosamente");

            return Response.ok(ConfigResponse.success(
                    "Configuracion recargada. Recarga el navegador (F5) para ver los cambios.",
                    configService.getCurrentJson(),
                    configService.getMcpServerCount()
            )).build();
        } else {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(ConfigResponse.error("Error al validar el JSON"))
                    .build();
        }
    }

    /**
     * Establece la API key.
     */
    @POST
    @Path("/apikey")
    public Response setApiKey(ApiKeyRequest request) {
        LOG.info("POST /api/config/apikey");

        if (request == null || request.getApiKey() == null || request.getApiKey().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("success", false, "message", "API key no puede estar vacia"))
                    .build();
        }

        configService.setApiKey(request.getApiKey());

        return Response.ok(Map.of(
                "success", true,
                "message", "API key configurada correctamente"
        )).build();
    }

    /**
     * Obtiene el estado de la API key (sin revelar el valor).
     */
    @GET
    @Path("/apikey")
    public Response getApiKeyStatus() {
        LOG.debug("GET /api/config/apikey");

        return Response.ok(Map.of(
                "hasApiKey", configService.hasApiKey()
        )).build();
    }

    /**
     * Elimina la API key.
     */
    @DELETE
    @Path("/apikey")
    public Response deleteApiKey() {
        LOG.info("DELETE /api/config/apikey");

        configService.setApiKey(null);

        return Response.ok(Map.of(
                "success", true,
                "message", "API key eliminada"
        )).build();
    }
}
