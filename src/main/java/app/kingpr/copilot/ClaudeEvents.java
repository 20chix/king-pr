package app.kingpr.copilot;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/** Converts Claude Code's streaming JSON events into response text and progress updates. */
final class ClaudeEvents implements Consumer<String> {
  private static final ObjectMapper JSON = new ObjectMapper();
  private final CopilotListener listener;
  private final AtomicBoolean streamedText = new AtomicBoolean();

  ClaudeEvents(CopilotListener listener) { this.listener = listener; }

  @Override
  public void accept(String line) {
    try {
      JsonNode message = JSON.readTree(line);
      if (message == null || !message.isObject()) {
        listener.text(line + "\n");
        return;
      }
      String type = message.path("type").asText();
      if (type.equals("stream_event")) {
        JsonNode event = message.path("event");
        String eventType = event.path("type").asText();
        if (eventType.equals("content_block_delta")) {
          JsonNode delta = event.path("delta");
          String text = delta.path("text").asText("");
          if (!text.isEmpty()) {
            streamedText.set(true);
            listener.text(text);
          }
        } else if (eventType.equals("content_block_start")) {
          JsonNode block = event.path("content_block");
          if (block.path("type").asText().equals("tool_use")) {
            listener.activity("Claude requested tool " + block.path("name").asText("unknown"));
          } else if (block.path("type").asText().equals("text")) {
            listener.activity("Writing response…");
          }
        } else if (eventType.equals("message_start")) {
          listener.activity("Claude is thinking…");
        }
      } else if (type.equals("assistant") && !streamedText.get()) {
        message.path("message").path("content").forEach(block -> {
          if (block.path("type").asText().equals("text")) listener.text(block.path("text").asText());
        });
        streamedText.set(true);
      } else if (type.equals("result")) {
        if (message.path("is_error").asBoolean(false)) {
          listener.text("\nClaude error: " + message.path("result").asText("Request failed") + "\n");
        } else if (!streamedText.get() && !message.path("result").asText().isBlank()) {
          listener.text(message.path("result").asText());
        }
      }
    } catch (JsonProcessingException e) {
      listener.text(line + "\n");
    }
  }
}
