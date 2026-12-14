package app.kingpr.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class PullRequestTest {

  private static final String REPO = "example-org/api-service";

  @Test
  void repoNameDropsTheOwner() {
    assertEquals("api-service", withChecks(List.of()).repoName());
  }

  @Test
  void linksToThePullRequestOnGitHub() {
    assertEquals("https://github.com/example-org/api-service/pull/106",
        withChecks(List.of()).url());
  }

  @Test
  void summarisesChecksNamingTheFailedOnes() {
    PullRequest pullRequest = withChecks(List.of(
        new Check("build", CheckStatus.PASSED),
        new Check("sonar", CheckStatus.PASSED),
        new Check("lint", CheckStatus.FAILED),
        new Check("deploy", CheckStatus.PENDING)));

    assertEquals("2 passed, 1 failed (lint), 1 pending", pullRequest.checksSummary());
  }

  @Test
  void summarisesNoChecks() {
    assertEquals("No checks", withChecks(List.of()).checksSummary());
  }

  @Test
  void isFailingWhenAnyCheckFailed() {
    assertTrue(withChecks(List.of(
        new Check("build", CheckStatus.PASSED), new Check("lint", CheckStatus.FAILED))).failing());
  }

  @Test
  void isNotFailingWhenNoCheckFailed() {
    assertFalse(withChecks(List.of(
        new Check("build", CheckStatus.PASSED), new Check("deploy", CheckStatus.RUNNING))).failing());
  }

  @Test
  void isPassingWhenEveryCheckPassedOrWasSkipped() {
    assertTrue(withChecks(List.of(
        new Check("build", CheckStatus.PASSED), new Check("deploy", CheckStatus.SKIPPED))).passing());
  }

  @Test
  void isNotPassingWhileAnyCheckIsUnfinishedOrNoneRan() {
    assertFalse(withChecks(List.of(
        new Check("build", CheckStatus.PASSED), new Check("sonar", CheckStatus.RUNNING))).passing());
    assertFalse(withChecks(List.of(new Check("deploy", CheckStatus.SKIPPED))).passing());
    assertFalse(withChecks(List.of()).passing());
  }

  @Test
  void recognisesDependabotAsAuthor() {
    assertTrue(byAuthor("app/dependabot").fromDependabot());
    assertFalse(byAuthor("hadi").fromDependabot());
  }

  private static PullRequest byAuthor(String author) {
    return new PullRequest(REPO, 1, "t", author, MergeState.CLEAN, ReviewDecision.NONE, List.of(), Instant.EPOCH, "branch");
  }

  private static PullRequest withChecks(List<Check> checks) {
    return new PullRequest(REPO, 106, "t", "a", MergeState.CLEAN, ReviewDecision.APPROVED, checks, Instant.EPOCH, "branch");
  }
}
