package io.acme.app.service;

import io.acme.config.converter.JsonToPropertiesConverter;
import io.acme.config.loader.JsonConfigLoader;
import io.acme.config.model.AgentConfig;
import io.acme.config.validator.JsonSchemaValidator;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Servicio central para gestionar la configuracion del agente en memoria.
 *
 * Este servicio:
 * - Carga la configuracion inicial desde classpath al arrancar
 * - Valida nuevas configuraciones contra el schema JSON
 * - Convierte configuraciones JSON a propiedades Quarkus
 * - Almacena todo en memoria (sin persistencia)
 *
 * IMPORTANTE: NO simula el procesamiento MCP. Delega en quarkus-langchain4j-mcp.
 */
@ApplicationScoped
public class DynamicConfigService {

    private static final Logger LOG = Logger.getLogger(DynamicConfigService.class);

    private static final String DEFAULT_CONFIG_FILE = "agents-config.json";
    private static final String SCHEMA_FILE = "agents-schema.json";

    // Instancias directas de las clases de config-core (no se usan inyeccion CDI
    // porque config-core es un modulo separado y Quarkus no las descubre automaticamente)
    private final JsonConfigLoader configLoader;
    private final JsonSchemaValidator schemaValidator;
    private final JsonToPropertiesConverter propertiesConverter;

    // Configuracion actual en memoria
    private AgentConfig currentConfig;

    // Propiedades Quarkus generadas
    private Map<String, String> mcpProperties;

    // API Key actual (para el LLM)
    private String apiKey;

    /**
     * Constructor que inicializa las instancias de config-core.
     */
    public DynamicConfigService() {
        this.configLoader = new JsonConfigLoader();
        this.schemaValidator = new JsonSchemaValidator();
        this.propertiesConverter = new JsonToPropertiesConverter();
        LOG.info("Instancias de config-core inicializadas");
    }

    @PostConstruct
    void init() {
        LOG.info("Inicializando DynamicConfigService...");
        loadInitialConfig();
    }

    /**
     * Carga la configuracion inicial desde el archivo en classpath.
     */
    private void loadInitialConfig() {
        try {
            LOG.infof("Cargando configuracion inicial desde: %s", DEFAULT_CONFIG_FILE);
            currentConfig = configLoader.loadFromClasspath(DEFAULT_CONFIG_FILE);
            mcpProperties = propertiesConverter.convert(currentConfig);

            LOG.infof("Configuracion inicial cargada: agente=%s, servers=%d",
                    currentConfig.getAgent().getName(),
                    currentConfig.getAgent().hasMcpServers() ?
                            currentConfig.getAgent().getMcp().getServers().size() : 0);

        } catch (JsonConfigLoader.ConfigLoadException e) {
            LOG.error("Error al cargar configuracion inicial", e);
            // Crear configuracion por defecto
            createDefaultConfig();
        }
    }

    /**
     * Crea una configuracion por defecto si falla la carga.
     */
    private void createDefaultConfig() {
        LOG.warn("Creando configuracion por defecto...");
        currentConfig = new AgentConfig();
        currentConfig.setVersion("1.0");

        io.acme.config.model.AgentDefinition agent = new io.acme.config.model.AgentDefinition();
        agent.setId("default-agent");
        agent.setName("Default Assistant");
        agent.setDescription("Agente por defecto sin servidores MCP");
        agent.setModel("gemini-2.5-flash");
        agent.setTemperature(0.7);
        agent.setSystemPrompt("Eres un asistente util.");

        currentConfig.setAgent(agent);
        mcpProperties = Collections.emptyMap();
    }

    /**
     * Valida y recarga la configuracion JSON.
     *
     * @param jsonString Nueva configuracion JSON
     * @return true si es valida y se cargo, false si hubo error
     */
    public boolean validateAndReload(String jsonString) {
        LOG.info("Validando nueva configuracion...");

        // Validar contra schema
        JsonSchemaValidator.ValidationResult result = schemaValidator.validate(jsonString);
        if (!result.isValid()) {
            LOG.warnf("Validacion fallida: %s", result.getError());
            return false;
        }

        try {
            // Parsear JSON
            AgentConfig newConfig = configLoader.loadFromString(jsonString);

            // Convertir a propiedades
            mcpProperties = propertiesConverter.convert(newConfig);

            // Actualizar configuracion en memoria
            currentConfig = newConfig;

            LOG.infof("Configuracion recargada exitosamente: agente=%s",
                    currentConfig.getAgent().getName());

            return true;

        } catch (JsonConfigLoader.ConfigLoadException e) {
            LOG.error("Error al parsear configuracion", e);
            return false;
        }
    }

    /**
     * Valida un JSON sin guardarlo (solo verificacion, no modifica estado).
     *
     * @param jsonString Configuracion JSON a validar
     * @return true si es valida, false si hay errores
     */
    public boolean validateOnly(String jsonString) {
        if (jsonString == null || jsonString.isBlank()) {
            LOG.warn("JSON vacio o nulo");
            return false;
        }

        // Validar estructura JSON
        JsonSchemaValidator.ValidationResult result = schemaValidator.validate(jsonString);
        if (!result.isValid()) {
            LOG.warnf("Validacion fallida: %s", result.getError());
            return false;
        }

        // Verificar que se puede parsear
        try {
            configLoader.loadFromString(jsonString);
            LOG.debug("JSON valido (sin recargar)");
            return true;
        } catch (JsonConfigLoader.ConfigLoadException e) {
            LOG.warnf("Error al parsear JSON: %s", e.getMessage());
            return false;
        }
    }

    /**
     * Obtiene la configuracion actual.
     */
    public AgentConfig getCurrentConfig() {
        return currentConfig;
    }

    /**
     * Obtiene las propiedades MCP generadas.
     */
    public Map<String, String> getMcpProperties() {
        return mcpProperties;
    }

    /**
     * Obtiene las propiedades como lista de strings (para debug).
     */
    public List<String> getMcpPropertiesList() {
        return propertiesConverter.toPropertyList(mcpProperties);
    }

    /**
     * Obtiene el JSON de la configuracion actual.
     */
    public String getCurrentJson() {
        try {
            return configLoader.toJsonString(currentConfig);
        } catch (JsonConfigLoader.ConfigLoadException e) {
            LOG.error("Error al serializar configuracion", e);
            return "{}";
        }
    }

    /**
     * Obtiene el JSON preformateado para debug.
     */
    public String getCurrentPrettyJson() {
        return configLoader.toPrettyJson(currentConfig);
    }

    /**
     * Establece la API key para el LLM.
     */
    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
        LOG.info("API key actualizada");
    }

    /**
     * Obtiene la API key actual.
     */
    public String getApiKey() {
        return apiKey;
    }

    /**
     * Verifica si hay una API key configurada.
     */
    public boolean hasApiKey() {
        return apiKey != null && !apiKey.isEmpty();
    }

    /**
     * Obtiene el system prompt efectivo del agente.
     */
    public String getAgentSystemPrompt() {
        if (currentConfig != null && currentConfig.getAgent() != null) {
            return currentConfig.getAgent().getEffectiveSystemPrompt();
        }
        return "Eres un asistente util.";
    }

    /**
     * Obtiene la temperatura del agente.
     */
    public double getAgentTemperature() {
        if (currentConfig != null && currentConfig.getAgent() != null) {
            return currentConfig.getAgent().getTemperature();
        }
        return 0.7;
    }

    /**
     * Obtiene el modelo del agente.
     */
    public String getAgentModel() {
        if (currentConfig != null && currentConfig.getAgent() != null) {
            return currentConfig.getAgent().getModel();
        }
        return "gemini-2.5-flash";
    }

    /**
     * Verifica si hay servidores MCP configurados.
     */
    public boolean hasMcpServers() {
        if (currentConfig != null && currentConfig.getAgent() != null) {
            return currentConfig.getAgent().hasMcpServers();
        }
        return false;
    }

    /**
     * Obtiene el numero de servidores MCP configurados.
     */
    public int getMcpServerCount() {
        if (hasMcpServers() && currentConfig.getAgent().getMcp() != null) {
            return currentConfig.getAgent().getMcp().getServers().size();
        }
        return 0;
    }
}
