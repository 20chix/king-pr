package app.kingpr.copilot;

import static org.junit.jupiter.api.Assertions.assertEquals;

import app.kingpr.github.RunningCommand;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CopilotCliClientTest {

  private static final RunPrompt TOPIC = RunPromptTest.TOPIC;
  private static final String SESSION = "d9a56c87-4939-4b89-8722-c8ebcbbdf6aa";
  private static final List<String> EVENTS = List.of(
      "{\"type\":\"session.tools_updated\",\"data\":{\"model\":\"m\"}}",
      "{\"type\":\"model.call_start\",\"data\":{}}",
      "{\"type\":\"assistant.message_start\",\"data\":{\"messageId\":\"1\"}}",
      "{\"type\":\"assistant.message_delta\",\"data\":{\"deltaContent\":\"Let me look\"}}",
      "{\"type\":\"assistant.message_delta\",\"data\":{\"deltaContent\":\" at the run.\"}}",
      "{\"type\":\"assistant.message\",\"data\":{\"content\":\"Let me look at the run.\"}}",
      "{\"type\":\"tool.execution_start\",\"data\":{\"toolName\":\"bash\","
          + "\"arguments\":{\"command\":\"gh run view 1 --log-failed\",\"description\":\"Read failed logs\"}}}",
      "{\"type\":\"assistant.message_start\",\"data\":{\"messageId\":\"2\"}}",
      "{\"type\":\"assistant.message_delta\",\"data\":{\"deltaContent\":\"The deploy failed.\"}}",
      "Error: rate limited");

  private final List<List<String>> commands = new ArrayList<>();
  private final List<String> texts = new ArrayList<>();
  private final List<String> activities = new ArrayList<>();
  private final CopilotListener listener = new CopilotListener() {
    @Override
    public void text(String text) {
      texts.add(text);
    }

    @Override
    public void activity(String activity) {
      activities.add(activity);
    }
  };
  private final CopilotCliClient client = new CopilotCliClient((command, onLine) -> {
    commands.add(command);
    return new RunningCommand() {
      @Override
      public void waitFor() {
        EVENTS.forEach(onLine);
      }

      @Override
      public void stop() {
      }
    };
  });

  @Test
  void asksCopilotInANamedSessionWithOnlyTheTopicsToolsAsJsonEvents() {
    client.ask(TOPIC, SESSION, listener).waitFor();

    assertEquals(List.of(List.of("copilot", "-p", TOPIC.prompt(),
        "--session-id", SESSION, "-s", "--no-color", "--output-format", "json",
        "--allow-tool", "shell(gh run view:*)", "--allow-tool", "shell(gh run list:*)")), commands);
  }

  @Test
  void asksAFollowUpInTheSameSessionWithTheTopicsTools() {
    client.followUp(TOPIC, SESSION, "How do I fix it?", listener).waitFor();

    assertEquals(List.of(List.of("copilot", "-p", "How do I fix it?", "--session-id", SESSION, "-s", "--no-color",
        "--output-format", "json",
        "--allow-tool", "shell(gh run view:*)", "--allow-tool", "shell(gh run list:*)")), commands);
  }

  @Test
  void streamsTheAnswerAsItIsWrittenSeparatingMessagesAndPassingOnOtherOutput() {
    client.ask(TOPIC, SESSION, listener).waitFor();

    assertEquals(List.of("Let me look", " at the run.", "\n\n", "The deploy failed.", "\nError: rate limited\n"),
        texts);
  }

  @Test
  void reportsWhatCopilotIsDoing() {
    client.ask(TOPIC, SESSION, listener).waitFor();

    assertEquals(List.of("Thinking…", "Writing…", "Read failed logs: gh run view 1 --log-failed", "Writing…"),
        activities);
  }
}
