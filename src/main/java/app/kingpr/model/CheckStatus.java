package app.kingpr.model;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

/** Outcome of a CI check run or commit status. */
public enum CheckStatus {
  PASSED("SUCCESS", "NEUTRAL"),
  FAILED("FAILURE", "ERROR", "TIMED_OUT", "ACTION_REQUIRED", "STARTUP_FAILURE"),
  CANCELLED("CANCELLED"),
  RUNNING("IN_PROGRESS"),
  PENDING,
  SKIPPED("SKIPPED", "STALE");

  private final Set<String> gitHubValues;

  CheckStatus(String... gitHubValues) {
    this.gitHubValues = Set.of(gitHubValues);
  }

  /** Maps a check conclusion or status state, defaulting to {@link #PENDING}. */
  public static CheckStatus fromGitHub(String value) {
    return Arrays.stream(values())
        .filter(status -> value != null && status.gitHubValues.contains(value.toUpperCase(Locale.ROOT)))
        .findFirst()
        .orElse(PENDING);
  }

  /** Returns true while the check or run has not finished. */
  public boolean active() {
    return this == RUNNING || this == PENDING;
  }

  /** Returns the lower-case label shown to users. */
  public String label() {
    return name().toLowerCase(Locale.ROOT);
  }
}
