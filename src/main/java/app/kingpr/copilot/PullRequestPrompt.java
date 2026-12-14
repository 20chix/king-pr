package app.kingpr.copilot;

import app.kingpr.model.PullRequest;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Asks Copilot what is happening with a pull request, letting it read the PR and its runs with {@code gh}. */
public record PullRequestPrompt(PullRequest pullRequest, PromptTemplate template) implements TemplatedTopic {

  private static final List<String> TOOLS = List.of("shell(gh pr view:*)", "shell(gh pr diff:*)",
      "shell(gh pr checks:*)", "shell(gh run view:*)", "shell(gh run list:*)");
  private static final String TITLE = "%s · #%d";
  private static final String CHECK = "%s %s";
  private static final String CHECK_SEPARATOR = ", ";
  private static final String NONE = "(none)";

  @Override
  public Map<String, String> values() {
    String checks = pullRequest.checks().stream().map(check -> CHECK.formatted(check.name(), check.status()))
        .collect(Collectors.joining(CHECK_SEPARATOR));
    return Map.of(Placeholder.REPO, pullRequest.repo(), Placeholder.NUMBER, String.valueOf(pullRequest.number()),
        Placeholder.TITLE, pullRequest.title(), Placeholder.AUTHOR, pullRequest.author(),
        Placeholder.BRANCH, String.valueOf(pullRequest.branch()), Placeholder.STATE, String.valueOf(pullRequest.state()),
        Placeholder.REVIEW, String.valueOf(pullRequest.review()), Placeholder.CHECKS, checks.isEmpty() ? NONE : checks,
        Placeholder.URL, pullRequest.url());
  }

  @Override
  public List<String> tools() {
    return TOOLS;
  }

  @Override
  public String title() {
    return TITLE.formatted(pullRequest.repoName(), pullRequest.number());
  }

  @Override
  public String detail() {
    return pullRequest.title();
  }

  @Override
  public String url() {
    return pullRequest.url();
  }

  @Override
  public String archive() {
    return GitHubArchive.of(pullRequest.repo());
  }
}
