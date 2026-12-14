package app.kingpr.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class RepositorySummaryTest {

  private static final String REPO = "example-org/api-service";

  @Test
  void namesAndLinksTheRepositoryWithoutItsOwner() {
    RepositorySummary summary = RepositorySummary.empty("example-org/repo-a");

    assertEquals("repo-a", summary.repoName());
    assertEquals("https://github.com/example-org/repo-a", summary.repoUrl());
  }

  @Test
  void countsOpenPullRequestsByState() {
    RepositorySummary summary = RepositorySummary.empty(REPO)
        .add(pullRequest(1, MergeState.CLEAN))
        .add(pullRequest(2, MergeState.BEHIND))
        .add(pullRequest(3, MergeState.CLEAN));

    assertEquals(3, summary.open());
    assertEquals(2, summary.count(MergeState.CLEAN));
    assertEquals(1, summary.count(MergeState.BEHIND));
    assertEquals(0, summary.count(MergeState.DIRTY));
  }

  @Test
  void countsPullRequestsOpenedByDependabot() {
    RepositorySummary summary = RepositorySummary.empty(REPO)
        .add(pullRequest(1, MergeState.CLEAN, "app/dependabot"))
        .add(pullRequest(2, MergeState.BEHIND, "hadi"))
        .add(pullRequest(3, MergeState.DIRTY, "app/dependabot"));

    assertEquals(2, summary.dependabot());
    assertEquals(3, summary.open());
  }

  @Test
  void repoNameDropsTheOwner() {
    assertEquals("api-service", RepositorySummary.empty(REPO).repoName());
  }

  private static PullRequest pullRequest(int number, MergeState state, String author) {
    return new PullRequest(REPO, number, "title", author, state, ReviewDecision.NONE, List.of(), Instant.EPOCH, "branch");
  }

  private static PullRequest pullRequest(int number, MergeState state) {
    return new PullRequest(REPO, number, "title", "author", state, ReviewDecision.NONE, List.of(), Instant.EPOCH, "branch");
  }
}
