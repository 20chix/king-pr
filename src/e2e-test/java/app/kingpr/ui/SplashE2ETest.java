package app.kingpr.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.nio.file.Files;
import javafx.scene.Scene;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.framework.junit5.Stop;
import org.testfx.api.FxRobot;

/** Checks the isolated app's startup splash displays its actual King PR logo. */
@ExtendWith(ApplicationExtension.class)
class SplashE2ETest {
  private KingPrApp app;
  private Stage stage;

  @Start
  void start(Stage stage) throws Exception {
    this.stage = stage;
    app = new KingPrApp(Files.createTempDirectory("kingpr-splash-e2e"));
    app.start(stage);
  }

  @Test
  void showsTheLogoWhileLocalPreparationRuns() {
    VBox splash = assertInstanceOf(VBox.class, stage.getScene().getRoot());
    ImageView logo = (ImageView) splash.getChildren().getFirst();
    assertFalse(logo.getImage().isError());
    org.junit.jupiter.api.Assertions.assertTrue(logo.getImage().getWidth() > 0);
  }

  @Test
  void closingDuringPreparationDoesNotReopenTheWorkspace(FxRobot robot) {
    robot.interact(() -> {
      stage.close();
      app.stop();
    });
    robot.sleep(1700);
    org.junit.jupiter.api.Assertions.assertFalse(stage.isShowing());
  }

  @Stop
  void stop() {
    if (stage != null) stage.close();
    if (app != null) app.stop();
  }
}
