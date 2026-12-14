package app.kingpr.github;

import app.kingpr.model.PullRequest;
import app.kingpr.model.WorkflowRun;
import java.util.List;
import java.util.Optional;

/** Operations on GitHub pull requests. */
public interface GitHubClient {

  /** Lists the organisation's non-archived repositories as {@code owner/repo}, sorted. */
  List<String> organisationRepositories(String organisation);

  /** Lists open pull requests of a repository with state, review and checks. */
  List<PullRequest> openPullRequests(String repo);

  /** Fetches the current state, review and checks of a pull request. */
  PullRequest refresh(PullRequest pullRequest);

  /** Lists the repository's most recent workflow runs, newest first. */
  List<WorkflowRun> recentRuns(String repo);

  /** Lists the most recent workflow runs of one branch, newest first. */
  List<WorkflowRun> recentRuns(String repo, String branch);

  /** Returns the branch's most recent workflow run, if any. */
  Optional<WorkflowRun> latestRun(String repo, String branch);

  /** Rebases a pull request branch onto its base branch. */
  void rebase(PullRequest pullRequest);

  /** Merges a pull request. */
  void merge(PullRequest pullRequest);
}
