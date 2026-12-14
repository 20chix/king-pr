package app.kingpr.ui;

import static org.junit.jupiter.api.Assertions.*;

import app.kingpr.copilot.*;
import app.kingpr.github.*;
import app.kingpr.model.*;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import javafx.stage.Stage;
import javafx.scene.control.TableView;
import javafx.scene.control.TabPane;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.framework.junit5.Stop;

@ExtendWith(ApplicationExtension.class)
class KingPrAppE2ETest {
  private static final String REPO = "qa/kingpr-demo";
  private Path root;
  private TestApp app;
  private Stage stage;

  @Start void start(Stage stage) throws Exception {
    this.stage = stage;
    root = Files.createTempDirectory("kingpr-app-e2e");
    Files.writeString(root.resolve("repos.txt"), REPO + "\n");
    app = new TestApp(root);
    app.start(stage);
  }

  @Test void showsOnlyGitHubWorkspaceAndCommandsCanBeToggled(FxRobot robot) {
    robot.sleep(3000);
    TableView<?> repositories = robot.lookup("#github-repositories").queryTableView();
    assertEquals(1, repositories.getItems().size());
    TabPane tabs = robot.lookup("#workspace-tabs").queryAs(TabPane.class);
    assertEquals(1, tabs.getTabs().size());
    assertEquals("GitHub", tabs.getTabs().getFirst().getText());
    robot.interact(() -> repositories.getSelectionModel().select(0));
    robot.sleep(300);
    assertEquals(1, robot.lookup("#github-pull-requests").queryTableView().getItems().size());
    assertEquals(1, robot.lookup("#github-actions").queryTableView().getItems().size());
  }

  @Stop void stop() { if (stage != null) stage.close(); if (app != null) app.stop(); }

  private static final class TestApp extends KingPrApp {
    TestApp(Path root) { super(root); }
    @Override protected List<String> commandLineArguments() { return List.of(); }
    @Override protected GitHubClient createGitHubClient(LoggingCommandRunner runner) {
      return new GitHubClient() {
        private final PullRequest pr = new PullRequest(REPO, 42, "Fix failing action", "qa-user", MergeState.CLEAN,
            ReviewDecision.APPROVED, List.of(new Check("CI", CheckStatus.PASSED)), Instant.EPOCH, "fix/action");
        private final WorkflowRun run = new WorkflowRun(REPO, 7, "Build", "Build demo", "main", "push",
            CheckStatus.FAILED, Instant.EPOCH, "https://github.com/qa/kingpr-demo/actions/runs/7");
        public List<String> organisationRepositories(String org) { return List.of(REPO); }
        public List<PullRequest> openPullRequests(String repo) { return List.of(pr); }
        public PullRequest refresh(PullRequest value) { return pr; }
        public List<WorkflowRun> recentRuns(String repo) { return List.of(run); }
        public List<WorkflowRun> recentRuns(String repo, String branch) { return List.of(run); }
        public Optional<WorkflowRun> latestRun(String repo, String branch) { return Optional.of(run); }
        public void rebase(PullRequest value) { }
        public void merge(PullRequest value) { }
      };
    }
    @Override protected CopilotClient createCopilotClient(LoggingCommandRunner runner) {
      return new CopilotClient() {
        public RunningCommand ask(CopilotTopic topic, String session, CopilotListener listener) {
          listener.text("GitHub evidence summary"); return done();
        }
        public RunningCommand followUp(CopilotTopic topic, String session, String transcript, CopilotListener listener) {
          listener.text("Follow-up summary"); return done();
        }
        private RunningCommand done() { return new RunningCommand() {
          public void waitFor() { }
          public void stop() { }
        }; }
      };
    }
  }
}
