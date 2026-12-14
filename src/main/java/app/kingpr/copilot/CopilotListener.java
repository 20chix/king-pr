package app.kingpr.copilot;

/** Receives Copilot's answer as it is written. */
public interface CopilotListener {

  /** Receives the next piece of the answer, as Markdown. */
  void text(String text);

  /** Receives what Copilot is doing now, e.g. running a command. */
  void activity(String activity);
}
