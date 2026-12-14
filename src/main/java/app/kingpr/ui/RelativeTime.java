package app.kingpr.ui;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Locale;

/** Describes a past instant relative to now, e.g. "2 days ago". */
final class RelativeTime {

  private static final String JUST_NOW = "just now";
  private static final String AGO_FORMAT = "%d %s%s ago";
  private static final String PLURAL = "s";
  private static final String SINGULAR = "";
  private static final long ONE = 1;
  private static final long DAYS_PER_WEEK = 7;
  private static final long DAYS_PER_MONTH = 30;
  private static final long DAYS_PER_YEAR = 365;

  /** Units from largest to smallest. */
  private enum Unit {
    YEAR(Duration.ofDays(DAYS_PER_YEAR)),
    MONTH(Duration.ofDays(DAYS_PER_MONTH)),
    WEEK(Duration.ofDays(DAYS_PER_WEEK)),
    DAY(Duration.ofDays(ONE)),
    HOUR(Duration.ofHours(ONE)),
    MINUTE(Duration.ofMinutes(ONE));

    private final Duration length;

    Unit(Duration length) {
      this.length = length;
    }
  }

  private RelativeTime() {
  }

  /** Returns how long before {@code now} the instant was, in its largest whole unit. */
  static String describe(Instant then, Instant now) {
    Duration elapsed = Duration.between(then, now);
    return Arrays.stream(Unit.values())
        .filter(unit -> elapsed.compareTo(unit.length) >= 0)
        .findFirst()
        .map(unit -> format(elapsed.dividedBy(unit.length), unit))
        .orElse(JUST_NOW);
  }

  private static String format(long count, Unit unit) {
    return AGO_FORMAT.formatted(count, unit.name().toLowerCase(Locale.ROOT), count == ONE ? SINGULAR : PLURAL);
  }
}
