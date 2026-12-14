package app.kingpr.copilot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.kingpr.model.RepositorySummary;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class RepositoryPromptTest {

  private static final RepositoryPrompt TOPIC = new RepositoryPrompt(RepositorySummary.empty("example-org/repo-a"),
      Optional.of(RunPromptTest.FAILED_RUN), PromptKind.REPOSITORY.defaultTemplate());

  @Test
  void describesTheRepositoryItsPullRequestsAndLatestMainRun() {
    String prompt = TOPIC.prompt();

    assertTrue(prompt.contains("example-org/repo-a"), prompt);
    assertTrue(prompt.contains("deploy FAILED"), prompt);
    assertTrue(prompt.contains("gh pr list -R example-org/repo-a"), prompt);
  }

  @Test
  void saysSoWhenMainHasNoRuns() {
    String prompt = new RepositoryPrompt(RepositorySummary.empty("example-org/repo-a"), Optional.empty(),
        PromptKind.REPOSITORY.defaultTemplate()).prompt();

    assertTrue(prompt.contains("(none)"), prompt);
  }

  @Test
  void fillsEveryRepositoryPlaceholder() {
    assertEquals(PromptKind.REPOSITORY.placeholders(), TOPIC.values().keySet());
  }

  @Test
  void allowsOnlyReadingPullRequestsAndRunsAndIsSavedWithItsRepo() {
    assertEquals(List.of("shell(gh pr list:*)", "shell(gh pr view:*)", "shell(gh pr checks:*)",
        "shell(gh run list:*)", "shell(gh run view:*)"), TOPIC.tools());
    assertEquals("repo-a", TOPIC.title());
    assertEquals("https://github.com/example-org/repo-a", TOPIC.url());
    assertEquals("github/example-org/repo-a", TOPIC.archive());
  }
}
