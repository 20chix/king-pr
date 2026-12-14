package app.kingpr.command;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CommandHistoryTest {

  private static final int CAPACITY = 2;

  private final List<CommandEntry> entries = new ArrayList<>();
  private final CommandHistory history = new CommandHistory(entries, CAPACITY);

  @Test
  void showsTheNewestCommandFirst() {
    history.apply(running(1));
    history.apply(running(2));

    assertEquals(List.of(running(2), running(1)), entries);
  }

  @Test
  void updatesAnEntryInPlace() {
    history.apply(running(1));
    history.apply(running(2));
    CommandEntry finished = new CommandEntry(1, "gh", Instant.EPOCH, Instant.EPOCH, CommandStatus.SUCCEEDED, "ok");

    history.apply(finished);

    assertEquals(List.of(running(2), finished), entries);
  }

  @Test
  void dropsTheOldestBeyondCapacity() {
    history.apply(running(1));
    history.apply(running(2));
    history.apply(running(3));

    assertEquals(List.of(running(3), running(2)), entries);
  }

  private static CommandEntry running(long id) {
    return new CommandEntry(id, "gh", Instant.EPOCH, null, CommandStatus.RUNNING, "");
  }
}
