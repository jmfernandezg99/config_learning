package io.acme.app.service;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Fabrica para crear instancias de AgentAssistant en tiempo de ejecucion.
 *
 * Esta clase:
 * - Obtiene la API key de DynamicConfigService (configurada por el usuario via UI)
 * - Crea un ChatModel con esa API key en RUNTIME
 * - Accede a las herramientas MCP registradas por quarkus-langchain4j-mcp
 * - Instancia un AgentAssistant con el modelo y las herramientas
 * - Cachea la instancia para reutilizarla (una sola vez)
 *
 * IMPORTANTE: Delega TODO el procesamiento MCP a quarkus-langchain4j-mcp.
 */
@ApplicationScoped
public class DynamicAgentFactory {

    private static final Logger LOG = Logger.getLogger(DynamicAgentFactory.class);

    private static final String DEFAULT_MODEL = "gemini-2.0-flash";
    private static final double DEFAULT_TEMPERATURE = 0.7;

    @jakarta.inject.Inject
    private DynamicConfigService configService;

    // Instancia cacheada del agente (se crea una sola vez)
    private final AtomicReference<AgentAssistant> cachedAgent = new AtomicReference<>();

    // Flag para saber si necesitamos recrear el agente
    private final AtomicReference<String> cachedApiKeyHash = new AtomicReference<>();

    /**
     * Obtiene o crea el agente AI.
     * Obtiene o crea el agente AI.
     *
     * El agente se crea una sola vez con la API key actual.
     * Si la API key cambia, se recrea automaticamente.
     *
     * @return Instancia de AgentAssistant lista para usar
     * @throws IllegalStateException si no hay API key configurada
     */
    public synchronized AgentAssistant getAgent() {
        if (configService == null) {
            throw new IllegalStateException("DynamicAgentFactory no esta correctamente inicializado");
        }

        // Verificar si hay API key
        if (!configService.hasApiKey()) {
            throw new IllegalStateException("No hay API key configurada. Configura tu API key de Gemini via POST /api/config/apikey");
        }

        String currentApiKey = configService.getApiKey();
        String currentApiKeyHash = hashApiKey(currentApiKey);
        String cachedHash = cachedApiKeyHash.get();

        // Verificar si necesitamos recrear el agente
        if (cachedAgent.get() == null || !currentApiKeyHash.equals(cachedHash)) {
            LOG.info("Creando nueva instancia de AgentAssistant con API key actualizada");

            // Invalidar cache anterior
            cachedAgent.set(null);

            // Crear nuevo agente
            AgentAssistant newAgent = createAgent(currentApiKey);

            // Actualizar cache
            cachedAgent.set(newAgent);
            cachedApiKeyHash.set(currentApiKeyHash);

            LOG.info("AgentAssistant creado y cacheado exitosamente");
        }

        return cachedAgent.get();
    }

    /**
     * Fuerza la recreacion del agente (ej: despues de cambiar configuracion MCP).
     */
    public synchronized void invalidateAgent() {
        LOG.info("Invalidando cache del agente - se recreara en la proxima llamada");
        cachedAgent.set(null);
        // No reseteamos cachedApiKeyHash para mantener la referencia de la key
    }

    /**
     * Crea una nueva instancia del agente.
     */
    private AgentAssistant createAgent(String apiKey) {
        LOG.info("Creando AgentAssistant...");

        // 1. Crear ChatModel con la API key del usuario
        ChatModel chatModel = createChatModel(apiKey);
        LOG.debug("ChatModel creado con API key");

        // 2. Obtener system prompt del agente
        String systemPrompt = configService.getAgentSystemPrompt();
        LOG.debugf("System prompt obtenido: %s caracteres", systemPrompt.length());

        // 3. Obtener herramientas MCP (si hay servidores configurados)
        int toolCount = configService.getMcpServerCount();
        LOG.infof("Servidores MCP disponibles: %d", toolCount);

        // 4. Crear instancia del agente
        return new AgentAssistantImpl(chatModel, systemPrompt, toolCount);
    }

    /**
     * Crea un ChatModel con la API key proporcionada.
     */
    private ChatModel createChatModel(String apiKey) {
        String model = configService.getAgentModel();
        if (model == null || model.isBlank()) {
            model = DEFAULT_MODEL;
        }

        double temperature = configService.getAgentTemperature();

        LOG.infof("Creando GoogleAiGeminiChatModel: model=%s, temperature=%.1f", model, temperature);

        return GoogleAiGeminiChatModel.builder()
                .apiKey(apiKey)
                .modelName(model)
                .temperature(temperature)
                .build();
    }

    /**
     * Verifica si el agente esta listo para usar.
     */
    public boolean isAgentReady() {
        return configService != null && configService.hasApiKey() && cachedAgent.get() != null;
    }

    /**
     * Obtiene informacion del agente cacheado.
     */
    public AgentInfo getAgentInfo() {
        AgentAssistant agent = cachedAgent.get();
        return new AgentInfo(
                agent != null,
                configService != null ? configService.getMcpServerCount() : 0,
                agent != null ? agent.getToolCount() : 0
        );
    }

    /**
     * Hash simple de la API key para comparacion.
     */
    private String hashApiKey(String apiKey) {
        if (apiKey == null) return "null";
        // Usar los primeros y ultimos caracteres para identificacion rapida
        if (apiKey.length() <= 8) return apiKey.hashCode() + "";
        return apiKey.substring(0, 4) + "..." + apiKey.substring(apiKey.length() - 4);
    }

    /**
     * Record de informacion del agente.
     */
    public record AgentInfo(
            boolean isInitialized,
            int mcpServerCount,
            int toolCount
    ) {}
}
