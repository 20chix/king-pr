package app.kingpr.copilot;

import app.kingpr.model.WorkflowRun;
import java.util.List;
import java.util.Map;

/** Asks Copilot what happened in a workflow run, letting it read the run with {@code gh}. */
public record RunPrompt(WorkflowRun run, PromptTemplate template) implements TemplatedTopic {

  private static final List<String> TOOLS = List.of("shell(gh run view:*)", "shell(gh run list:*)");
  private static final String TITLE = "%s · %s";
  private static final String DETAIL = "%s on %s";

  @Override
  public Map<String, String> values() {
    return Map.of(Placeholder.REPO, run.repo(), Placeholder.RUN_ID, String.valueOf(run.id()),
        Placeholder.WORKFLOW, run.workflow(), Placeholder.TITLE, run.title(), Placeholder.BRANCH, run.branch(),
        Placeholder.EVENT, run.event(), Placeholder.RESULT, String.valueOf(run.result()), Placeholder.URL, run.url());
  }

  @Override
  public List<String> tools() {
    return TOOLS;
  }

  @Override
  public String title() {
    return TITLE.formatted(run.repoName(), run.workflow());
  }

  @Override
  public String detail() {
    return DETAIL.formatted(run.event(), run.branch());
  }

  @Override
  public String url() {
    return run.url();
  }

  @Override
  public String archive() {
    return GitHubArchive.of(run.repo());
  }
}
