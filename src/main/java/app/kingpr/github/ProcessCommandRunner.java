package app.kingpr.github;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/** Runs commands as local processes. */
public class ProcessCommandRunner implements CommandRunner, StreamingCommandRunner {

  private final java.util.function.Supplier<java.util.Map<String,String>> environment;
  private final java.util.function.UnaryOperator<List<String>> configure;
  public ProcessCommandRunner() { this(java.util.Map::of, command -> command); }
  public ProcessCommandRunner(java.util.function.Supplier<java.util.Map<String,String>> environment,
      java.util.function.UnaryOperator<List<String>> configure) {
    this.environment = environment; this.configure = configure;
  }
  private ProcessBuilder builder(List<String> command) {
    List<String> configured = new java.util.ArrayList<>(configure.apply(command));
    configured.set(0, ExecutableResolver.resolve(configured.getFirst()));
    ProcessBuilder builder = new ProcessBuilder(configured);
    builder.environment().putAll(environment.get());
    builder.environment().put("GH_PROMPT_DISABLED", "1");
    return builder;
  }
  private static final int SUCCESS_EXIT_CODE = 0;
  private static final String EXIT_CODE = ": exit code ";

  @Override
  public String run(List<String> command) {
    try {
      Process process = builder(command).start();
      process.getOutputStream().close();
      CompletableFuture<String> error = CompletableFuture.supplyAsync(() -> read(process.getErrorStream()));
      CompletableFuture<String> output = CompletableFuture.supplyAsync(() -> read(process.getInputStream()));
      if (!process.waitFor(60, java.util.concurrent.TimeUnit.SECONDS)) {
        process.descendants().forEach(ProcessHandle::destroyForcibly); process.destroyForcibly();
        throw new CommandException("Timed out running " + command.getFirst());
      }
      if (process.exitValue() != SUCCESS_EXIT_CODE) {
        throw new CommandException(String.join(" ", command) + ": " + error.join().strip());
      }
      return output.join();
    } catch (IOException e) {
      throw new CommandException("Failed to run " + command.getFirst(), e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new CommandException("Interrupted running " + command.getFirst(), e);
    }
  }

  @Override
  public RunningCommand start(List<String> command, Consumer<String> onLine) {
    try {
      Process process = builder(command).redirectErrorStream(true).start();
      process.getOutputStream().close();
      return new StreamedProcess(command.getFirst(), process, onLine);
    } catch (IOException e) {
      throw new CommandException("Failed to run " + command.getFirst(), e);
    }
  }

  private static String read(InputStream stream) {
    try (stream) {
      return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new CommandException("Failed to read process output", e);
    }
  }

  /** A process whose merged output is passed on line by line. */
  private static final class StreamedProcess implements RunningCommand {

    private final String program;
    private final Process process;
    private final Consumer<String> onLine;
    private volatile boolean stopped;

    private StreamedProcess(String program, Process process, Consumer<String> onLine) {
      this.program = program;
      this.process = process;
      this.onLine = onLine;
    }

    @Override
    public void waitFor() {
      try (BufferedReader reader = new BufferedReader(
          new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
        reader.lines().forEach(onLine);
        int exitCode = process.waitFor();
        if (stopped) {
          throw new CommandStoppedException();
        }
        if (exitCode != SUCCESS_EXIT_CODE) {
          throw new CommandException(program + EXIT_CODE + exitCode);
        }
      } catch (IOException | UncheckedIOException e) {
        throw stopped ? new CommandStoppedException() : new CommandException("Failed to read " + program, e);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new CommandException("Interrupted running " + program, e);
      }
    }

    @Override
    public void stop() {
      stopped = true;
      process.descendants().forEach(ProcessHandle::destroy);
      process.destroy();
    }
  }
}
