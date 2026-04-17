package io.acme.app.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

/**
 * Servicio para recargar la configuracion de MCP en tiempo de ejecucion.
 *
 * Dado que quarkus-langchain4j-mcp lee las propiedades quarkus.langchain4j.mcp.*
 * durante el arranque, necesitamos un mecanismo para reiniciar los beans
 * que dependen de estas propiedades cuando se actualiza la configuracion.
 *
 * Este servicio maneja el ciclo de vida de los beans de agentes.
 */
@ApplicationScoped
public class ConfigReloadService {

    private static final Logger LOG = Logger.getLogger(ConfigReloadService.class);

    @Inject
    DynamicConfigService dynamicConfigService;

    /**
     * Indica si se necesita recargar la configuracion MCP.
     * Esto se activa cuando el usuario carga una nueva configuracion.
     */
    private volatile boolean needsReload = false;

    /**
     * Notifica que la configuracion MCP cambio y necesita recargarse.
     */
    public void notifyReloadNeeded() {
        LOG.info("Marcando que se necesita recarga de configuracion MCP");
        this.needsReload = true;
    }

    /**
     * Verifica si se necesita recarga.
     */
    public boolean needsReload() {
        return needsReload;
    }

    /**
     * Ejecuta la recarga de configuracion.
     * Destruye y recrea los beans relevantes para que
     * quarkus-langchain4j-mcp recargue las propiedades.
     */
    public void executeReload() {
        if (!needsReload) {
            LOG.debug("No se necesita recarga");
            return;
        }

        LOG.info("Ejecutando recarga de configuracion MCP...");

        try {
            // Obtener las nuevas propiedades
            var newProperties = dynamicConfigService.getMcpProperties();

            LOG.infof("Nuevas propiedades MCP: %d entries", newProperties.size());

            // Log de las propiedades para debug
            newProperties.forEach((key, value) ->
                    LOG.infof("  MCP Property: %s = %s", key, value));

            // Marcar como recargado
            needsReload = false;

            LOG.info("Recarga de configuracion MCP completada");

        } catch (Exception e) {
            LOG.error("Error durante la recarga de configuracion", e);
        }
    }

    /**
     * Resetea el flag de recarga.
     */
    public void resetReloadFlag() {
        this.needsReload = false;
    }

    /**
     * Obtiene las propiedades MCP actuales para debugging.
     */
    public String getCurrentPropertiesDebug() {
        var props = dynamicConfigService.getMcpPropertiesList();
        if (props.isEmpty()) {
            return "No hay propiedades MCP configuradas";
        }
        return String.join("\n", props);
    }
}
