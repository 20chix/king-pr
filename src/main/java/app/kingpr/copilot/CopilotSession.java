package app.kingpr.copilot;

import java.time.Instant;

/** A saved Copilot chat: its session id, when it started, and the chat as Markdown. */
public record CopilotSession(String id, Instant started, String chat) {
}
