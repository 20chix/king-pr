package app.kingpr.copilot;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/** Turns the Copilot CLI's JSON event lines into answer text and activities for a listener. */
class CopilotEvents implements Consumer<String> {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String TYPE = "type";
  private static final String DATA = "data";
  private static final String CALL_START = "model.call_start";
  private static final String MESSAGE_START = "assistant.message_start";
  private static final String MESSAGE_DELTA = "assistant.message_delta";
  private static final String TOOL_START = "tool.execution_start";
  private static final String TOOL_PARTIAL = "tool.execution_partial_result";
  private static final String TOOL_OUTPUT = "tool.shell_output";
  private static final String TOOL_COMPLETE = "tool.execution_complete";
  private static final String DELTA = "deltaContent";
  private static final String ARGUMENTS = "arguments";
  private static final String DESCRIPTION = "description";
  private static final String COMMAND = "command";
  private static final String TOOL_NAME = "toolName";
  private static final String THINKING = "Thinking…";
  private static final String WRITING = "Writing…";
  private static final String TOOL = "%s: %s";
  private static final String MESSAGE_BREAK = "\n\n";
  private static final String LINE_BREAK = "\n";

  private final CopilotListener listener;
  private final Map<String,String> commandOutput = new HashMap<>();
  private boolean written;

  /** Creates the parser, passing what it reads on to the listener. */
  CopilotEvents(CopilotListener listener) {
    this.listener = listener;
  }

  @Override
  public void accept(String line) {
    JsonNode event = parse(line);
    if (event == null) {
      write(LINE_BREAK + line + LINE_BREAK);
      return;
    }
    JsonNode data = event.path(DATA);
    switch (event.path(TYPE).asText()) {
      case CALL_START -> listener.activity(THINKING);
      case MESSAGE_START -> {
        listener.activity(WRITING);
        if (written) {
          listener.text(MESSAGE_BREAK);
        }
      }
      case MESSAGE_DELTA -> write(data.path(DELTA).asText());
      case TOOL_START -> startTool(data);
      case TOOL_PARTIAL -> appendSnapshot(data);
      case TOOL_OUTPUT -> appendOutput(data.path("toolCallId").asText(), data.path("text").asText(""));
      case TOOL_COMPLETE -> completeTool(data);
      default -> { }
    }
  }

  private void startTool(JsonNode data) {
    String command = data.path(ARGUMENTS).path(COMMAND).asText("");
    String id = data.path("toolCallId").asText();
    String toolName = data.path(TOOL_NAME).asText();
    boolean commandTool = !id.isBlank() && (!command.isBlank() || toolName.equalsIgnoreCase("bash")
        || toolName.equalsIgnoreCase("shell") || toolName.equalsIgnoreCase("terminal"));
    if (commandTool) {
      listener.activity("Running a command…");
      listener.text("\n\n**Command:** `$ " + (command.isBlank() ? toolName : command) + "`\n\n```text\n");
      commandOutput.put(id, "");
    } else {
      listener.activity(tool(data));
    }
  }

  private void appendSnapshot(JsonNode data) {
    String id = data.path("toolCallId").asText();
    String full = data.path("partialOutput").asText("");
    String previous = commandOutput.getOrDefault(id, "");
    if (full.startsWith(previous)) appendOutput(id, full.substring(previous.length()));
    else if (previous.isEmpty()) appendOutput(id, full);
    commandOutput.put(id, full);
  }

  private void appendOutput(String id, String text) {
    if (commandOutput.containsKey(id) && !text.isEmpty()) {
      String previous = commandOutput.get(id);
      int remaining = 12000 - Math.min(previous.length(), 12000);
      if (remaining > 0) listener.text(text.substring(0, Math.min(text.length(), remaining)));
      commandOutput.put(id, previous + text);
    }
  }

  private void completeTool(JsonNode data) {
    String id = data.path("toolCallId").asText();
    if (commandOutput.remove(id) != null) {
      listener.text("\n```\n\nCommand " + (data.path("success").asBoolean(true) ? "finished" : "failed") + ".\n\n");
    }
  }

  private void write(String text) {
    written = true;
    listener.text(text);
  }

  private static String tool(JsonNode data) {
    JsonNode arguments = data.path(ARGUMENTS);
    String name = arguments.path(DESCRIPTION).asText(data.path(TOOL_NAME).asText());
    return arguments.has(COMMAND) ? TOOL.formatted(name, arguments.path(COMMAND).asText()) : name;
  }

  private static JsonNode parse(String line) {
    try {
      JsonNode node = JSON.readTree(line);
      return node != null && node.isObject() ? node : null;
    } catch (JsonProcessingException e) {
      return null;
    }
  }
}
