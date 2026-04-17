# Config Learning - Dynamic MCP Agent Configuration

## Descripcion

Proyecto de aprendizaje que demuestra como cargar configuracion de agentes MCP desde archivos JSON, **delegando todo el procesamiento a quarkus-langchain4j-mcp**.

Este proyecto NO simula nada. Usa las librerias oficiales de Quarkus y LangChain4J para:
- Descubrir automaticamente servidores MCP
- Ejecutar herramientas MCP
- Gestionar el ciclo de vida de los agentes

## Principios Clave

```
1. DELEGACION TOTAL a quarkus-langchain4j-mcp
   - @McpToolBox hace TODO el trabajo de MCP
   - No simulamos ToolProvider, descubrimiento de tools, ni ejecucion RPC

2. SIMPLICIDAD
   - Un solo agente por aplicacion
   - Configuracion en memoria (sin BD)
   - API Key global

3. CONFIGURACION DINAMICA
   - Cargar agentes desde JSON
   - Recargar sin reiniciar el proceso SO
```

## Estructura del Proyecto

```
config-learning/
├── pom.xml                          # POM padre (Quarkus 3.32.4, LangChain4J 1.8.0.CR2)
│
├── config-core/                     # Libreria reutilizable
│   └── src/main/java/io/acme/config/
│       ├── model/
│       │   ├── AgentConfig.java    # Root config
│       │   ├── AgentDefinition.java # Definicion de agente
│       │   ├── McpConfig.java     # Configuracion MCP
│       │   └── McpServerConfig.java # Servidor MCP individual
│       ├── loader/
│       │   └── JsonConfigLoader.java # Carga JSON desde classpath
│       ├── validator/
│       │   └── JsonSchemaValidator.java # Valida contra schema
│       └── converter/
│           └── JsonToPropertiesConverter.java # JSON -> quarkus.langchain4j.mcp.*
│
└── config-app/                     # Aplicacion demo
    └── src/main/
        ├── java/io/acme/app/
        │   ├── service/
        │   │   ├── DynamicConfigService.java # Gestiona config en memoria
        │   │   ├── ConfigReloadService.java  # Recarga de configuracion
        │   │   ├── AgentAssistant.java      # @RegisterAiService + @McpToolBox
        │   │   └── ChatService.java         # Chat con el agente
        │   ├── resource/
        │   │   ├── ConfigResource.java      # Endpoints de config
        │   │   └── ChatResource.java        # Endpoints de chat
        │   └── dto/                         # DTOs para requests/responses
        └── resources/
            ├── application.properties       # Configuracion Quarkus base
            ├── agents-config.json           # Ejemplo: agente + MCP servers
            ├── agents-schema.json           # JSON Schema para validacion
            └── static/
                └── index.html              # UI simple
```

## Como Ejecutar

### Requisitos Previos

- JDK 17+
- Maven 3.9+
- Un servidor MCP ejecutandose (opcional para testing)

### Desarrollo

```bash
cd config-learning
./mvnw quarkus:dev -pl config-app
```

La aplicacion estara disponible en: http://localhost:8091

### Variables de Entorno

```bash
# Opcional: API Key de Gemini
export GEMINI_API_KEY="tu-api-key"
./mvnw quarkus:dev -pl config-app
```

## API REST

### Configuracion

| Metodo | Endpoint | Descripcion |
|--------|----------|-------------|
| GET | `/api/config/status` | Estado del sistema |
| GET | `/api/config/json` | Configuracion JSON actual |
| GET | `/api/config/properties` | Propiedades MCP generadas |
| POST | `/api/config/validate` | Valida JSON sin guardar |
| POST | `/api/config/reload` | Recarga configuracion |
| POST | `/api/config/apikey` | Configura API key |
| DELETE | `/api/config/apikey` | Elimina API key |

### Chat

| Metodo | Endpoint | Descripcion |
|--------|----------|-------------|
| POST | `/api/chat` | Chat con el agente |
| GET | `/api/chat/info` | Info del agente |
| GET | `/api/chat/ready` | Verifica si esta listo |

## Ejemplo de Configuracion JSON

```json
{
  "$schema": "https://config-learning.io/agents-schema.json",
  "version": "1.0",
  "agent": {
    "id": "main-assistant",
    "name": "Main Assistant",
    "description": "Asistente principal con herramientas MCP",
    "mode": "primary",
    "model": "gemini-2.5-flash",
    "temperature": 0.7,
    "systemPrompt": "Eres un asistente util que puede usar herramientas MCP...",
    "mcp": {
      "enabled": true,
      "servers": [
        {
          "id": "code-explorer",
          "name": "Code Explorer",
          "url": "http://localhost:3001",
          "type": "streamable-http"
        },
        {
          "id": "github-api",
          "name": "GitHub API",
          "url": "http://localhost:3002",
          "type": "streamable-http"
        }
      ]
    }
  }
}
```

## Como Funciona Internamente

### Flujo de Recarga de Configuracion

```
1. Usuario edita JSON en UI
   ↓
2. POST /api/config/reload
   ↓
3. DynamicConfigService.validateAndReload(json)
   ├─ JsonSchemaValidator.validate()
   ├─ JsonConfigLoader.loadFromString()
   └─ JsonToPropertiesConverter.convert()
       → Genera: quarkus.langchain4j.mcp.{name}.url=...
       → Genera: quarkus.langchain4j.mcp.{name}.transport-type=...
   ↓
4. ConfigReloadService.notifyReloadNeeded()
   ↓
5. quarkus-langchain4j-mcp hace SU magia:
   ├─ Detecta propiedades quarkus.langchain4j.mcp.*
   ├─ Crea McpClient para cada servidor
   ├─ Conecta con los servidores
   ├─ Descubre herramientas automaticamente
   └─ Las inyecta en @McpToolBox
   ↓
6. Agente listo con nuevas herramientas
```

### Donde DELEGAMOS a quarkus-langchain4j-mcp

```
❌ NO simulamos: ToolProvider manual
❌ NO simulamos: Descubrimiento de herramientas
❌ NO simulamos: Serializacion RPC JSON-RPC
❌ NO simulamos: Gestion de conexiones MCP

✅ SI usamos: @RegisterAiService (genera implementacion)
✅ SI usamos: @McpToolBox (inyecta herramientas automaticamente)
✅ SI usamos: quarkus.langchain4j.mcp.* properties
```

## Diferencia con tu Proyecto mcp-client

| Aspecto | mcp-client | config-learning |
|---------|------------|-----------------|
| Agentes | Multiples | Uno solo |
| Persistencia | PostgreSQL | Memoria |
| Configuracion | Properties + BD | JSON |
| Proposito | Produccion | Aprendizaje |

## Referencias

- [Quarkus LangChain4J MCP](https://docs.quarkiverse.io/quarkus-langchain4j/dev/mcp.html)
- [SmallRye Config](https://smallrye.io/smallrye-config/)
- [LangChain4J](https://docs.langchain4j.dev/)

---

**Ultima actualizacion**: 16 Abril 2026
