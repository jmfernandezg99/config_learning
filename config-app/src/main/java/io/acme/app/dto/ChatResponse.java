package io.acme.app.dto;

/**
 * DTO para respuestas de chat.
 */
public class ChatResponse {

    private String reply;
    private String conversationId;
    private boolean success;
    private String error;

    public ChatResponse() {
    }

    public static ChatResponse success(String conversationId, String reply) {
        ChatResponse response = new ChatResponse();
        response.setSuccess(true);
        response.setConversationId(conversationId);
        response.setReply(reply);
        return response;
    }

    public static ChatResponse error(String error) {
        ChatResponse response = new ChatResponse();
        response.setSuccess(false);
        response.setError(error);
        return response;
    }

    public String getReply() {
        return reply;
    }

    public void setReply(String reply) {
        this.reply = reply;
    }

    public String getConversationId() {
        return conversationId;
    }

    public void setConversationId(String conversationId) {
        this.conversationId = conversationId;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }
}
