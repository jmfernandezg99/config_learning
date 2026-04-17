package io.acme.config.loader;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import io.acme.config.model.AgentConfig;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Cargador de configuracion JSON desde classpath o fuentes externas.
 *
 * Este loader lee archivos JSON de configuracion de agentes y los convierte
 * en objetos AgentConfig para su uso en la aplicacion.
 */
@ApplicationScoped
public class JsonConfigLoader {

    private static final Logger LOG = Logger.getLogger(JsonConfigLoader.class);

    private final ObjectMapper objectMapper;

    public JsonConfigLoader() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
    }

    /**
     * Carga la configuracion desde el classpath.
     *
     * @param resourcePath Ruta del recurso en classpath (ej: "agents-config.json")
     * @return AgentConfig cargado
     * @throws ConfigLoadException si hay errores al cargar
     */
    public AgentConfig loadFromClasspath(String resourcePath) throws ConfigLoadException {
        LOG.infof("Cargando configuracion desde classpath: %s", resourcePath);

        try (InputStream is = getClass().getClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new ConfigLoadException("No se encontro el recurso en classpath: " + resourcePath);
            }

            String json = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            return loadFromString(json);

        } catch (IOException e) {
            throw new ConfigLoadException("Error al leer el recurso: " + resourcePath, e);
        }
    }

    /**
     * Carga la configuracion desde una cadena JSON.
     *
     * @param json Cadena JSON con la configuracion
     * @return AgentConfig cargado
     * @throws ConfigLoadException si hay errores al parsear
     */
    public AgentConfig loadFromString(String json) throws ConfigLoadException {
        LOG.debug("Parseando configuracion JSON...");

        try {
            AgentConfig config = objectMapper.readValue(json, AgentConfig.class);
            LOG.infof("Configuracion cargada exitosamente: agente=%s",
                    config.getAgent() != null ? config.getAgent().getName() : "N/A");
            return config;

        } catch (IOException e) {
            throw new ConfigLoadException("Error al parsear JSON: " + e.getMessage(), e);
        }
    }

    /**
     * Serializa un AgentConfig a cadena JSON.
     *
     * @param config La configuracion a serializar
     * @return Cadena JSON
     * @throws ConfigLoadException si hay errores al serializar
     */
    public String toJsonString(AgentConfig config) throws ConfigLoadException {
        try {
            StringWriter writer = new StringWriter();
            objectMapper.writeValue(writer, config);
            return writer.toString();
        } catch (IOException e) {
            throw new ConfigLoadException("Error al serializar configuracion a JSON", e);
        }
    }

    /**
     * Convierte un AgentConfig a una cadena JSON minima.
     * Metodo util para debugging.
     */
    public String toPrettyJson(AgentConfig config) {
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(config);
        } catch (Exception e) {
            return config.toString();
        }
    }

    /**
     * Excepcion para errores de carga de configuracion.
     */
    public static class ConfigLoadException extends Exception {
        public ConfigLoadException(String message) {
            super(message);
        }

        public ConfigLoadException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
