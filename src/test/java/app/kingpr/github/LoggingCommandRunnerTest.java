package app.kingpr.github;

import static org.junit.jupiter.api.Assertions.assertEquals;

import app.kingpr.command.CommandEntry;
import app.kingpr.command.CommandLog;
import app.kingpr.command.CommandStatus;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class LoggingCommandRunnerTest {

  private static final List<String> COMMAND = List.of("gh", "run", "list");

  private final List<CommandEntry> events = new ArrayList<>();
  private final CommandLog log = new CommandLog(Clock.systemUTC(), events::add);

  @Test
  void logsTheCommandLineAndItsOutput() {
    LoggingCommandRunner runner = new LoggingCommandRunner(command -> "[]", null, log);

    runner.run(COMMAND);

    assertEquals("gh run list", events.getLast().command());
    assertEquals("[]", events.getLast().output());
  }

  @Test
  void logsAStreamedCommandWithAllItsLinesOnceFinished() {
    StreamingCommandRunner streamer = (command, onLine) -> new RunningCommand() {
      @Override
      public void waitFor() {
        List.of("first", "second").forEach(onLine);
      }

      @Override
      public void stop() {
      }
    };
    LoggingCommandRunner runner = new LoggingCommandRunner(null, streamer, log);
    List<String> lines = new ArrayList<>();

    runner.start(COMMAND, lines::add).waitFor();

    assertEquals(List.of("first", "second"), lines);
    assertEquals(CommandStatus.SUCCEEDED, events.getLast().status());
    assertEquals("first\nsecond", events.getLast().output());
  }
}
