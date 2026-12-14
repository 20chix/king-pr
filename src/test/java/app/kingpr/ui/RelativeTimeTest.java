package app.kingpr.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class RelativeTimeTest {

  private static final Instant NOW = Instant.parse("2026-10-29T17:00:00Z");

  @Test
  void describesVeryRecentTimesAsJustNow() {
    assertEquals("just now", ago(Duration.ofSeconds(30)));
  }

  @Test
  void usesLargestWholeUnitWithSingularAndPlural() {
    assertEquals("1 minute ago", ago(Duration.ofSeconds(90)));
    assertEquals("5 minutes ago", ago(Duration.ofMinutes(5)));
    assertEquals("1 hour ago", ago(Duration.ofMinutes(119)));
    assertEquals("2 days ago", ago(Duration.ofDays(2).plusHours(5)));
    assertEquals("3 weeks ago", ago(Duration.ofDays(22)));
    assertEquals("1 month ago", ago(Duration.ofDays(31)));
    assertEquals("2 years ago", ago(Duration.ofDays(800)));
  }

  @Test
  void treatsFutureTimesAsJustNow() {
    assertEquals("just now", RelativeTime.describe(NOW.plusSeconds(60), NOW));
  }

  private static String ago(Duration elapsed) {
    return RelativeTime.describe(NOW.minus(elapsed), NOW);
  }
}
