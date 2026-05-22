package com.crisisnet.controller;

import com.crisisnet.dto.ChatRequest;
import com.crisisnet.dto.ChatResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

/**
 * ═══════════════════════════════════════════════════════════════
 *  ChatController — Emergency AI Assistant
 * ═══════════════════════════════════════════════════════════════
 *
 *  POST /api/chat
 *
 *  Provider priority (first configured key wins):
 *  ┌─────────────────────────────────────────────────────────┐
 *  │  1. GROQ  (FREE) — llama-3.3-70b-versatile              │
 *  │     Key from: https://console.groq.com                  │
 *  │     Free tier: 14,400 req/day · 500K tokens/day         │
 *  │                                                         │
 *  │  2. ANTHROPIC  — claude-sonnet-4-20250514               │
 *  │     Key from: https://console.anthropic.com             │
 *  │                                                         │
 *  │  3. RULE-BASED FALLBACK — always available, no key      │
 *  └─────────────────────────────────────────────────────────┘
 *
 *  Groq uses OpenAI-compatible API format.
 *  Anthropic uses its own /v1/messages format.
 * ═══════════════════════════════════════════════════════════════
 */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    // ── Groq (FREE) ─────────────────────────────────────────────
    private static final String GROQ_URL   = "https://api.groq.com/openai/v1/chat/completions";
    private static final String GROQ_MODEL = "llama-3.3-70b-versatile";  // Fast + smart, free

    // ── Anthropic ────────────────────────────────────────────────
    private static final String ANTHROPIC_URL     = "https://api.anthropic.com/v1/messages";
    private static final String ANTHROPIC_VERSION = "2023-06-01";
    private static final String ANTHROPIC_MODEL   = "claude-sonnet-4-20250514";

    // ── Shared ───────────────────────────────────────────────────
    private static final int MAX_TOKENS = 1024;

    private static final String SYSTEM_PROMPT =
        "You are CrisisNet Emergency AI, an intelligent assistant embedded in a real-time " +
        "disaster relief coordination platform operating in Kerala, India. " +
        "You assist rescue coordinators with: evacuation procedures, medical triage, " +
        "supply logistics, road condition assessment, rescue team coordination, " +
        "flood response, and emergency resource allocation. " +
        "The platform manages 8 cities: Command HQ, Kochi, Thrissur, Palakkad, " +
        "Kozhikode, Kannur, Malappuram, and Wayanad. " +
        "Keep responses under 200 words, actionable, and use bullet points for protocols. " +
        "When uncertain, direct users to NDRF/SDRF official guidelines.";

    @Value("${groq.api.key:}")
    private String groqApiKey;

    @Value("${anthropic.api.key:}")
    private String anthropicApiKey;

    private final ObjectMapper objectMapper;
    private final HttpClient   httpClient;

    public ChatController(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient   = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    // ── Main endpoint ────────────────────────────────────────────

    @PostMapping
    public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest request) {
        if (request.getMessage() == null || request.getMessage().isBlank()) {
            return ResponseEntity.badRequest()
                    .body(new ChatResponse("Please enter a message.", false, "Empty message", "ERROR"));
        }

        // ── Try Groq first (FREE) ────────────────────────────────
        if (isConfigured(groqApiKey)) {
            try {
                String resp = callGroq(request);
                return ResponseEntity.ok(new ChatResponse(resp, true, null, "GROQ"));
            } catch (Exception ex) {
                System.err.println("[CrisisNet] Groq API error: " + ex.getMessage());
            }
        }

        // ── Try Anthropic second ─────────────────────────────────
        if (isConfigured(anthropicApiKey)) {
            try {
                String resp = callAnthropic(request);
                return ResponseEntity.ok(new ChatResponse(resp, true, null, "ANTHROPIC"));
            } catch (Exception ex) {
                System.err.println("[CrisisNet] Anthropic API error: " + ex.getMessage());
            }
        }

        // ── Rule-based fallback (always available) ───────────────
        return ResponseEntity.ok(
                new ChatResponse(getRuleBasedResponse(request.getMessage()), true, null, "RULE_BASED"));
    }

    // ── GROQ API call (OpenAI-compatible format) ─────────────────

    /**
     * Groq uses the OpenAI Chat Completions API format:
     * POST https://api.groq.com/openai/v1/chat/completions
     * {
     *   "model": "llama-3.3-70b-versatile",
     *   "messages": [
     *     { "role": "system",    "content": "..." },
     *     { "role": "user",      "content": "..." },
     *     { "role": "assistant", "content": "..." }
     *   ],
     *   "max_tokens": 1024
     * }
     *
     * Response: { "choices": [ { "message": { "content": "..." } } ] }
     */
    private String callGroq(ChatRequest request) throws Exception {
        // Build messages: system + history + current message
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", SYSTEM_PROMPT));
        if (request.getHistory() != null) messages.addAll(request.getHistory());
        messages.add(Map.of("role", "user", "content", request.getMessage()));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model",      GROQ_MODEL);
        body.put("max_tokens", MAX_TOKENS);
        body.put("messages",   messages);
        body.put("temperature", 0.7);

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(GROQ_URL))
                .header("Content-Type",  "application/json")
                .header("Authorization", "Bearer " + groqApiKey)
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                .timeout(Duration.ofSeconds(30))
                .build();

        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());

        if (res.statusCode() != 200) {
            throw new RuntimeException("Groq returned HTTP " + res.statusCode() + ": " + res.body());
        }

        // Parse: choices[0].message.content
        JsonNode root = objectMapper.readTree(res.body());
        return root.path("choices").get(0).path("message").path("content").asText();
    }

    // ── ANTHROPIC API call ───────────────────────────────────────

    /**
     * Anthropic /v1/messages format:
     * {
     *   "model": "claude-sonnet-4-20250514",
     *   "system": "...",
     *   "messages": [ { "role": "user", "content": "..." } ],
     *   "max_tokens": 1024
     * }
     *
     * Response: { "content": [ { "type": "text", "text": "..." } ] }
     */
    private String callAnthropic(ChatRequest request) throws Exception {
        List<Map<String, String>> messages = new ArrayList<>();
        if (request.getHistory() != null) messages.addAll(request.getHistory());
        messages.add(Map.of("role", "user", "content", request.getMessage()));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model",      ANTHROPIC_MODEL);
        body.put("max_tokens", MAX_TOKENS);
        body.put("system",     SYSTEM_PROMPT);
        body.put("messages",   messages);

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(ANTHROPIC_URL))
                .header("Content-Type",      "application/json")
                .header("x-api-key",         anthropicApiKey)
                .header("anthropic-version", ANTHROPIC_VERSION)
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                .timeout(Duration.ofSeconds(30))
                .build();

        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());

        if (res.statusCode() != 200) {
            throw new RuntimeException("Anthropic returned HTTP " + res.statusCode() + ": " + res.body());
        }

        // Parse: content[0].text
        JsonNode root = objectMapper.readTree(res.body());
        return root.path("content").get(0).path("text").asText();
    }

    // ── Helper ───────────────────────────────────────────────────

    private boolean isConfigured(String key) {
        return key != null && !key.isBlank()
                && !key.startsWith("YOUR_")
                && !key.equals("sk-...");
    }

    // ── RULE-BASED FALLBACK ──────────────────────────────────────

    private String getRuleBasedResponse(String message) {
        String m = message.toLowerCase();

        if (has(m,"evacuate","evacuation","escape","flee"))
            return "🚨 EVACUATION PROTOCOL\n" +
                   "• Alert all units — radio channel 5 / 3 siren blasts\n" +
                   "• Move to high ground (> 50 m elevation)\n" +
                   "• Priority order: infants → elderly → disabled → others\n" +
                   "• Avoid flooded roads — use CrisisNet map for live conditions\n" +
                   "• Assembly: nearest government school / elevated temple\n" +
                   "• SDRF Kerala hotline: 0471-2727155";

        if (has(m,"medical","injury","wound","first aid","hospital","doctor","bleed"))
            return "💊 MEDICAL EMERGENCY\n" +
                   "• Call 108 (ambulance) immediately\n" +
                   "• Bleeding: firm direct pressure with clean cloth\n" +
                   "• Snake bite: immobilise limb → hospital ASAP, no incision\n" +
                   "• Do NOT move suspected spinal injuries\n" +
                   "• Trauma centres: KIMS Thrissur · Govt Medical College Kozhikode\n" +
                   "• First Aid Kits available in CrisisNet supply catalogue";

        if (has(m,"supply","food","water","medicine","stock","inventory","kit"))
            return "📦 SUPPLY MANAGEMENT\n" +
                   "• Live stock shown in Supply Catalogue panel (left sidebar)\n" +
                   "• Launch Mission Optimise → 0/1 Knapsack auto-selects best items\n" +
                   "• 🔥 Perishable items dispatched first (1.3× priority boost)\n" +
                   "• Stock decrements automatically after each mission dispatch\n" +
                   "• Critical items: Medicines > Baby Formula > Water Tablets";

        if (has(m,"flood","water level","dam","river","breach","surge"))
            return "🌊 FLOOD RESPONSE\n" +
                   "• Mark flooded roads as FLOODED in Network Config (×2.5 cost penalty)\n" +
                   "• Dam status — Idamalayar: 0485-2232479 · Bhoothathankettu: CWC app\n" +
                   "• Never drive through >15 cm moving water\n" +
                   "• Helicopter rescue: NDRF 011-24363260\n" +
                   "• Boat rescue coordination: Coast Guard 1554";

        if (has(m,"landslide","mudslide","slope","hill","slide"))
            return "⛰ LANDSLIDE RESPONSE\n" +
                   "• 500 m exclusion zone — risk of secondary slides\n" +
                   "• Mark affected roads DAMAGED in Network Config (excluded from routing)\n" +
                   "• No vehicles — use helicopter for access\n" +
                   "• GSI alerts: bhukosh.gsi.gov.in\n" +
                   "• Wayanad & Kozhikode are highest-risk zones in the network";

        if (has(m,"route","road","path","block","condition","condition","travel"))
            return "🗺 ROUTE GUIDANCE\n" +
                   "• Network Config panel → change road condition via dropdown\n" +
                   "• CLEAR ×1.0 → HEAVY RAIN ×1.5 → FLOODED ×2.5 → DAMAGED ∞\n" +
                   "• Dijkstra uses weighted costs — condition changes reflect instantly\n" +
                   "• Run Mission Optimise to recalculate safest path\n" +
                   "• Live route visualisation shown on the map";

        if (has(m,"vehicle","truck","dispatch","fleet","driver","convoy"))
            return "🚛 VEHICLE TRACKING\n" +
                   "• Vehicle strip (bottom) shows live status of all trucks\n" +
                   "• After optimisation → click Dispatch in Results panel\n" +
                   "• Vehicle animates along the optimised path on the map\n" +
                   "• Status: IDLE (blue) → EN_ROUTE (amber pulsing) → ARRIVED (green)\n" +
                   "• VHF comms: Channel 5 (156.25 MHz) · Breakdown: KSRTC 1800-425-1234";

        if (has(m,"contact","helpline","number","call","phone","emergency number"))
            return "📞 EMERGENCY CONTACTS — KERALA\n" +
                   "• Ambulance:          108\n" +
                   "• Police:             100\n" +
                   "• Fire:               101\n" +
                   "• Disaster Helpline:  1077\n" +
                   "• NDRF Control Room:  011-24363260\n" +
                   "• SDRF Kerala:        0471-2727155\n" +
                   "• Coast Guard:        1554\n" +
                   "• State EOC:          0471-2364424\n" +
                   "• Women Helpline:     1091";

        if (has(m,"groq","api","key","model","ai","chatbot","configure","llama"))
            return "🔑 CHATBOT CONFIGURATION\n" +
                   "Currently running in Rule-Based mode.\n\n" +
                   "To enable full AI responses (FREE):\n" +
                   "1. Go to console.groq.com → Create account\n" +
                   "2. Click 'API Keys' → 'Create API Key'\n" +
                   "3. Copy the key (starts with gsk_...)\n" +
                   "4. Open backend/src/main/resources/application.properties\n" +
                   "5. Set: groq.api.key=gsk_yourKeyHere\n" +
                   "6. Restart Spring Boot: mvn spring-boot:run\n\n" +
                   "Free tier: 14,400 requests/day — more than enough!";

        if (has(m,"hello","hi","hey","start","help","what can"))
            return "👋 CrisisNet AI — Ready for Emergency Operations\n\n" +
                   "I can assist with:\n" +
                   "• 🚨 Evacuation protocols & routes\n" +
                   "• 💊 Medical emergencies & triage\n" +
                   "• 📦 Supply management & stock\n" +
                   "• 🌊 Flood & landslide response\n" +
                   "• 🗺 Road conditions & routing\n" +
                   "• 🚛 Vehicle dispatch & tracking\n" +
                   "• 📞 Emergency contact numbers\n\n" +
                   "Currently in Rule-Based mode. For full AI, see: 'how to configure groq api'";

        return "ℹ CrisisNet AI (Rule-Based Mode)\n\n" +
               "I handle: evacuation · medical · supplies · flood · landslide · " +
               "routes · vehicles · contacts.\n\n" +
               "Ask me anything about those topics, or type 'configure groq api' " +
               "to enable full AI responses for free.";
    }

    private boolean has(String msg, String... keywords) {
        for (String k : keywords) if (msg.contains(k)) return true;
        return false;
    }
}