package app.kingpr.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.kingpr.command.CommandEntry;
import app.kingpr.command.CommandStatus;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;
import javafx.scene.Scene;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

/** Exercises live command history updates and the selected command output. */
@ExtendWith(ApplicationExtension.class)
class CommandsPaneE2ETest {
  private CommandsPane pane;
  private final AtomicBoolean minimised = new AtomicBoolean();

  @Start
  void start(Stage stage) {
    pane = new CommandsPane(() -> minimised.set(true));
    stage.setScene(new Scene(pane, 1100, 650));
    stage.show();
  }

  @Test
  void showsCommandResultWhenItsHistoryRowIsSelected(FxRobot robot) {
    Instant start = Instant.parse("2026-10-01T10:00:00Z");
    pane.show(new CommandEntry(1, "gh pr list -R qa/demo", start, null, CommandStatus.RUNNING, ""));
    robot.sleep(150);
    pane.show(new CommandEntry(1, "gh pr list -R qa/demo", start, start.plusSeconds(2), CommandStatus.SUCCEEDED,
        "[{\"number\":42}]") );
    robot.sleep(150);
    TableView<?> table = robot.lookup("#command-history").queryTableView();
    assertEquals(1, table.getItems().size());
    assertEquals(CommandStatus.SUCCEEDED, ((CommandEntry) table.getItems().getFirst()).status());
    robot.interact(() -> table.getSelectionModel().select(0));
    assertTrue(robot.lookup("#command-output").queryAs(TextArea.class).getText().contains("number"));
    robot.clickOn("#commands-minimise");
    assertTrue(minimised.get());
  }
}
