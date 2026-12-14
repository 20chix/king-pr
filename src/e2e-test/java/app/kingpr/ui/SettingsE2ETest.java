package app.kingpr.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.kingpr.command.CommandLog;
import app.kingpr.config.AppSettings;
import app.kingpr.github.CommandRunner;
import app.kingpr.github.LoggingCommandRunner;
import app.kingpr.github.RunningCommand;
import app.kingpr.github.StreamingCommandRunner;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.time.Clock;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import javafx.scene.Scene;
import javafx.scene.control.TextArea;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.framework.junit5.Stop;
import org.testfx.util.WaitForAsyncUtils;

/** UI-level settings smoke test using fake command-line responses and no real credentials. */
@ExtendWith(ApplicationExtension.class)
class SettingsE2ETest {
  private AppSettings settings;
  private final AtomicBoolean applied = new AtomicBoolean();
  private final AtomicBoolean closed = new AtomicBoolean();
  private ExecutorService executor;
  private Path folder;

  @Start
  void start(Stage stage) throws Exception {
    folder = Files.createTempDirectory("kingpr-settings-e2e");
    applied.set(false);
    closed.set(false);
    settings = new AppSettings(folder.resolve("settings.properties"));
    settings.load();
    executor = Executors.newSingleThreadExecutor();
    CommandRunner fakeCommands = command -> {
      if (command.contains("--version")) return "codex 1.0.0-test";
      return "";
    };
    StreamingCommandRunner fakeStream = (command, onLine) -> new RunningCommand() {
      @Override public void waitFor() { }
      @Override public void stop() { }
    };
    var commands = new LoggingCommandRunner(fakeCommands, fakeStream,
        new CommandLog(Clock.systemUTC(), ignored -> { }));
    var pane = new SettingsPane(settings, commands, fakeCommands, executor,
        () -> applied.set(true), () -> closed.set(true));
    stage.setScene(new Scene(pane, 1050, 720));
    stage.show();
  }

  @Test
  void githubConnectionTestUsesTheConfiguredExecutable(FxRobot robot) throws Exception {
    Path fakeGh = folder.resolve("gh-fixture");
    Files.writeString(fakeGh, "#!/bin/sh\nif [ \"$1\" = \"--version\" ]; then echo 'gh version 2.70.0-test'; "
        + "elif [ \"$1\" = \"api\" ]; then echo 'qa-user'; else exit 10; fi\n");
    try { Files.setPosixFilePermissions(fakeGh, java.util.Set.of(PosixFilePermission.OWNER_READ,
        PosixFilePermission.OWNER_WRITE, PosixFilePermission.OWNER_EXECUTE)); }
    catch (UnsupportedOperationException ignored) { fakeGh.toFile().setExecutable(true); }
    robot.interact(() -> robot.lookup("#setting-gh-path").queryAs(TextField.class).setText(fakeGh.toString()));
    robot.clickOn("#test-github-connection");
    robot.sleep(400);
    TextArea output = robot.lookup("#settings-test-output").queryAs(TextArea.class);
    assertTrue(output.getText().contains("gh version 2.70.0-test"), output.getText());
    assertTrue(output.getText().contains("qa-user"), output.getText());
  }

  @Test
  void testsAiExecutableAppliesChangesAndOkayClosesSettings(FxRobot robot) {
    robot.clickOn("#settings-nav-ai-tools");
    robot.interact(() -> robot.lookup("#setting-agent-path").queryAs(TextField.class).setText("codex-test"));
    robot.clickOn("#test-ai-cli");
    robot.sleep(250);
    WaitForAsyncUtils.waitForFxEvents();
    TextArea output = robot.lookup("#settings-test-output").queryAs(TextArea.class);
    assertTrue(output.getText().contains("codex 1.0.0-test"));

    assertFalse(robot.lookup("#settings-apply").queryButton().isDisabled());
    robot.clickOn("#settings-apply");
    WaitForAsyncUtils.waitForFxEvents();
    assertTrue(applied.get(), robot.lookup("#settings-status").queryAs(Label.class).getText());
    assertEquals("codex-test", settings.executable());
    assertFalse(closed.get());

    robot.clickOn("#settings-ok");
    assertTrue(closed.get());
  }

  @Test
  void appliesSelectedColorTheme(FxRobot robot) {
    robot.clickOn("#settings-nav-appearance");
    robot.interact(() -> robot.lookup("#setting-theme").queryAs(ComboBox.class).setValue("Dark"));
    robot.clickOn("#settings-apply");
    assertEquals("Dark", settings.get("theme", "Light"));
    assertTrue(applied.get());
    assertFalse(closed.get());
  }

  @Stop
  void stop() {
    if (executor != null) executor.shutdownNow();
  }
}
