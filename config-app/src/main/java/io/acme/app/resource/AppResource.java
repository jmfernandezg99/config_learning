package io.acme.app.resource;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.jboss.logging.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Recurso para servir la interfaz de usuario HTML.
 * 
 * La interfaz se sirve en /app y permite:
 * - Ver estado del sistema y agentes configurados
 * - Configurar la API key de Gemini
 * - Editar y recargar la configuracion JSON
 * - Chatear con los agentes MCP configurados
 */
@Path("/app")
public class AppResource {

    private static final Logger LOG = Logger.getLogger(AppResource.class);
    private static final String INDEX_HTML = "/static/index.html";

    /**
     * Sirve la interfaz de usuario principal.
     * 
     * @return Contenido HTML de la aplicacion
     */
    @GET
    @Produces(MediaType.TEXT_HTML)
    public String getIndex() {
        LOG.debug("Sirviendo interfaz de usuario desde: " + INDEX_HTML);
        
        try (InputStream is = getClass().getResourceAsStream(INDEX_HTML)) {
            if (is == null) {
                LOG.error("No se encontro el archivo: " + INDEX_HTML);
                return getErrorPage("Archivo de interfaz no encontrado");
            }
            
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
            
        } catch (IOException e) {
            LOG.error("Error al leer el archivo de interfaz", e);
            return getErrorPage("Error al cargar la interfaz: " + e.getMessage());
        }
    }

    /**
     * Genera una pagina de error HTML simple.
     */
    private String getErrorPage(String message) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="UTF-8">
                <title>Error - Config Learning</title>
                <style>
                    body {
                        font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
                        display: flex;
                        justify-content: center;
                        align-items: center;
                        height: 100vh;
                        margin: 0;
                        background: #f5f5f5;
                    }
                    .error {
                        background: white;
                        padding: 40px;
                        border-radius: 8px;
                        box-shadow: 0 2px 10px rgba(0,0,0,0.1);
                        text-align: center;
                    }
                    h1 { color: #e74c3c; }
                    p { color: #666; }
                </style>
            </head>
            <body>
                <div class="error">
                    <h1>Error</h1>
                    <p>%s</p>
                </div>
            </body>
            </html>
            """.formatted(message);
    }
}
