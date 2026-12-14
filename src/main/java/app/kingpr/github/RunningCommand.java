package app.kingpr.github;

/** A started command that can be awaited or stopped. */
public interface RunningCommand {

  /** Streams output until the command exits, failing with {@link CommandException} unless it succeeded. */
  void waitFor();

  /** Stops the command and anything it started. */
  void stop();
}
