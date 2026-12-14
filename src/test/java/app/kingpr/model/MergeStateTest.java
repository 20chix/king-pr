package app.kingpr.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MergeStateTest {

  @Test
  void mapsGitHubMergeableStateIgnoringCase() {
    assertEquals(MergeState.BEHIND, MergeState.fromGitHub("behind"));
  }

  @Test
  void mapsHasHooksAsItsOwnState() {
    assertEquals(MergeState.HAS_HOOKS, MergeState.fromGitHub("has_hooks"));
  }

  @Test
  void mapsUnrecognisedOrMissingStateToUnknown() {
    assertEquals(MergeState.UNKNOWN, MergeState.fromGitHub("something_new"));
    assertEquals(MergeState.UNKNOWN, MergeState.fromGitHub(null));
  }
}
