package app.kingpr.ui;

import static org.junit.jupiter.api.Assertions.assertTrue;

import app.kingpr.copilot.CopilotClient;
import app.kingpr.copilot.CopilotSessions;
import app.kingpr.copilot.CopilotTopic;
import app.kingpr.github.RunningCommand;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javafx.scene.Scene;
import javafx.scene.web.WebView;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.framework.junit5.Stop;

/** Verifies that AI output reaches the answer view incrementally. */
@ExtendWith(ApplicationExtension.class)
class AiStreamingE2ETest {
  private CopilotPane pane;

  @Start
  void start(Stage stage) {
    CopilotClient streaming = new CopilotClient() {
      @Override public RunningCommand ask(CopilotTopic topic, String id, app.kingpr.copilot.CopilotListener listener) {
        return command(listener);
      }
      @Override public RunningCommand followUp(CopilotTopic topic, String id, String question,
          app.kingpr.copilot.CopilotListener listener) { return command(listener); }
      private RunningCommand command(app.kingpr.copilot.CopilotListener listener) {
        return new RunningCommand() {
          @Override public void waitFor() {
            listener.activity("Writing first part");
            listener.text("Streaming ");
            try { Thread.sleep(350); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            listener.text("completed");
          }
          @Override public void stop() { }
        };
      }
    };
    CopilotSessions sessions = new CopilotSessions() {
      @Override public void save(String archive, app.kingpr.copilot.CopilotSession session) { }
      @Override public List<app.kingpr.copilot.CopilotSession> list(String archive) { return List.of(); }
    };
    pane = new CopilotPane(streaming, sessions, ignored -> { }, "Ask AI");
    stage.setScene(new Scene(pane, 900, 600));
    stage.show();
    pane.ask(new CopilotTopic() {
      @Override public String prompt() { return "Say hello"; }
      @Override public List<String> tools() { return List.of(); }
      @Override public String title() { return "QA topic"; }
      @Override public String detail() { return ""; }
      @Override public String url() { return null; }
    });
  }

  @Test
  void rendersPartialAnswerBeforeTheCommandCompletes(FxRobot robot) {
    robot.sleep(250);
    AtomicReference<String> answer = new AtomicReference<>();
    robot.interact(() -> answer.set((String) ((WebView) robot.lookup("#copilot-answer").query()).getEngine()
        .executeScript("document.body.innerText")));
    String partial = answer.get();
    assertTrue(partial.contains("Streaming"), partial);
    robot.sleep(350);
    robot.interact(() -> answer.set((String) ((WebView) robot.lookup("#copilot-answer").query()).getEngine()
        .executeScript("document.body.innerText")));
    String complete = answer.get();
    assertTrue(complete.contains("Streaming completed"), complete);
  }

  @Stop
  void stop() {
    if (pane != null) pane.stop();
  }
}
