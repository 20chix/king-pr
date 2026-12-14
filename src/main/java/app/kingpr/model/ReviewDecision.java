package app.kingpr.model;

import java.util.Arrays;

/** GitHub's aggregated review decision of a pull request. */
public enum ReviewDecision {
  APPROVED,
  CHANGES_REQUESTED,
  REVIEW_REQUIRED,
  NONE;

  /** Maps GitHub's {@code reviewDecision}, defaulting to {@link #NONE}. */
  public static ReviewDecision fromGitHub(String value) {
    return Arrays.stream(values())
        .filter(decision -> decision.name().equals(value))
        .findFirst()
        .orElse(NONE);
  }
}
