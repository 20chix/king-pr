package app.kingpr.service;

import app.kingpr.github.CommandException;
import app.kingpr.github.GitHubClient;
import app.kingpr.model.MergeState;
import app.kingpr.model.PullRequest;
import app.kingpr.model.ReviewDecision;
import app.kingpr.model.WorkflowRun;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** In-memory GitHub client that records rebases and merges. */
class FakeGitHubClient implements GitHubClient {

  private final Map<String, Map<Integer, PullRequest>> listedByRepo = new LinkedHashMap<>();
  private final Map<Integer, Deque<MergeState>> statesByNumber = new HashMap<>();
  final List<PullRequest> rebased = new ArrayList<>();
  final List<PullRequest> merged = new ArrayList<>();
  final Set<Integer> failing = new HashSet<>();
  final Set<Integer> failingStateLookups = new HashSet<>();

  /** Registers an open PR, listed as UNKNOWN, returning the given states on successive refreshes. */
  Listed addPullRequest(String repo, int number, MergeState... states) {
    PullRequest pullRequest = new PullRequest(
        repo, number, "title " + number, "author", MergeState.UNKNOWN, ReviewDecision.NONE, List.of(), Instant.EPOCH, "branch");
    listedByRepo.computeIfAbsent(repo, key -> new LinkedHashMap<>()).put(number, pullRequest);
    statesByNumber.put(number, new ArrayDeque<>(List.of(states)));
    return new Listed(pullRequest);
  }

  /** Replaces the states returned on successive refreshes of a PR. */
  void addStates(int number, MergeState... states) {
    statesByNumber.put(number, new ArrayDeque<>(List.of(states)));
  }

  /** A registered PR whose listed state can be overridden. */
  final class Listed {
    private final PullRequest pullRequest;

    private Listed(PullRequest pullRequest) {
      this.pullRequest = pullRequest;
    }

    /** Makes the list call report the given state. */
    void listedAs(MergeState state) {
      listedByRepo.get(pullRequest.repo()).put(pullRequest.number(), pullRequest.withState(state));
    }

    /** Returns the PR as the UI would hold it in the given state. */
    PullRequest withState(MergeState state) {
      return pullRequest.withState(state);
    }
  }

  @Override
  public List<String> organisationRepositories(String organisation) {
    return List.copyOf(listedByRepo.keySet());
  }

  @Override
  public List<PullRequest> openPullRequests(String repo) {
    return List.copyOf(listedByRepo.getOrDefault(repo, Map.of()).values());
  }

  @Override
  public PullRequest refresh(PullRequest pullRequest) {
    if (failingStateLookups.contains(pullRequest.number())) {
      throw new CommandException("state unavailable " + pullRequest.number());
    }
    Deque<MergeState> states = statesByNumber.get(pullRequest.number());
    return pullRequest.withState(states.size() > 1 ? states.poll() : states.peek());
  }

  @Override
  public List<WorkflowRun> recentRuns(String repo) {
    return List.of();
  }

  @Override
  public List<WorkflowRun> recentRuns(String repo, String branch) {
    return List.of();
  }

  @Override
  public Optional<WorkflowRun> latestRun(String repo, String branch) {
    return Optional.empty();
  }

  @Override
  public void rebase(PullRequest pullRequest) {
    failIfConfigured(pullRequest);
    rebased.add(pullRequest);
  }

  @Override
  public void merge(PullRequest pullRequest) {
    failIfConfigured(pullRequest);
    merged.add(pullRequest);
  }

  private void failIfConfigured(PullRequest pullRequest) {
    if (failing.contains(pullRequest.number())) {
      throw new CommandException("boom " + pullRequest.number());
    }
  }
}
