package app.kingpr.model;

import java.util.EnumMap;
import java.util.Map;

/** Count of a repository's open pull requests by merge state, and how many Dependabot opened. */
public record RepositorySummary(String repo, Map<MergeState, Integer> countsByState, int dependabot)
    implements RepositoryRef {

  private static final int NONE = 0;
  private static final int ONE = 1;

  /** Creates the summary, copying the counts. */
  public RepositorySummary {
    countsByState = Map.copyOf(countsByState);
  }

  /** Returns a summary with no open pull requests. */
  public static RepositorySummary empty(String repo) {
    return new RepositorySummary(repo, Map.of(), NONE);
  }

  /** Returns a copy that also counts the given pull request. */
  public RepositorySummary add(PullRequest pullRequest) {
    Map<MergeState, Integer> counts = new EnumMap<>(MergeState.class);
    counts.putAll(countsByState);
    counts.merge(pullRequest.state(), ONE, Integer::sum);
    return new RepositorySummary(repo, counts, dependabot + (pullRequest.fromDependabot() ? ONE : NONE));
  }

  /** Returns the number of open pull requests in the given state. */
  public int count(MergeState state) {
    return countsByState.getOrDefault(state, NONE);
  }

  /** Returns the total number of open pull requests. */
  public int open() {
    return countsByState.values().stream().mapToInt(Integer::intValue).sum();
  }
}
