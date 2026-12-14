package app.kingpr.command;

import java.time.Duration;
import java.time.Instant;

/** One logged command; {@code finished} is null while it runs. */
public record CommandEntry(
    long id, String command, Instant started, Instant finished, CommandStatus status, String output) {

  private static final String NO_OUTPUT = "";

  /** Returns a running entry with no output yet. */
  static CommandEntry running(long id, String command, Instant started) {
    return new CommandEntry(id, command, started, null, CommandStatus.RUNNING, NO_OUTPUT);
  }

  /** Returns this entry finished with the given status and output. */
  CommandEntry finish(Instant at, CommandStatus result, String text) {
    return new CommandEntry(id, command, started, at, result, text);
  }

  /** Returns how long the command ran, or null while it runs. */
  public Duration duration() {
    return finished == null ? null : Duration.between(started, finished);
  }
}
