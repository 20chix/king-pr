package app.kingpr.copilot;

import java.util.Map;

/** A topic whose prompt is its kind's template filled with the topic's values. */
public interface TemplatedTopic extends CopilotTopic {

  /** Returns the template to fill. */
  PromptTemplate template();

  /** Returns the value of each placeholder of the topic's kind. */
  Map<String, String> values();

  @Override
  default String prompt() {
    return template().fill(values());
  }
}
