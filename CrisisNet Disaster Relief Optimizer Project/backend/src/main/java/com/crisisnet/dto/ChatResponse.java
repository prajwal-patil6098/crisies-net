package com.crisisnet.dto;

/**
 * Response from POST /api/chat
 *
 * {
 *   "response"     : "Evacuation protocol: ...",
 *   "success"      : true,
 *   "errorMessage" : null,
 *   "mode"         : "API"   | "RULE_BASED"
 * }
 */
public class ChatResponse {

    private String  response;
    private boolean success;
    private String  errorMessage;
    /** "API" when Anthropic was used, "RULE_BASED" when fallback fired. */
    private String  mode;

    public ChatResponse() {}

    public ChatResponse(String response, boolean success, String errorMessage, String mode) {
        this.response     = response;
        this.success      = success;
        this.errorMessage = errorMessage;
        this.mode         = mode;
    }

    public String  getResponse()     { return response; }
    public boolean isSuccess()       { return success; }
    public String  getErrorMessage() { return errorMessage; }
    public String  getMode()         { return mode; }

    public void setResponse(String response)         { this.response = response; }
    public void setSuccess(boolean success)          { this.success = success; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public void setMode(String mode)                 { this.mode = mode; }
}