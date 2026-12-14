package app.kingpr.github;

import java.util.List;
import java.util.function.Consumer;

/** Starts an external command whose output is passed on line by line. */
@FunctionalInterface
public interface StreamingCommandRunner {

  /** Starts the command; its lines reach {@code onLine} while {@link RunningCommand#waitFor} runs. */
  RunningCommand start(List<String> command, Consumer<String> onLine);
}
