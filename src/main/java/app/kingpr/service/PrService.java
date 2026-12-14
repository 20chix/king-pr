package app.kingpr.service;

import app.kingpr.github.CommandException;
import app.kingpr.github.GitHubClient;
import app.kingpr.model.MergeState;
import app.kingpr.model.PullRequest;
import app.kingpr.model.WorkflowRun;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Lists, rebases and merges pull requests across repositories. */
public class PrService {

  private final GitHubClient client;
  private final Executor executor;
  private final int maxAttempts;
  private final Duration retryDelay;

  /** Creates the service, loading repositories on the executor and retrying unknown states. */
  public PrService(GitHubClient client, Executor executor, int maxAttempts, Duration retryDelay) {
    this.client = client;
    this.executor = executor;
    this.maxAttempts = maxAttempts;
    this.retryDelay = retryDelay;
  }

  /** Lists the organisation's non-archived repositories. */
  public List<String> organisationRepositories(String organisation) {
    return client.organisationRepositories(organisation);
  }

  /** Lists the repository's most recent workflow runs. */
  public List<WorkflowRun> recentRuns(String repo) {
    return client.recentRuns(repo);
  }

  /** Lists the repository's most recent workflow runs of one branch. */
  public List<WorkflowRun> recentRuns(String repo, String branch) {
    return client.recentRuns(repo, branch);
  }

  /** Returns the branch's most recent workflow run, if any. */
  public Optional<WorkflowRun> latestRun(String repo, String branch) {
    return client.latestRun(repo, branch);
  }

  /** Lists open pull requests of all repositories, resolving unknown merge states. */
  public List<PullRequest> openPullRequests(List<String> repos) {
    return openPullRequests(repos, (repo, loaded) -> { });
  }

  /** Lists open pull requests, notifying each repository's list as soon as it is loaded. */
  public List<PullRequest> openPullRequests(
      List<String> repos, BiConsumer<String, List<PullRequest>> onLoaded) {
    List<CompletableFuture<List<PullRequest>>> loads = repos.stream()
        .map(repo -> CompletableFuture.supplyAsync(() -> load(repo, onLoaded), executor))
        .toList();
    CompletableFuture.allOf(loads.toArray(CompletableFuture[]::new)).exceptionally(failure -> null).join();
    return loads.stream().flatMap(load -> load.join().stream()).toList();
  }

  private List<PullRequest> load(String repo, BiConsumer<String, List<PullRequest>> onLoaded) {
    List<PullRequest> loaded = client.openPullRequests(repo).stream()
        .map(pullRequest -> pullRequest.state() == MergeState.UNKNOWN ? resolve(pullRequest) : pullRequest)
        .toList();
    onLoaded.accept(repo, loaded);
    return loaded;
  }

  /** Rebases the pull request if still behind and returns its refreshed state. */
  public PullRequest rebase(PullRequest pullRequest) {
    PullRequest current = resolve(pullRequest);
    if (current.state() != MergeState.BEHIND) {
      return current;
    }
    client.rebase(current);
    return resolve(current);
  }

  /** Merges the pull requests that are still clean. */
  public ActionResult merge(List<PullRequest> pullRequests) {
    return apply(pullRequests, MergeState.CLEAN, client::merge);
  }

  private ActionResult apply(
      List<PullRequest> pullRequests, MergeState required, Consumer<PullRequest> action) {
    List<PullRequest> succeeded = new ArrayList<>();
    Map<PullRequest, String> failures = new LinkedHashMap<>();
    pullRequests.stream()
        .filter(pullRequest -> pullRequest.state() == required)
        .forEach(pullRequest -> {
          try {
            if (resolve(pullRequest).state() == required) {
              action.accept(pullRequest);
              succeeded.add(pullRequest);
            }
          } catch (CommandException e) {
            failures.put(pullRequest, Objects.requireNonNullElse(e.getMessage(), e.toString()));
          }
        });
    return new ActionResult(List.copyOf(succeeded), Map.copyOf(failures));
  }

  private PullRequest resolve(PullRequest pullRequest) {
    PullRequest current = client.refresh(pullRequest);
    for (int attempt = 1; current.state() == MergeState.UNKNOWN && attempt < maxAttempts; attempt++) {
      pause();
      current = client.refresh(pullRequest);
    }
    return current;
  }

  private void pause() {
    try {
      Thread.sleep(retryDelay);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while waiting for merge state", e);
    }
  }
}
