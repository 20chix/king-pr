package app.kingpr.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ReviewDecisionTest {

  @Test
  void mapsGitHubReviewDecision() {
    assertEquals(ReviewDecision.APPROVED, ReviewDecision.fromGitHub("APPROVED"));
    assertEquals(ReviewDecision.CHANGES_REQUESTED, ReviewDecision.fromGitHub("CHANGES_REQUESTED"));
  }

  @Test
  void mapsEmptyOrMissingDecisionToNone() {
    assertEquals(ReviewDecision.NONE, ReviewDecision.fromGitHub(""));
    assertEquals(ReviewDecision.NONE, ReviewDecision.fromGitHub(null));
  }
}
