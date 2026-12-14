package app.kingpr.copilot;

import java.util.List;

/** Something to ask Copilot about: the prompt, the tools it may use, and how to show it. */
public interface CopilotTopic {

  /** Returns the first prompt. */
  String prompt();

  /** Returns the tool permission patterns Copilot may use without asking. */
  List<String> tools();

  /** Returns a short title, e.g. {@code repo · workflow}. */
  String title();

  /** Returns a short detail shown beside the title. */
  String detail();

  /** Returns a link to the topic, or null when there is none. */
  String url();

  /** Returns the archive its chats are saved under, or null to not save them. */
  default String archive() {
    return null;
  }
}
