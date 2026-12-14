package app.kingpr.github;

import app.kingpr.command.CommandLog;
import java.util.List;
import java.util.StringJoiner;
import java.util.function.Consumer;

/** Records every command it runs or streams in a {@link CommandLog}. */
public class LoggingCommandRunner implements CommandRunner, StreamingCommandRunner {

  private static final String SEPARATOR = " ";
  private static final String LINE_BREAK = "\n";

  private final CommandRunner runner;
  private final StreamingCommandRunner streamer;
  private final CommandLog log;

  /** Creates the runner, delegating to the given runners. */
  public LoggingCommandRunner(CommandRunner runner, StreamingCommandRunner streamer, CommandLog log) {
    this.runner = runner;
    this.streamer = streamer;
    this.log = log;
  }

  @Override
  public String run(List<String> command) {
    return log.record(String.join(SEPARATOR, command), () -> runner.run(command));
  }

  @Override
  public RunningCommand start(List<String> command, Consumer<String> onLine) {
    CommandLog.Recording recording = log.start(String.join(SEPARATOR, command));
    StringJoiner output = new StringJoiner(LINE_BREAK);
    RunningCommand running;
    try {
      running = streamer.start(command, line -> {
        output.add(line);
        onLine.accept(line);
      });
    } catch (RuntimeException e) {
      recording.failed(e);
      throw e;
    }
    return new RunningCommand() {
      @Override
      public void waitFor() {
        try {
          running.waitFor();
          recording.succeeded(output.toString());
        } catch (RuntimeException e) {
          recording.failed(e);
          throw e;
        }
      }

      @Override
      public void stop() {
        running.stop();
      }
    };
  }
}
