package app.kingpr.github;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProcessCommandRunnerTest {

  private static final Duration QUICKLY = Duration.ofSeconds(5);

  private final ProcessCommandRunner runner = new ProcessCommandRunner();
  private final List<String> lines = new ArrayList<>();

  @Test
  void streamsEachOutputLine() {
    runner.start(List.of("printf", "first\\nsecond\\n"), lines::add).waitFor();

    assertEquals(List.of("first", "second"), lines);
  }

  @Test
  void failsWhenTheStreamedCommandExitsWithAnError() {
    RunningCommand command = runner.start(List.of("sh", "-c", "echo broken; exit 3"), lines::add);

    assertThrows(CommandException.class, command::waitFor);
    assertEquals(List.of("broken"), lines);
  }

  @Test
  void stopsALongRunningCommand() {
    RunningCommand command = runner.start(List.of("sleep", "30"), lines::add);

    command.stop();

    assertTimeoutPreemptively(QUICKLY, () -> assertThrows(CommandStoppedException.class, command::waitFor));
  }
}
