package app.kingpr.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CommandLogTest {

  private static final Instant NOW = Instant.parse("2026-10-30T09:00:00Z");
  private static final String COMMAND = "gh pr list";

  private final List<CommandEntry> events = new ArrayList<>();
  private final CommandLog log = new CommandLog(Clock.fixed(NOW, ZoneOffset.UTC), events::add);

  @Test
  void recordsARunningThenSucceededEntryWithItsOutput() {
    String output = log.record(COMMAND, () -> "[]");

    assertEquals("[]", output);
    assertEquals(List.of(
        new CommandEntry(1, COMMAND, NOW, null, CommandStatus.RUNNING, ""),
        new CommandEntry(1, COMMAND, NOW, NOW, CommandStatus.SUCCEEDED, "[]")), events);
  }

  @Test
  void recordsAFailedEntryWithTheErrorAndRethrows() {
    assertThrows(IllegalStateException.class, () -> log.record(COMMAND, () -> {
      throw new IllegalStateException("not logged in");
    }));

    assertEquals(new CommandEntry(1, COMMAND, NOW, NOW, CommandStatus.FAILED, "not logged in"), events.getLast());
  }

  @Test
  void givesEachCommandItsOwnId() {
    log.record(COMMAND, () -> "");
    log.record(COMMAND, () -> "");

    assertEquals(2, events.getLast().id());
  }
}
