package app.kingpr.copilot;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

class PromptTemplateTest {

  @Test
  void fillsEachPlaceholderWithItsValue() {
    PromptTemplate template = new PromptTemplate("Pod {{pod}} in {{namespace}}: {{pod}} restarted");

    assertEquals("Pod api-1 in project: api-1 restarted", template.fill(Map.of("pod", "api-1", "namespace", "project")));
  }

  @Test
  void leavesUnknownPlaceholdersAndValuesThatLookLikePlaceholdersAlone() {
    PromptTemplate template = new PromptTemplate("{{logs}} then {{typo}}");

    assertEquals("see {{events}} then {{typo}}", template.fill(Map.of("logs", "see {{events}}", "events", "x")));
  }
}
