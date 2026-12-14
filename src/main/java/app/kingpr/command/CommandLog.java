package app.kingpr.command;

import java.time.Clock;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Records commands as they start and finish, notifying a listener of every change. */
public class CommandLog {

  private final Clock clock;
  private final Consumer<CommandEntry> listener;
  private final AtomicLong ids = new AtomicLong();

  /** Creates the log, timing commands with the clock. */
  public CommandLog(Clock clock, Consumer<CommandEntry> listener) {
    this.clock = clock;
    this.listener = listener;
  }

  /** Runs the work as the named command, recording its output or failure. */
  public String record(String command, Supplier<String> work) {
    Recording recording = start(command);
    try {
      String output = work.get();
      recording.succeeded(output);
      return output;
    } catch (RuntimeException e) {
      recording.failed(e);
      throw e;
    }
  }

  /** Records the command as started and returns a handle to finish it. */
  public Recording start(String command) {
    CommandEntry entry = CommandEntry.running(ids.incrementAndGet(), command, clock.instant());
    listener.accept(entry);
    return new Recording(entry);
  }

  /** A started command waiting to be finished. */
  public final class Recording {

    private final CommandEntry entry;

    private Recording(CommandEntry entry) {
      this.entry = entry;
    }

    /** Marks the command succeeded with its output. */
    public void succeeded(String output) {
      listener.accept(entry.finish(clock.instant(), CommandStatus.SUCCEEDED, output));
    }

    /** Marks the command failed with the error's message. */
    public void failed(Throwable error) {
      listener.accept(entry.finish(clock.instant(), CommandStatus.FAILED,
          Objects.requireNonNullElse(error.getMessage(), error.toString())));
    }
  }
}
