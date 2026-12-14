package app.kingpr.copilot;

import app.kingpr.github.RunningCommand;
import app.kingpr.github.StreamingCommandRunner;
import java.util.List;
import java.util.stream.Stream;

/** {@link CopilotClient} backed by the {@code copilot} CLI, allowed only the topic's tools, streaming its JSON events. */
public class CopilotCliClient implements CopilotClient {

  private static final String COPILOT = "copilot";
  private static final String PROMPT_FLAG = "-p";
  private static final String SESSION_FLAG = "--session-id";
  private static final String SILENT_FLAG = "-s";
  private static final String NO_COLOR_FLAG = "--no-color";
  private static final String OUTPUT_FORMAT_FLAG = "--output-format";
  private static final String JSON_FORMAT = "json";
  private static final String ALLOW_TOOL_FLAG = "--allow-tool";

  private final StreamingCommandRunner runner;

  /** Creates the client, running {@code copilot} through the runner. */
  public CopilotCliClient(StreamingCommandRunner runner) {
    this.runner = runner;
  }

  @Override
  public RunningCommand ask(CopilotTopic topic, String sessionId, CopilotListener listener) {
    return run(topic.prompt(), topic, sessionId, listener);
  }

  @Override
  public RunningCommand followUp(CopilotTopic topic, String sessionId, String question, CopilotListener listener) {
    return run(question, topic, sessionId, listener);
  }

  private RunningCommand run(String prompt, CopilotTopic topic, String sessionId, CopilotListener listener) {
    Stream<String> base = Stream.of(COPILOT, PROMPT_FLAG, prompt, SESSION_FLAG, sessionId, SILENT_FLAG, NO_COLOR_FLAG,
        OUTPUT_FORMAT_FLAG, JSON_FORMAT);
    Stream<String> tools = topic.tools().stream().flatMap(tool -> Stream.of(ALLOW_TOOL_FLAG, tool));
    return runner.start(Stream.concat(base, tools).toList(), new CopilotEvents(listener));
  }
}
