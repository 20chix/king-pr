package app.kingpr.github;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.kingpr.model.Check;
import app.kingpr.model.CheckStatus;
import app.kingpr.model.MergeState;
import app.kingpr.model.PullRequest;
import app.kingpr.model.ReviewDecision;
import app.kingpr.model.WorkflowRun;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class GhCliGitHubClientTest {

  private static final String REPO = "example-org/repo-a";
  private static final String FIELDS =
      "number,title,author,mergeStateStatus,reviewDecision,statusCheckRollup,createdAt,headRefName";
  private static final String RUN_FIELDS =
      "databaseId,workflowName,displayTitle,headBranch,event,status,conclusion,createdAt,url";
  private static final String RUN_URL = "https://github.com/example-org/repo-a/actions/runs/";
  private static final Instant OPENED = Instant.parse("2026-10-01T09:00:00Z");
  private static final PullRequest PULL_REQUEST = new PullRequest(
      REPO, 7, "title", "author", MergeState.BEHIND, ReviewDecision.NONE, List.of(), OPENED, "PROJ-7-bump");

  private final List<List<String>> commands = new ArrayList<>();

  private GhCliGitHubClient clientReturning(String output) {
    return new GhCliGitHubClient(command -> {
      commands.add(command);
      return output;
    });
  }

  @Test
  void discoversAllAccessibleRepositoriesWithoutAnOrganisation() {
    java.util.List<java.util.List<String>> calls = new java.util.ArrayList<>();
    var client = new GhCliGitHubClient(command -> { calls.add(command); return "team/b\npersonal/a\nteam/b\n"; });
    assertEquals(java.util.List.of("personal/a", "team/b"), client.organisationRepositories(""));
    assertEquals(java.util.List.of("gh", "api", "user/repos?per_page=100", "--paginate", "--jq", ".[] | select(.archived == false) | .full_name"), calls.getFirst());
  }

  @Test
  void listsOpenPullRequestsWithStateReviewAndChecks() {
    GhCliGitHubClient client = clientReturning("""
        [{"number":7,"title":"Bump deps","author":{"login":"dependabot"},
          "mergeStateStatus":"BEHIND","reviewDecision":"APPROVED","createdAt":"2026-10-01T09:00:00Z",
          "headRefName":"PROJ-7-bump",
          "statusCheckRollup":[
            {"__typename":"CheckRun","name":"build","status":"COMPLETED","conclusion":"FAILURE"},
            {"__typename":"CheckRun","name":"sonar","status":"IN_PROGRESS","conclusion":""},
            {"__typename":"StatusContext","context":"ci/legacy","state":"SUCCESS"}]}]
        """);

    assertEquals(List.of(new PullRequest(REPO, 7, "Bump deps", "dependabot", MergeState.BEHIND,
        ReviewDecision.APPROVED, List.of(
            new Check("build", CheckStatus.FAILED),
            new Check("sonar", CheckStatus.RUNNING),
            new Check("ci/legacy", CheckStatus.PASSED)), OPENED, "PROJ-7-bump")),
        client.openPullRequests(REPO));
    assertEquals(List.of(List.of("gh", "pr", "list", "-R", REPO, "--state", "open",
        "--limit", "1000", "--json", FIELDS)), commands);
  }

  @Test
  void usesGhostAuthorWhenAuthorIsMissing() {
    GhCliGitHubClient client = clientReturning("""
        [{"number":7,"title":"Orphan","author":null,"mergeStateStatus":"CLEAN",
          "reviewDecision":"","statusCheckRollup":[],"createdAt":"2026-10-01T09:00:00Z"}]
        """);

    assertEquals("ghost", client.openPullRequests(REPO).getFirst().author());
  }

  @Test
  void refreshesSinglePullRequest() {
    GhCliGitHubClient client = clientReturning("""
        {"number":7,"title":"title","author":{"login":"author"},"mergeStateStatus":"DIRTY",
         "reviewDecision":"REVIEW_REQUIRED","statusCheckRollup":[],"createdAt":"2026-10-01T09:00:00Z",
         "headRefName":"PROJ-7-bump"}
        """);

    assertEquals(new PullRequest(REPO, 7, "title", "author", MergeState.DIRTY,
        ReviewDecision.REVIEW_REQUIRED, List.of(), OPENED, "PROJ-7-bump"), client.refresh(PULL_REQUEST));
    assertEquals(List.of(List.of("gh", "pr", "view", "7", "-R", REPO, "--json", FIELDS)), commands);
  }

  @Test
  void listsActiveOrganisationRepositoriesSortedByNameInOneGraphQlQuery() {
    GhCliGitHubClient client = clientReturning("""
        example-org/repo-b
        example-org/repo-a
        """);

    assertEquals(List.of("example-org/repo-a", "example-org/repo-b"),
        client.organisationRepositories("example-org"));
    assertEquals(List.of("gh", "api", "graphql", "--paginate", "-F", "organisation=example-org", "-f"),
        commands.getFirst().subList(0, 7));
    assertTrue(commands.getFirst().get(7).contains("isArchived: false"));
  }

  @Test
  void rebasesPullRequestOntoItsBase() {
    clientReturning("").rebase(PULL_REQUEST);

    assertEquals(List.of(List.of("gh", "pr", "update-branch", "7", "--rebase", "-R", REPO)), commands);
  }

  @Test
  void squashMergesPullRequestAndDeletesBranch() {
    clientReturning("").merge(PULL_REQUEST);

    assertEquals(List.of(List.of("gh", "pr", "merge", "7", "--squash", "--delete-branch", "-R", REPO)),
        commands);
  }

  @Test
  void listsRecentWorkflowRuns() {
    GhCliGitHubClient client = clientReturning("""
        [{"databaseId":2,"workflowName":"deploy","displayTitle":"fix: thing","headBranch":"main",
          "event":"push","status":"completed","conclusion":"failure",
          "createdAt":"2026-10-29T15:10:57Z","url":"%s2"},
         {"databaseId":1,"workflowName":"validate","displayTitle":"feat: other","headBranch":"PROJ-1",
          "event":"pull_request","status":"completed","conclusion":"success",
          "createdAt":"2026-10-29T14:57:16Z","url":"%s1"}]
        """.formatted(RUN_URL, RUN_URL));

    assertEquals(List.of(
        new WorkflowRun(REPO, 2, "deploy", "fix: thing", "main", "push", CheckStatus.FAILED,
            Instant.parse("2026-10-29T15:10:57Z"), RUN_URL + 2),
        new WorkflowRun(REPO, 1, "validate", "feat: other", "PROJ-1", "pull_request", CheckStatus.PASSED,
            Instant.parse("2026-10-29T14:57:16Z"), RUN_URL + 1)),
        client.recentRuns(REPO));
    assertEquals(List.of(List.of("gh", "run", "list", "-R", REPO, "--limit", "30", "--json", RUN_FIELDS)),
        commands);
  }

  @Test
  void reportsUnfinishedRunsAsRunningOrQueued() {
    GhCliGitHubClient client = clientReturning("""
        [{"databaseId":3,"workflowName":"build","displayTitle":"wip","headBranch":"PROJ-2",
          "event":"pull_request","status":"in_progress","conclusion":"",
          "createdAt":"2026-10-29T16:00:00Z","url":"%s3"},
         {"databaseId":4,"workflowName":"deploy","displayTitle":"wip","headBranch":"main",
          "event":"push","status":"queued","conclusion":"",
          "createdAt":"2026-10-29T16:01:00Z","url":"%s4"}]
        """.formatted(RUN_URL, RUN_URL));

    assertEquals(List.of(CheckStatus.RUNNING, CheckStatus.PENDING),
        client.recentRuns(REPO).stream().map(WorkflowRun::result).toList());
  }

  @Test
  void listsRecentWorkflowRunsOfOneBranch() {
    clientReturning("[]").recentRuns(REPO, "main");

    assertEquals(List.of(List.of("gh", "run", "list", "-R", REPO, "--limit", "30", "--json", RUN_FIELDS,
        "--branch", "main")), commands);
  }

  @Test
  void returnsTheLatestWorkflowRunOfOneBranch() {
    GhCliGitHubClient client = clientReturning("""
        [{"databaseId":5,"workflowName":"deploy","displayTitle":"release","headBranch":"main",
          "event":"push","status":"completed","conclusion":"failure",
          "createdAt":"2026-10-29T16:00:00Z","url":"%s5"}]""".formatted(RUN_URL));

    assertEquals(Optional.of(new WorkflowRun(REPO, 5, "deploy", "release", "main", "push", CheckStatus.FAILED,
            Instant.parse("2026-10-29T16:00:00Z"), RUN_URL + 5)),
        client.latestRun(REPO, "main"));
    assertEquals(List.of(List.of("gh", "run", "list", "-R", REPO, "--limit", "1", "--json", RUN_FIELDS,
        "--branch", "main")), commands);
  }

  @Test
  void returnsNoLatestRunWhenTheBranchHasNone() {
    assertEquals(Optional.empty(), clientReturning("[]").latestRun(REPO, "main"));
  }
}
