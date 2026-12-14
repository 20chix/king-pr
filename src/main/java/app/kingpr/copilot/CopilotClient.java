package app.kingpr.copilot;

import app.kingpr.github.RunningCommand;

/** Asks Copilot to investigate problems. */
public interface CopilotClient {

  /** Starts asking about the topic in a new session, streaming the answer to the listener. */
  RunningCommand ask(CopilotTopic topic, String sessionId, CopilotListener listener);

  /** Starts asking a follow-up about the topic in an existing session, streaming the answer to the listener. */
  RunningCommand followUp(CopilotTopic topic, String sessionId, String question, CopilotListener listener);
}
