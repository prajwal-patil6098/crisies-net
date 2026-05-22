    package com.crisisnet.dto;

import java.util.List;
import java.util.Map;

/**
 * Payload for POST /api/chat
 *
 * {
 *   "message" : "What is the evacuation protocol for a flooded zone?",
 *   "history" : [
 *     { "role": "user",      "content": "previous question" },
 *     { "role": "assistant", "content": "previous answer"  }
 *   ]
 * }
 *
 * history is sent as the full prior conversation so the Anthropic API
 * maintains context across multiple turns. Each entry must have
 * "role" (user | assistant) and "content" (string).
 */
public class ChatRequest {

    private String                      message;
    private List<Map<String, String>>   history;

    public ChatRequest() {}

    public String                    getMessage() { return message; }
    public List<Map<String, String>> getHistory() { return history; }

    public void setMessage(String message)                      { this.message = message; }
    public void setHistory(List<Map<String, String>> history)   { this.history = history; }
}