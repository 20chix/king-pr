package app.kingpr.command;

import java.util.List;
import java.util.stream.IntStream;

/** Keeps the most recent command entries newest first, updating entries in place. */
public class CommandHistory {

  private static final int NEWEST = 0;

  private final List<CommandEntry> entries;
  private final int capacity;

  /** Creates the history over the given list, keeping at most {@code capacity} entries. */
  public CommandHistory(List<CommandEntry> entries, int capacity) {
    this.entries = entries;
    this.capacity = capacity;
  }

  /** Adds a new entry or replaces the one with the same id. */
  public void apply(CommandEntry entry) {
    IntStream.range(0, entries.size())
        .filter(index -> entries.get(index).id() == entry.id())
        .findFirst()
        .ifPresentOrElse(index -> entries.set(index, entry), () -> add(entry));
  }

  private void add(CommandEntry entry) {
    entries.add(NEWEST, entry);
    if (entries.size() > capacity) {
      entries.removeLast();
    }
  }
}
