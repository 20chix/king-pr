package app.kingpr.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.kingpr.copilot.PromptKind;
import app.kingpr.copilot.PromptTemplate;
import app.kingpr.copilot.PromptTemplates;
import java.util.EnumMap;
import java.util.Map;
import javafx.scene.Scene;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

/** Exercises prompt editing, saving, switching templates, and restoring defaults. */
@ExtendWith(ApplicationExtension.class)
class PromptsE2ETest {
  private final FakeTemplates templates = new FakeTemplates();

  @Start
  void start(Stage stage) {
    stage.setScene(new Scene(new PromptsPane(templates, ignored -> { }), 1000, 700));
    stage.show();
  }

  @Test
  void savesEditedPromptAndCanRestoreTheBuiltInText(FxRobot robot) {
    TextArea editor = robot.lookup("#prompt-editor").queryAs(TextArea.class);
    robot.clickOn("#prompt-editor").press(javafx.scene.input.KeyCode.END).write("\nQA addition");
    assertFalse(robot.lookup("#prompt-save").queryButton().isDisabled());
    robot.clickOn("#prompt-save");
    assertTrue(editor.getText().contains("QA addition"));
    assertEquals(editor.getText(), templates.template(PromptKind.REPOSITORY).text());
    assertTrue(robot.lookup("#prompt-save").queryButton().isDisabled());

    ListView<PromptKind> kinds = robot.lookup("#prompt-kinds").queryListView();
    robot.interact(() -> kinds.getSelectionModel().select(PromptKind.RUN));
    robot.clickOn("#prompt-editor").press(javafx.scene.input.KeyCode.END).write("\nTemporary change");
    robot.clickOn("#prompt-reset");
    assertEquals(PromptKind.RUN.defaultTemplate().text(), editor.getText());
    assertEquals(PromptKind.RUN.defaultTemplate(), templates.template(PromptKind.RUN));
  }

  private static final class FakeTemplates implements PromptTemplates {
    private final Map<PromptKind, PromptTemplate> data = new EnumMap<>(PromptKind.class);
    @Override public PromptTemplate template(PromptKind kind) {
      return data.computeIfAbsent(kind, PromptKind::defaultTemplate);
    }
    @Override public void save(PromptKind kind, PromptTemplate template) { data.put(kind, template); }
    @Override public String location(PromptKind kind) { return "/test/prompts/" + kind.fileName(); }
  }
}
