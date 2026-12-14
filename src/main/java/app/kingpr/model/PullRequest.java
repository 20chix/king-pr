package app.kingpr.model;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** An open pull request with its merge state, review decision and CI checks. */
public record PullRequest(String repo, int number, String title, String author, MergeState state,
    ReviewDecision review, List<Check> checks, Instant opened, String branch) implements RepositoryRef {

  private static final String NO_CHECKS = "No checks";
  private static final String COUNT_FORMAT = "%d %s";
  private static final String NAMES_FORMAT = "%s (%s)";
  private static final String SEPARATOR = ", ";
  private static final String DEPENDABOT = "app/dependabot";

  /** Copies the checks so the record stays immutable. */
  public PullRequest {
    checks = List.copyOf(checks);
  }

  /** Returns the pull request's page on GitHub. */
  public String url() {
    return repoUrl() + "/pull/" + number;
  }

  /** Returns a copy with the given merge state. */
  public PullRequest withState(MergeState newState) {
    return new PullRequest(repo, number, title, author, newState, review, checks, opened, branch);
  }

  /** Returns true when this is the same pull request as the other, regardless of state. */
  public boolean sameAs(PullRequest other) {
    return repo.equals(other.repo) && number == other.number;
  }

  /** Returns true when Dependabot opened the pull request. */
  public boolean fromDependabot() {
    return DEPENDABOT.equals(author);
  }

  /** Returns true when any CI check failed. */
  public boolean failing() {
    return checks.stream().anyMatch(check -> check.status() == CheckStatus.FAILED);
  }

  /** Returns true when at least one check passed and every other check passed or was skipped. */
  public boolean passing() {
    return checks.stream().anyMatch(check -> check.status() == CheckStatus.PASSED)
        && checks.stream().allMatch(check -> check.status() == CheckStatus.PASSED
            || check.status() == CheckStatus.SKIPPED);
  }

  /** Summarises checks by outcome, naming the failed ones. */
  public String checksSummary() {
    if (checks.isEmpty()) {
      return NO_CHECKS;
    }
    return Arrays.stream(CheckStatus.values())
        .map(this::describe)
        .filter(description -> !description.isEmpty())
        .collect(Collectors.joining(SEPARATOR));
  }

  private String describe(CheckStatus status) {
    List<String> names = checks.stream()
        .filter(check -> check.status() == status)
        .map(Check::name)
        .toList();
    if (names.isEmpty()) {
      return "";
    }
    String count = COUNT_FORMAT.formatted(names.size(), status.label());
    return status == CheckStatus.FAILED
        ? NAMES_FORMAT.formatted(count, String.join(SEPARATOR, names))
        : count;
  }
}
