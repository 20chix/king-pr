package app.kingpr.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CheckStatusTest {

  @Test
  void mapsCheckRunConclusionsAndStatusContextStates() {
    assertEquals(CheckStatus.PASSED, CheckStatus.fromGitHub("SUCCESS"));
    assertEquals(CheckStatus.PASSED, CheckStatus.fromGitHub("NEUTRAL"));
    assertEquals(CheckStatus.SKIPPED, CheckStatus.fromGitHub("SKIPPED"));
    assertEquals(CheckStatus.SKIPPED, CheckStatus.fromGitHub("STALE"));
    assertEquals(CheckStatus.FAILED, CheckStatus.fromGitHub("FAILURE"));
    assertEquals(CheckStatus.FAILED, CheckStatus.fromGitHub("ERROR"));
    assertEquals(CheckStatus.FAILED, CheckStatus.fromGitHub("TIMED_OUT"));
    assertEquals(CheckStatus.CANCELLED, CheckStatus.fromGitHub("CANCELLED"));
    assertEquals(CheckStatus.CANCELLED, CheckStatus.fromGitHub("cancelled"));
  }

  @Test
  void treatsUnfinishedChecksAsPending() {
    assertEquals(CheckStatus.PENDING, CheckStatus.fromGitHub(""));
    assertEquals(CheckStatus.PENDING, CheckStatus.fromGitHub(null));
    assertEquals(CheckStatus.PENDING, CheckStatus.fromGitHub("PENDING"));
  }

  @Test
  void mapsInProgressToRunning() {
    assertEquals(CheckStatus.RUNNING, CheckStatus.fromGitHub("IN_PROGRESS"));
    assertEquals(CheckStatus.RUNNING, CheckStatus.fromGitHub("in_progress"));
  }

  @Test
  void runningAndPendingAreActive() {
    assertTrue(CheckStatus.RUNNING.active());
    assertTrue(CheckStatus.PENDING.active());
    assertFalse(CheckStatus.PASSED.active());
  }

  @Test
  void mapsLowerCaseValues() {
    assertEquals(CheckStatus.PASSED, CheckStatus.fromGitHub("success"));
    assertEquals(CheckStatus.FAILED, CheckStatus.fromGitHub("failure"));
  }
}
