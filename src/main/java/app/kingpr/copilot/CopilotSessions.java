package app.kingpr.copilot;

import java.util.List;

/** Keeps Copilot chats grouped by archive, e.g. {@code test/namespace/app}. */
public interface CopilotSessions {

  /** Saves the session under the archive, replacing any earlier save of it. */
  void save(String archive, CopilotSession session);

  /** Returns the archive's sessions, newest first. */
  List<CopilotSession> list(String archive);
}
