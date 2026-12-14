package app.kingpr.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import app.kingpr.model.MergeState;
import app.kingpr.model.PullRequest;
import app.kingpr.model.ReviewDecision;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PrServiceTest {

  private static final String REPO_A = "example-org/repo-a";
  private static final String REPO_B = "example-org/repo-b";
  private static final int MAX_ATTEMPTS = 3;

  private FakeGitHubClient client;
  private PrService service;

  @BeforeEach
  void setUp() {
    client = new FakeGitHubClient();
    service = new PrService(client, Runnable::run, MAX_ATTEMPTS, Duration.ZERO);
  }

  @Test
  void listsOpenPullRequestsAcrossAllRepositoriesWithTheirMergeState() {
    client.addPullRequest(REPO_A, 1, MergeState.CLEAN);
    client.addPullRequest(REPO_B, 2, MergeState.BEHIND);

    List<PullRequest> pullRequests = service.openPullRequests(List.of(REPO_A, REPO_B));

    assertEquals(List.of(
        pullRequest(REPO_A, 1, MergeState.CLEAN),
        pullRequest(REPO_B, 2, MergeState.BEHIND)), pullRequests);
  }

  @Test
  void notifiesEachRepositoryOnceLoadedIncludingThoseWithoutPullRequests() {
    client.addPullRequest(REPO_A, 1, MergeState.CLEAN);
    Map<String, List<PullRequest>> notified = new LinkedHashMap<>();

    service.openPullRequests(List.of(REPO_A, REPO_B), notified::put);

    assertEquals(Map.of(
        REPO_A, List.of(pullRequest(REPO_A, 1, MergeState.CLEAN)),
        REPO_B, List.of()), notified);
  }

  @Test
  void retriesUnknownMergeStateUntilGitHubHasComputedIt() {
    client.addPullRequest(REPO_A, 1, MergeState.UNKNOWN, MergeState.UNKNOWN, MergeState.CLEAN);

    List<PullRequest> pullRequests = service.openPullRequests(List.of(REPO_A));

    assertEquals(MergeState.CLEAN, pullRequests.getFirst().state());
  }

  @Test
  void leavesMergeStateUnknownAfterMaxAttempts() {
    client.addPullRequest(REPO_A, 1,
        MergeState.UNKNOWN, MergeState.UNKNOWN, MergeState.UNKNOWN, MergeState.CLEAN);

    List<PullRequest> pullRequests = service.openPullRequests(List.of(REPO_A));

    assertEquals(MergeState.UNKNOWN, pullRequests.getFirst().state());
  }

  @Test
  void listsPullRequestStateWithoutRefreshingWhenAlreadyKnown() {
    client.addPullRequest(REPO_A, 1, MergeState.UNKNOWN).listedAs(MergeState.CLEAN);

    assertEquals(MergeState.CLEAN, service.openPullRequests(List.of(REPO_A)).getFirst().state());
  }

  @Test
  void rebasesPullRequestThatIsBehindAndReturnsItsRefreshedState() {
    PullRequest behind = loaded(1, MergeState.BEHIND);
    client.addStates(1, MergeState.BEHIND, MergeState.UNKNOWN, MergeState.CLEAN);

    PullRequest refreshed = service.rebase(behind);

    assertEquals(List.of(behind), client.rebased);
    assertEquals(MergeState.CLEAN, refreshed.state());
  }

  @Test
  void skipsRebaseWhenPullRequestIsNoLongerBehind() {
    PullRequest stale = loaded(1, MergeState.BEHIND);
    client.addStates(1, MergeState.CLEAN);

    PullRequest refreshed = service.rebase(stale);

    assertEquals(List.of(), client.rebased);
    assertEquals(MergeState.CLEAN, refreshed.state());
  }

  @Test
  void mergesOnlyCleanPullRequests() {
    PullRequest clean = loaded(1, MergeState.CLEAN);
    PullRequest blocked = loaded(2, MergeState.BLOCKED);
    PullRequest dirty = loaded(3, MergeState.DIRTY);

    ActionResult result = service.merge(List.of(clean, blocked, dirty));

    assertEquals(List.of(clean), result.succeeded());
    assertEquals(List.of(clean), client.merged);
  }

  @Test
  void skipsPullRequestWhoseStateChangedSinceItWasLoaded() {
    PullRequest stale = client.addPullRequest(REPO_A, 1, MergeState.BEHIND).withState(MergeState.CLEAN);

    ActionResult result = service.merge(List.of(stale));

    assertEquals(List.of(), result.succeeded());
    assertEquals(List.of(), client.merged);
  }

  @Test
  void continuesBatchAndReportsFailureWhenOnePullRequestFails() {
    PullRequest failing = loaded(1, MergeState.CLEAN);
    PullRequest healthy = loaded(2, MergeState.CLEAN);
    client.failing.add(1);

    ActionResult result = service.merge(List.of(failing, healthy));

    assertEquals(List.of(healthy), result.succeeded());
    assertEquals(Map.of(failing, "boom 1"), result.failures());
  }

  @Test
  void continuesBatchAndReportsFailureWhenStateRecheckFails() {
    PullRequest unreachable = loaded(1, MergeState.CLEAN);
    PullRequest healthy = loaded(2, MergeState.CLEAN);
    client.failingStateLookups.add(1);

    ActionResult result = service.merge(List.of(unreachable, healthy));

    assertEquals(List.of(healthy), result.succeeded());
    assertEquals(Map.of(unreachable, "state unavailable 1"), result.failures());
  }

  private static PullRequest pullRequest(String repo, int number, MergeState state) {
    return new PullRequest(repo, number, "title " + number, "author", state, ReviewDecision.NONE, List.of(), Instant.EPOCH, "branch");
  }

  private PullRequest loaded(int number, MergeState state) {
    return client.addPullRequest(REPO_A, number, state).withState(state);
  }
}
