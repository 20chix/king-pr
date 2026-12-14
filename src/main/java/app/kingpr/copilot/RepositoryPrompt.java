package app.kingpr.copilot;

import app.kingpr.model.MergeState;
import app.kingpr.model.RepositorySummary;
import app.kingpr.model.WorkflowRun;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Asks Copilot what is happening in a repository, letting it read its PRs and runs with {@code gh}. */
public record RepositoryPrompt(RepositorySummary summary, Optional<WorkflowRun> latestMainRun, PromptTemplate template)
    implements TemplatedTopic {

  private static final List<String> TOOLS = List.of("shell(gh pr list:*)", "shell(gh pr view:*)",
      "shell(gh pr checks:*)", "shell(gh run list:*)", "shell(gh run view:*)");
  private static final String RUN = "%s %s (%s)";
  private static final String NONE = "(none)";
  private static final String NO_DETAIL = "";

  @Override
  public Map<String, String> values() {
    return Map.of(Placeholder.REPO, summary.repo(), Placeholder.URL, url(),
        Placeholder.OPEN_PULL_REQUESTS, String.valueOf(summary.open()),
        Placeholder.READY_TO_MERGE, count(MergeState.CLEAN), Placeholder.BEHIND, count(MergeState.BEHIND),
        Placeholder.BLOCKED, count(MergeState.BLOCKED), Placeholder.CONFLICTS, count(MergeState.DIRTY),
        Placeholder.DEPENDABOT, String.valueOf(summary.dependabot()),
        Placeholder.LATEST_MAIN_RUN, latestMainRun.map(run -> RUN.formatted(run.workflow(), run.result(), run.url()))
            .orElse(NONE));
  }

  private String count(MergeState state) {
    return String.valueOf(summary.count(state));
  }

  @Override
  public List<String> tools() {
    return TOOLS;
  }

  @Override
  public String title() {
    return summary.repoName();
  }

  @Override
  public String detail() {
    return NO_DETAIL;
  }

  @Override
  public String url() {
    return summary.repoUrl();
  }

  @Override
  public String archive() {
    return GitHubArchive.of(summary.repo());
  }
}
