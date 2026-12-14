package app.kingpr.ui;

import app.kingpr.copilot.PromptKind;
import app.kingpr.copilot.PromptTemplate;
import app.kingpr.copilot.PromptTemplates;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.function.Consumer;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Edits the prompt Copilot is asked for each kind of topic, kept as Markdown files. */
class PromptsPane extends BorderPane {

  private static final double SPACING = 8;
  private static final double LIST_WIDTH = 200;
  private static final String HEADING_STYLE = "-fx-font-weight: bold; -fx-font-size: 14px;";
  private static final String EDITOR_STYLE = "-fx-font-family: Menlo, monospace; -fx-font-size: 12px;";
  private static final String HELP = "Click a placeholder to insert it at the cursor. It is replaced with the topic's "
      + "value when you ask your AI assistant; edits apply to the next question.";
  private static final String SAVE = "Save";
  private static final String RESET = "Reset to default";
  private static final String SAVED = "Saved";
  private static final String RESET_DONE = "Reset to the built-in prompt";
  private static final String UNSAVED = "Unsaved changes";
  private static final String NOT_SAVED = "Not saved: %s";

  private final PromptTemplates templates;
  private final Consumer<String> openUrl;
  private final ListView<PromptKind> kinds = new ListView<>();
  private final Label heading = new Label();
  private final Hyperlink file = new Hyperlink();
  private final FlowPane placeholders = new FlowPane(SPACING, SPACING);
  private final TextArea editor = new TextArea();
  private final Label status = new Label();
  private final BooleanProperty dirty = new SimpleBooleanProperty();
  private PromptKind editing;
  private boolean loading;

  /** Creates the page editing the templates and opening their files with {@code openUrl}. */
  PromptsPane(PromptTemplates templates, Consumer<String> openUrl) {
    this.templates = templates;
    this.openUrl = openUrl;
    kinds.getItems().setAll(PromptKind.values());
    kinds.setId("prompt-kinds");
    kinds.setPrefWidth(LIST_WIDTH);
    kinds.getSelectionModel().selectedItemProperty().addListener((unused, before, picked) -> {
      if (before != null && dirty.get()) {
        save();
      }
      load(picked);
    });
    heading.setStyle(HEADING_STYLE);
    editor.setStyle(EDITOR_STYLE);
    editor.setWrapText(true);
    editor.setId("prompt-editor");
    editor.textProperty().addListener((unused, before, text) -> {
      if (!loading) {
        dirty.set(true);
        status.setText(UNSAVED);
      }
    });
    file.setOnAction(event -> openUrl.accept(Path.of(file.getText()).toUri().toString()));
    VBox.setVgrow(editor, Priority.ALWAYS);
    VBox page = new VBox(SPACING, heading, file, new Label(HELP), placeholders, editor, buttons());
    page.setPadding(new Insets(SPACING));
    setLeft(kinds);
    setCenter(page);
    kinds.getSelectionModel().selectFirst();
  }

  /** Reloads the shown template, e.g. after it was edited outside the app, unless it has unsaved changes. */
  void reload() {
    if (editing != null && !dirty.get()) {
      load(editing);
    }
  }

  private HBox buttons() {
    Button save = new Button(SAVE);
    save.setId("prompt-save");
    save.disableProperty().bind(dirty.not());
    save.setOnAction(event -> save());
    Button reset = new Button(RESET);
    reset.setId("prompt-reset");
    reset.setOnAction(event -> reset());
    HBox buttons = new HBox(SPACING, save, reset, status);
    buttons.setAlignment(Pos.CENTER_LEFT);
    return buttons;
  }

  private void load(PromptKind kind) {
    editing = kind;
    heading.setText(kind.label());
    file.setText(templates.location(kind));
    placeholders.getChildren().setAll(kind.placeholders().stream().sorted().map(this::placeholderButton).toList());
    show(templates.template(kind).text(), "");
  }

  private Button placeholderButton(String placeholder) {
    Button button = new Button(PromptTemplate.slot(placeholder));
    button.setFocusTraversable(false);
    button.setOnAction(event -> {
      editor.replaceSelection(PromptTemplate.slot(placeholder));
      editor.requestFocus();
    });
    return button;
  }

  private void save() {
    try {
      templates.save(editing, new PromptTemplate(editor.getText()));
      dirty.set(false);
      status.setText(SAVED);
    } catch (UncheckedIOException e) {
      status.setText(NOT_SAVED.formatted(e.getMessage()));
    }
  }

  private void reset() {
    try {
      templates.reset(editing);
      show(templates.template(editing).text(), RESET_DONE);
    } catch (UncheckedIOException e) {
      status.setText(NOT_SAVED.formatted(e.getMessage()));
    }
  }

  private void show(String text, String message) {
    loading = true;
    editor.setText(text);
    loading = false;
    dirty.set(false);
    status.setText(message);
  }
}
