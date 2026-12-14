package app.kingpr.model;

import java.util.Arrays;
import java.util.Locale;

/** GitHub's computed merge state of a pull request. */
public enum MergeState {
  CLEAN,
  BEHIND,
  BLOCKED,
  DIRTY,
  UNSTABLE,
  DRAFT,
  HAS_HOOKS,
  UNKNOWN;

  /** Maps GitHub's {@code mergeable_state} value, defaulting to {@link #UNKNOWN}. */
  public static MergeState fromGitHub(String value) {
    if (value == null) {
      return UNKNOWN;
    }
    String normalised = value.strip().toUpperCase(Locale.ROOT);
    return Arrays.stream(values())
        .filter(state -> state.name().equals(normalised))
        .findFirst()
        .orElse(UNKNOWN);
  }
}
