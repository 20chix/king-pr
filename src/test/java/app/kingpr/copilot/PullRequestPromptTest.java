package app.kingpr.copilot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.kingpr.model.Check;
import app.kingpr.model.CheckStatus;
import app.kingpr.model.MergeState;
import app.kingpr.model.PullRequest;
import app.kingpr.model.ReviewDecision;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class PullRequestPromptTest {

  private static final PullRequest PULL_REQUEST = new PullRequest("example-org/repo-a", 7, "feat: pods", "hadi",
      MergeState.BLOCKED, ReviewDecision.REVIEW_REQUIRED, List.of(new Check("build", CheckStatus.FAILED)),
      Instant.EPOCH, "feature/pods");
  private static final PullRequestPrompt TOPIC =
      new PullRequestPrompt(PULL_REQUEST, PromptKind.PULL_REQUEST.defaultTemplate());

  @Test
  void describesThePullRequestItsChecksAndHowToReadIt() {
    String prompt = TOPIC.prompt();

    assertTrue(prompt.contains("example-org/repo-a"), prompt);
    assertTrue(prompt.contains("#7"), prompt);
    assertTrue(prompt.contains("feat: pods"), prompt);
    assertTrue(prompt.contains("feature/pods"), prompt);
    assertTrue(prompt.contains("BLOCKED"), prompt);
    assertTrue(prompt.contains("build"), prompt);
    assertTrue(prompt.contains("gh pr view 7 -R example-org/repo-a"), prompt);
  }

  @Test
  void fillsEveryPullRequestPlaceholder() {
    assertEquals(PromptKind.PULL_REQUEST.placeholders(), TOPIC.values().keySet());
  }

  @Test
  void allowsOnlyReadingThePullRequestAndItsRunsAndIsSavedWithItsRepo() {
    assertEquals(List.of("shell(gh pr view:*)", "shell(gh pr diff:*)", "shell(gh pr checks:*)",
        "shell(gh run view:*)", "shell(gh run list:*)"), TOPIC.tools());
    assertEquals("repo-a · #7", TOPIC.title());
    assertEquals("feat: pods", TOPIC.detail());
    assertEquals(PULL_REQUEST.url(), TOPIC.url());
    assertEquals("github/example-org/repo-a", TOPIC.archive());
  }
}
