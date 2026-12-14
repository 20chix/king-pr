package app.kingpr.github;

import java.util.List;

/** Runs an external command and returns its standard output. */
@FunctionalInterface
public interface CommandRunner {

  /** Runs the command, failing with {@link CommandException} on a non-zero exit. */
  String run(List<String> command);
}
