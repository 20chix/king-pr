package app.kingpr.ui;

import app.kingpr.config.AppSettings;
import app.kingpr.github.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

/** Connection preferences and non-mutating CLI diagnostics. */
final class SettingsPane extends BorderPane {
  private final Map<String,TextField> fields = new LinkedHashMap<>();
  private final AppSettings settings;
  private final Runnable saved;
  private final Runnable close;
  private final BooleanProperty dirty = new SimpleBooleanProperty();
  private final Label status = new Label();
  private final TextArea output = new TextArea();
  private final TitledPane diagnostics = new TitledPane("Connection details", output);
  SettingsPane(AppSettings settings, LoggingCommandRunner commands, CommandRunner testCommands,
      java.util.concurrent.Executor executor, Runnable saved, Runnable close) {
    this.settings = settings;
    this.saved = saved;
    this.close = close;
    getStyleClass().add("preferences");
    getStylesheets().add(SettingsPane.class.getResource("settings.css").toExternalForm());
    var github = form();
    field(github, "GitHub CLI executable", "gh.path", "gh");
    field(github, "GitHub hostname", "gh.host", "github.com");
    field(github, "Organisation (blank = all accessible repositories)", "gh.organisation", "");
    field(github, "CLI config directory (blank = default)", "gh.config", "");
    github.getChildren().add(new Label("Uses gh's existing login or inherited token environment. No tokens are stored here."));
    var testGh = new Button("Test GitHub connection");
    testGh.setId("test-github-connection");
    github.getChildren().add(testGh);
    testGh.setOnAction(e -> {
      diagnostics.setText("GitHub connection details");
      var env = environment();
      String exe = fields.get("gh.path").getText().strip();
      test(testGh, () -> {
      var process = new ProcessCommandRunner(() -> env, command -> command);
      return "$ " + exe + " --version\n" + process.run(List.of(exe,"--version"))
          + "\n$ " + exe + " api user --jq .login\n" + process.run(List.of(exe,"api","user","--jq",".login"));
    }); });
    var ai = form();
    var provider = new ComboBox<String>(); provider.getItems().addAll("Copilot","Claude","Codex","Gemini");
    provider.setValue(settings.agent());
    ai.getChildren().addAll(new Label("AI tool"), provider);
    field(ai,"Executable (name on PATH or full path)","agent.path",settings.agent().toLowerCase(Locale.ROOT));
    provider.setOnAction(e -> fields.get("agent.path").setText(provider.getValue().toLowerCase(Locale.ROOT)));
    provider.valueProperty().addListener((unused, before, value) -> dirty.set(true));
    ai.getChildren().add(new Label("Sign in using your tool's CLI first. Your provider's usage charges may apply."));
    var testAi = new Button("Test AI executable"); testAi.setId("test-ai-cli"); ai.getChildren().add(testAi);
    testAi.setOnAction(e -> {
      diagnostics.setText("AI tool details");
      String executable = fields.get("agent.path").getText().strip();
      test(testAi, () -> testCommands.run(List.of(executable,"--version")));
    });
    var appearance = form();
    var themeChoice = new ComboBox<String>();
    themeChoice.getItems().setAll("Light", "Dark");
    themeChoice.setValue(settings.get("theme", "Light"));
    themeChoice.setId("setting-theme");
    themeChoice.valueProperty().addListener((unused, before, value) -> dirty.set(true));
    var themeTitle = new Label("Color theme"); themeTitle.getStyleClass().add("preferences-field-title");
    var themeHint = new Label("Choose the appearance used throughout King PR.");
    themeHint.getStyleClass().add("preferences-hint"); themeHint.setWrapText(true);
    appearance.getChildren().addAll(themeTitle, themeChoice, themeHint);
    var pageTitle = new Label("GitHub"); pageTitle.getStyleClass().add("preferences-title");
    var description = new Label("Connect your account and choose which repositories to follow.");
    description.getStyleClass().add("preferences-description"); description.setWrapText(true);
    var content = new VBox(8, pageTitle, description, github);
    content.getStyleClass().add("preferences-content");
    var scroll = new ScrollPane(content); scroll.setFitToWidth(true); scroll.getStyleClass().add("preferences-scroll");
    var navigation = new VBox(6); navigation.getStyleClass().add("preferences-sidebar");
    var heading = new Label("Settings"); heading.getStyleClass().add("preferences-caption");
    var search = new TextField(); search.setPromptText("Search settings"); search.getStyleClass().add("preferences-search");
    search.setId("settings-search");
    navigation.getChildren().addAll(heading, search);
    var group = new ToggleGroup();
    String[] names = {"GitHub", "AI tools", "Appearance"};
    String[] summaries = {"Connect your account and choose which repositories to follow.",
      "Choose the assistant you use to investigate pull requests and Actions failures.", "Choose a light or dark appearance for the whole app."};
    VBox[] forms = {github, ai, appearance};
    var navigationItems = new ArrayList<ToggleButton>();
    var navigationGroups = new ArrayList<VBox>();
    var navigationCategories = new ArrayList<TitledPane>();
    String[] sections = {"Connections", "Development Tools", "Appearance & Behavior"};
    int[][] sectionPages = {{0}, {1}, {2}};
    for (int section = 0; section < sections.length; section++) {
      var groupBox = new VBox(4);
      for (int index : sectionPages[section]) {
        final int page = index;
        var item = new ToggleButton(names[index]); item.setToggleGroup(group); item.setMaxWidth(Double.MAX_VALUE);
        item.setId("settings-nav-" + names[index].toLowerCase(Locale.ROOT).replace(' ', '-'));
        item.getStyleClass().add("preferences-navigation");
        item.setPadding(new Insets(6, 8, 6, 22));
        item.setOnAction(e -> showPage(page, item, pageTitle, description, summaries, forms, content, scroll));
        groupBox.getChildren().add(item); navigationItems.add(item);
        if (index == 0) item.setSelected(true);
      }
      TitledPane category = new TitledPane(sections[section], groupBox);
      category.setExpanded(true);
      category.getStyleClass().add("preferences-category");
      navigation.getChildren().add(category);
      navigationGroups.add(groupBox);
      navigationCategories.add(category);
    }
    search.textProperty().addListener((unused, before, value) -> {
      String query = value.strip().toLowerCase(Locale.ROOT);
      for (int i = 0; i < navigationItems.size(); i++) {
        ToggleButton item = navigationItems.get(i);
        int page = Arrays.asList(names).indexOf(item.getText());
        boolean match = query.isEmpty() || names[page].toLowerCase(Locale.ROOT).contains(query)
            || summaries[page].toLowerCase(Locale.ROOT).contains(query) || containsText(forms[page], query);
        item.setVisible(match); item.setManaged(match);
      }
      for (int i = 0; i < navigationGroups.size(); i++) {
        VBox navGroup = navigationGroups.get(i);
        boolean visible = navGroup.getChildren().stream().anyMatch(javafx.scene.Node::isVisible);
        TitledPane category = navigationCategories.get(i);
        category.setVisible(visible); category.setManaged(visible);
        if (visible && !query.isEmpty()) category.setExpanded(true);
      }
      if (!query.isEmpty() && navigationItems.stream().noneMatch(item -> item.isVisible() && item.isSelected())) {
        navigationItems.stream().filter(item -> item.isVisible()).findFirst().ifPresent(ToggleButton::fire);
      }
    });
    for (VBox form : forms) for (javafx.scene.Node node : form.getChildren()) {
      if (node instanceof Label label) { label.setWrapText(true); label.getStyleClass().add("preferences-hint"); }
    }
    setLeft(navigation);
    diagnostics.setExpanded(false); diagnostics.setVisible(false); diagnostics.setManaged(false);
    diagnostics.getStyleClass().add("preferences-diagnostics");
    output.setId("settings-test-output"); output.setEditable(false); output.setPrefRowCount(3); output.setWrapText(true);
    status.setId("settings-status"); status.setWrapText(true); status.getStyleClass().add("preferences-status");
    var cancel = new Button("Cancel"); cancel.setId("settings-cancel");
    cancel.setOnAction(event -> close.run());
    var apply = new Button("Apply"); apply.setId("settings-apply"); apply.disableProperty().bind(dirty.not());
    apply.setOnAction(event -> applyChanges(provider, themeChoice));
    var okay = new Button("OK"); okay.setId("settings-ok"); okay.setDefaultButton(true);
    okay.setOnAction(event -> { if (!dirty.get() || applyChanges(provider, themeChoice)) close.run(); });
    var spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);
    var actions = new HBox(8, status, spacer, cancel, apply, okay); actions.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
    var guidance = new Label("Apply saves and stays here · OK saves and returns to King PR · Cancel discards edits");
    guidance.getStyleClass().add("preferences-hint");
    var footer = new VBox(8, diagnostics, guidance, actions); footer.getStyleClass().add("preferences-footer");
    setCenter(scroll); setBottom(footer);
  }
  private Map<String,String> environment() {
    var env = new HashMap<String,String>(); env.put("GH_HOST",fields.get("gh.host").getText().strip());
    if (!fields.get("gh.config").getText().isBlank()) env.put("GH_CONFIG_DIR",fields.get("gh.config").getText().strip());
    return env;
  }
  private boolean applyChanges(ComboBox<String> provider, ComboBox<String> themeChoice) {
    try {
      Map<String,String> changes = new HashMap<>();
      fields.forEach((key,value) -> changes.put(key,value.getText().strip()));
      if (changes.get("gh.path").isBlank() || changes.get("agent.path").isBlank()) {
        throw new IllegalArgumentException("GitHub and AI executable paths cannot be empty.");
      }
      if (!changes.get("gh.host").matches("[A-Za-z0-9.-]+")) {
        throw new IllegalArgumentException("Enter a GitHub hostname, without https:// or a path.");
      }
      changes.put("agent", provider.getValue());
      changes.put("theme", themeChoice.getValue());
      settings.save(changes);
      saved.run();
      dirty.set(false);
      status.setText("Settings applied.");
      return true;
    } catch (Exception error) {
      status.setText("Could not apply settings: " + Objects.requireNonNullElse(error.getMessage(), error.toString()));
      return false;
    }
  }
  private VBox form() { var box = new VBox(10); box.setPadding(new Insets(12,0,0,0)); return box; }
  private static void showPage(int page, ToggleButton item, Label title, Label description, String[] summaries,
      VBox[] forms, VBox content, ScrollPane scroll) {
    item.setSelected(true); title.setText(item.getText()); description.setText(summaries[page]);
    content.getChildren().setAll(title, description, forms[page]); scroll.setVvalue(0);
  }
  private static boolean containsText(javafx.scene.Node node, String query) {
    if (node instanceof Labeled labeled && labeled.getText() != null
        && labeled.getText().toLowerCase(Locale.ROOT).contains(query)) return true;
    if (node instanceof TextInputControl input && ((input.getText() + " " + input.getPromptText())
        .toLowerCase(Locale.ROOT).contains(query))) return true;
    if (node instanceof javafx.scene.Parent parent) {
      return parent.getChildrenUnmodifiable().stream().anyMatch(child -> containsText(child, query));
    }
    return false;
  }
  private void field(VBox box,String label,String key,String fallback) {
    var input = new TextField(settings.get(key,fallback)); input.setId("setting-" + key.replace('.', '-')); fields.put(key,input);
    input.textProperty().addListener((unused, before, value) -> dirty.set(true));
    String title = label; String hint = "";
    int details = label.indexOf(" (");
    if (details >= 0) { title = label.substring(0,details); hint = label.substring(details + 2,label.length()-1); }
    var caption = new Label(title); caption.getStyleClass().add("preferences-field-title");
    var row = new VBox(6, caption, input); row.getStyleClass().add("preferences-field");
    if (!hint.isEmpty()) { var help = new Label(hint); help.getStyleClass().add("preferences-hint"); help.setWrapText(true); row.getChildren().add(help); }
    box.getChildren().add(row);
  }
  private void test(Button button, java.util.function.Supplier<String> action) {
    button.setDisable(true); diagnostics.setVisible(true); diagnostics.setManaged(true); diagnostics.setExpanded(true); output.setText("Testing…");
    CompletableFuture.supplyAsync(action).orTimeout(20,java.util.concurrent.TimeUnit.SECONDS).whenComplete((result,error) -> Platform.runLater(() -> {
      button.setDisable(false); output.setText(error == null ? "Success\n" + result : "Test failed: " + (error.getCause() == null ? error : error.getCause()).getMessage());
    }));
  }
}
