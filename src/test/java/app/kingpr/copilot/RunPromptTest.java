package app.kingpr.copilot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.kingpr.model.CheckStatus;
import app.kingpr.model.WorkflowRun;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class RunPromptTest {

  static final WorkflowRun FAILED_RUN = new WorkflowRun("example-org/repo-a", 42, "deploy", "fix: thing",
      "main", "push", CheckStatus.FAILED, Instant.EPOCH, "https://github.com/example-org/repo-a/actions/runs/42");
  static final RunPrompt TOPIC = new RunPrompt(FAILED_RUN, PromptKind.RUN.defaultTemplate());

  @Test
  void describesTheRunAndHowToReadItsLogs() {
    String prompt = TOPIC.prompt();

    assertTrue(prompt.contains("example-org/repo-a"), prompt);
    assertTrue(prompt.contains("deploy"), prompt);
    assertTrue(prompt.contains("main"), prompt);
    assertTrue(prompt.contains("FAILED"), prompt);
    assertTrue(prompt.contains(FAILED_RUN.url()), prompt);
    assertTrue(prompt.contains("gh run view 42 -R example-org/repo-a"), prompt);
  }

  @Test
  void fillsEveryRunPlaceholder() {
    assertEquals(PromptKind.RUN.placeholders(), TOPIC.values().keySet());
  }

  @Test
  void allowsOnlyReadingRunsLinksToTheRunAndIsSavedWithItsRepo() {
    assertEquals(List.of("shell(gh run view:*)", "shell(gh run list:*)"), TOPIC.tools());
    assertEquals("repo-a · deploy", TOPIC.title());
    assertEquals("push on main", TOPIC.detail());
    assertEquals(FAILED_RUN.url(), TOPIC.url());
    assertEquals("github/example-org/repo-a", TOPIC.archive());
  }
}
