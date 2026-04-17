package io.acme.app.dto;

/**
 * DTO para requests de recarga de configuracion.
 */
public class ReloadRequest {

    private String json;

    public ReloadRequest() {
    }

    public ReloadRequest(String json) {
        this.json = json;
    }

    public String getJson() {
        return json;
    }

    public void setJson(String json) {
        this.json = json;
    }
}
