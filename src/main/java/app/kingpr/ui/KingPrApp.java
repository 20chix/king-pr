package app.kingpr.ui;

import app.kingpr.command.CommandLog;
import app.kingpr.config.RepositoryList;
import app.kingpr.copilot.AgentCliClient;
import app.kingpr.copilot.CopilotClient;
import app.kingpr.config.AppSettings;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.VBox;
import javafx.scene.image.ImageView;
import javafx.geometry.Pos;
import app.kingpr.copilot.CopilotSessions;
import app.kingpr.copilot.FileCopilotSessions;
import app.kingpr.copilot.CopilotTopic;
import app.kingpr.copilot.FilePromptTemplates;
import app.kingpr.copilot.PromptKind;
import app.kingpr.copilot.PromptTemplates;
import app.kingpr.copilot.PullRequestPrompt;
import app.kingpr.copilot.RepositoryPrompt;
import app.kingpr.copilot.RunPrompt;
import app.kingpr.github.GhCliGitHubClient;
import app.kingpr.github.GitHubClient;
import app.kingpr.github.LoggingCommandRunner;
import app.kingpr.github.ProcessCommandRunner;
import app.kingpr.model.Check;
import app.kingpr.model.CheckStatus;
import app.kingpr.model.MergeState;
import app.kingpr.model.PullRequest;
import app.kingpr.model.RepositorySummary;
import app.kingpr.model.ReviewDecision;
import app.kingpr.model.WorkflowRun;
import app.kingpr.service.PrService;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.Observable;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.Image;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.shape.SVGPath;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.stage.Stage;

/** JavaFX window summarising open pull requests per repository, with rebase and merge actions. */
public class KingPrApp extends Application {

  private static final String TITLE = "King PR";
  private static final List<String> ICONS = List.of("icon-32.png", "icon-64.png", "icon-256.png", "icon-512.png");
  private static final String STYLESHEET = "app.css";
  private static final String CONFIG = "Config";
  private static final String CONFIG_TITLE = "King PR · AI prompts";
  private static final double CONFIG_WIDTH = 900;
  private static final double CONFIG_HEIGHT = 650;
  private final Path appRoot;
  private final AppSettings settings;
  private static final String LOADING_REPOSITORIES = "Loading accessible repositories…";
  private static final String REPOSITORIES_AVAILABLE = "%d repositories available";
  private static final String LINKS_COLUMN = "Links";
  private static final String OPEN_IN_BROWSER = "Open in browser";
  private static final String COPY_LINK = "Copy link";
  private static final String ICON_BUTTON_STYLE = "-fx-background-color: transparent; -fx-padding: 2 4 2 4; "
      + "-fx-cursor: hand;";
  private static final double ICON_SPACING = 2;
  private static final String COPIED = "Copied %s";
  private static final String NO_REPOSITORIES = "No repositories tracked: click Repositories… to choose some";
  private static final String SELECT_REPOSITORY = "Select a repository to see its pull requests";
  private static final int MAX_STATE_ATTEMPTS = 5;
  private static final int PARALLEL_REPOS = 8;
  private static final Duration STATE_RETRY_DELAY = Duration.ofSeconds(2);
  private static final double WIDTH = 1000;
  private static final double HEIGHT = 700;
  private static final double SPACING = 8;
  private static final double REPOSITORY_COLUMN_WIDTH = 350;
  private static final double TITLE_COLUMN_WIDTH = 400;
  private static final double CHECKS_COLUMN_WIDTH = 300;
  private static final String REBASE = "Rebase";
  private static final String CHECK_LINE = "%s: %s";
  private static final String LINE_BREAK = "\n";
  private static final String PULL_REQUESTS_TAB = "Pull requests";
  private static final String GITHUB_TAB = "GitHub";
  private static final String COMMANDS = "Commands";
  private static final String COPILOT_TAB = "AI assistant";
  
  private static final String ASK_ABOUT_RUN = "Click Ask AI on a repository, pull request or run";
  private static final double WORKSPACE_SHARE = 0.75;
  private static final String ACTIONS_TAB = "Actions";
  private static final String NO_RUNS = "No workflow runs";
  private static final String NO_MAIN_RUN = "None";
  private static final String MAIN_RUN_ERROR = "Error";
  private static final String MAIN_RUN_LINE = "%s: %s (%s)";
  private static final String NO_PULL_REQUESTS = "No open pull requests";
  private static final String ACTIONS_RUNNING_TAB = "Actions (%d running)";
  private static final javafx.util.Duration RUNS_POLL_INTERVAL = javafx.util.Duration.seconds(15);
  private static final int MAX_RUN_POLLS = 120;
  private static final String MAIN_BRANCH = "main";
  private static final String MAIN_ONLY = "Main branch only";
  private static final DateTimeFormatter STARTED_FORMAT =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

  private final ObservableList<RepositoryRow> rows =
      FXCollections.observableArrayList(
          row -> new Observable[] {row.summaryProperty(), row.latestMainRunProperty()});
  private final ObservableList<PullRequest> pullRequests = FXCollections.observableArrayList();
  private final FilteredList<PullRequest> repoPullRequests = new FilteredList<>(pullRequests, pr -> false);
  private final TableView<RepositoryRow> repoTable = new TableView<>();
  private final TableView<PullRequest> prTable = new TableView<>();
  private final ObservableList<WorkflowRun> runs = FXCollections.observableArrayList();
  private final TableView<WorkflowRun> runTable = new TableView<>();
  private final CheckBox mainOnly = new CheckBox(MAIN_ONLY);
  private final Label status = new Label();
  private final SplitPane workspace = new SplitPane();
  private final HBox actions = new HBox(SPACING);
  private final ExecutorService executor =
      Executors.newFixedThreadPool(PARALLEL_REPOS, Thread.ofPlatform().daemon().factory());
  private final CommandsPane commands = new CommandsPane(() -> setCommandsVisible(false));
  private final Tab copilotTab = new Tab(COPILOT_TAB);
  private CopilotPane copilot;
  private final PromptTemplates templates;
  private Object askingAbout;
  private CompletableFuture<List<String>> organisationRepositories;
  private Stage config;
  private Scene mainScene;
  private PromptsPane prompts;
  private TabPane details;
  private LoggingCommandRunner runner;
  private PrService service;
  private List<String> repos = List.of();
  private Path reposFile;
  private Map<String, RepositoryRow> rowsByRepo;
  private long loadGeneration;
  private final Set<String> rebasing = new HashSet<>();
  private final Set<String> loadingRepos = new HashSet<>();
  private long runsGeneration;
  private volatile boolean stopped;
  private Task<Void> startupPreparation;
  private PauseTransition startupReveal;

  /** Creates King PR with its normal per-user data directory. */
  public KingPrApp() {
    this(AppSettings.defaultRoot());
  }

  /** Creates King PR with an isolated data directory; useful for desktop integration tests. */
  KingPrApp(Path appRoot) {
    this.appRoot = appRoot;
    settings = new AppSettings(appRoot.resolve("settings.properties"));
    templates = new FilePromptTemplates(appRoot.resolve("prompts"));
  }

  /** Launches the application. */
  public static void main(String[] args) {
    launch(args);
  }

  @Override
  public void start(Stage stage) {
    stopped = false;
    long splashStarted = System.nanoTime();
    stage.setTitle(TITLE);
    ICONS.forEach(icon -> stage.getIcons().add(new Image(KingPrApp.class.getResource(icon).toExternalForm())));
    var logo = new ImageView(new Image(KingPrApp.class.getResource("icon-256.png").toExternalForm()));
    logo.setId("splash-logo");
    logo.setFitWidth(112); logo.setFitHeight(112);
    var splash = new VBox(logo);
    splash.setAlignment(Pos.CENTER); splash.getStyleClass().add("kingpr-splash");
    stage.setScene(new Scene(splash, 560, 390)); stage.show();
    Task<Void> prepare = new Task<>() {
      protected Void call() throws Exception {
        updateMessage("Creating local folders…");
        Files.createDirectories(appRoot.resolve("copilot-sessions")); updateProgress(1,4);
        updateMessage("Loading connection settings…"); settings.load(); updateProgress(2,4);
        Platform.runLater(() -> applyTheme(stage.getScene()));
        updateMessage("Preparing AI prompts…");
        for (PromptKind kind : PromptKind.values()) templates.template(kind);
        Files.writeString(appRoot.resolve("diagnostics-policy.toml"),
            "[[rule]]\ntoolName = \"*\"\ndecision = \"deny\"\npriority = 999\n");
        updateProgress(3,4);
        if (Files.notExists(appRoot.resolve("repos.txt"))) Files.writeString(appRoot.resolve("repos.txt"), "# Choose repositories in King PR\n");
        updateMessage("Opening your command center…"); updateProgress(4,4); return null;
      }
    };
    startupPreparation = prepare;
    prepare.setOnSucceeded(event -> {
      if (stopped) return;
      // Keep the completed splash readable without blocking startup or the UI thread.
      double elapsedMillis = (System.nanoTime() - splashStarted) / 1_000_000.0;
      startupReveal = new PauseTransition(javafx.util.Duration.millis(Math.max(0, 1500 - elapsedMillis)));
      startupReveal.setOnFinished(done -> {
        if (!stopped) openWorkspace(stage);
      });
      startupReveal.play();
    });
    prepare.setOnFailed(event -> {
      if (!stopped) stage.setTitle("King PR · Startup failed: " + prepare.getException().getMessage());
    });
    executor.submit(prepare);
  }

  private void openWorkspace(Stage stage) {
    ProcessCommandRunner process = new ProcessCommandRunner(() -> {
      Map<String,String> env = new java.util.HashMap<>(); env.put("GH_HOST", settings.get("gh.host", "github.com"));
      if (!settings.get("gh.config", "").isBlank()) env.put("GH_CONFIG_DIR",settings.get("gh.config", ""));
      return env;
    }, command -> {
      var configured = new java.util.ArrayList<>(command);
      if (configured.getFirst().equals("gh")) configured.set(0,settings.get("gh.path", "gh"));
      return configured;
    });
    CommandLog log = new CommandLog(Clock.systemUTC(), commands::show);
    runner = new LoggingCommandRunner(process, process, log);
    service = new PrService(createGitHubClient(runner), executor,
        MAX_STATE_ATTEMPTS, STATE_RETRY_DELAY);

    repoTable.getColumns().addAll(List.of(
        linksColumn(RepositoryRow::repoUrl),
        summaryColumn("Repository", RepositorySummary::repoName),
        summaryColumn("Open", RepositorySummary::open),
        summaryColumn("Ready", summary -> summary.count(MergeState.CLEAN)),
        summaryColumn("Behind", summary -> summary.count(MergeState.BEHIND)),
        summaryColumn("Blocked", summary -> summary.count(MergeState.BLOCKED)),
        summaryColumn("Conflicts", summary -> summary.count(MergeState.DIRTY)),
        summaryColumn("Dependabot", RepositorySummary::dependabot),
        latestMainRunColumn(),
        askCopilotColumn(this::repositoryPrompt)));
    repoTable.getColumns().get(1).setPrefWidth(REPOSITORY_COLUMN_WIDTH);
    repoTable.setId("github-repositories");
    repoTable.setItems(sorted(rows, repoTable));
    repoTable.setPlaceholder(new Label(NO_REPOSITORIES));
    repoTable.getSelectionModel().selectedItemProperty().addListener((observable, previous, selected) -> {
      repoPullRequests.setPredicate(pullRequest ->
          selected != null && pullRequest.repo().equals(selected.repo()));
      updatePullRequestPlaceholder();
      loadRuns(selected);
      if (selected != null) {
        copilot.browse(repositoryPrompt(selected));
      }
    });

    prTable.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
    prTable.setId("github-pull-requests");
    prTable.getColumns().addAll(List.of(
        linksColumn(PullRequest::url),
        column("#", PullRequest::number),
        column("Title", PullRequest::title),
        column("Author", PullRequest::author),
        relativeTimeColumn("Opened", PullRequest::opened),
        column("State", PullRequest::state),
        reviewColumn(),
        checksColumn(),
        rebaseColumn(),
        askCopilotColumn(pullRequest -> new PullRequestPrompt(pullRequest, templates.template(PromptKind.PULL_REQUEST)))));
    prTable.getColumns().get(2).setPrefWidth(TITLE_COLUMN_WIDTH);
    prTable.setItems(sorted(repoPullRequests, prTable));
    prTable.setPlaceholder(new Label(SELECT_REPOSITORY));

    actions.getChildren().addAll(
        button("Repositories…", this::chooseRepositories),
        button("Refresh", this::refresh),
        status);
    actions.setPadding(new Insets(SPACING));
    Menu settingsMenu = new Menu("Settings");
    settingsMenu.setId("settings-menu");
    MenuItem connections = new MenuItem("Connections…");
    connections.setId("settings-connections");
    connections.setOnAction(event -> showSettings());
    MenuItem promptSettings = new MenuItem("AI prompts…"); promptSettings.setOnAction(event -> showConfig());
    promptSettings.setId("settings-prompts");
    settingsMenu.getItems().addAll(connections,promptSettings);
    Menu viewMenu = new Menu("View");
    viewMenu.setId("view-menu");
    viewMenu.getItems().add(commandsMenuItem());
    MenuBar menuBar = new MenuBar(settingsMenu, viewMenu);
    boolean macOS = System.getProperty("os.name", "").startsWith("Mac");
    menuBar.setUseSystemMenuBar(macOS);
    if (macOS) {
      connections.setAccelerator(new javafx.scene.input.KeyCodeCombination(
          javafx.scene.input.KeyCode.COMMA, javafx.scene.input.KeyCombination.SHORTCUT_DOWN));
    }


    runTable.getColumns().addAll(List.of(
        linksColumn(WorkflowRun::url),
        column("Workflow", WorkflowRun::workflow),
        column("Title", WorkflowRun::title),
        column("Branch", WorkflowRun::branch),
        column("Event", WorkflowRun::event),
        resultColumn(),
        relativeTimeColumn("Started", WorkflowRun::started),
        askCopilotColumn(this::runPrompt)));
    runTable.setRowFactory(table -> {
      TableRow<WorkflowRun> row = new TableRow<>();
      MenuItem ask = new MenuItem();
      ask.textProperty().bind(Bindings.concat("Ask ", settings.agentProperty()));
      ask.setOnAction(event -> askCopilot(row.getItem(), runPrompt(row.getItem())));
      row.contextMenuProperty().bind(Bindings.when(row.emptyProperty())
          .then((ContextMenu) null).otherwise(new ContextMenu(ask)));
      return row;
    });
    runTable.getColumns().get(2).setPrefWidth(TITLE_COLUMN_WIDTH);
    runTable.setId("github-actions");
    status.setId("github-status");
    runTable.setItems(sorted(runs, runTable));
    runTable.setPlaceholder(new Label(SELECT_REPOSITORY));

    mainOnly.setOnAction(event -> loadRuns(repoTable.getSelectionModel().getSelectedItem()));
    HBox runFilters = new HBox(SPACING, mainOnly);
    runFilters.setPadding(new Insets(SPACING));
    Tab actionsTab = new Tab(ACTIONS_TAB, new BorderPane(runTable, runFilters, null, null, null));
    actionsTab.textProperty().bind(Bindings.createStringBinding(() -> {
      long running = runs.stream().filter(run -> run.result() == CheckStatus.RUNNING).count();
      return running == 0 ? ACTIONS_TAB : ACTIONS_RUNNING_TAB.formatted(running);
    }, runs));
    CopilotClient copilotClient = createCopilotClient(runner);
    CopilotSessions sessions = new FileCopilotSessions(appRoot.resolve("copilot-sessions"));
    copilot = new CopilotPane(copilotClient, sessions, url -> getHostServices().showDocument(url), ASK_ABOUT_RUN);
    details = new TabPane(new Tab(PULL_REQUESTS_TAB, prTable), actionsTab, copilotTab);
    copilotTab.setContent(copilot);
    copilot.busyProperty().addListener((unused, before, busy) -> {
      if (!busy) {
        askingAbout = null;
        refreshAskButtons();
      }
    });
    details.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
    SplitPane tables = new SplitPane(repoTable, details);
    tables.setOrientation(Orientation.VERTICAL);
    Tab githubTab = new Tab(GITHUB_TAB, new BorderPane(tables, actions, null, null, null));
    githubTab.setGraphic(TabIcons.github());
    TabPane views = new TabPane(githubTab);
    views.setId("workspace-tabs");
    views.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
    workspace.getItems().addAll(views, commands);
    workspace.setId("workspace-split");
    workspace.setOrientation(Orientation.VERTICAL);
    workspace.setDividerPositions(WORKSPACE_SHARE);
    stage.setTitle(TITLE);
    var shell = new BorderPane(workspace, menuBar, null, commandsToggleBar(), null);
    Scene scene = new Scene(shell, WIDTH, HEIGHT);
    mainScene = scene;
    applyTheme(scene);
    stage.setScene(scene);
    stage.show();
    loadRepos();
    prefetchOrganisationRepositories();
  }

  protected GitHubClient createGitHubClient(LoggingCommandRunner runner) {
    return new GhCliGitHubClient(runner);
  }

  protected CopilotClient createCopilotClient(LoggingCommandRunner runner) {
    return new AgentCliClient(settings, runner, runner);
  }

  private void showSettings() {
    if (workspace.getScene() == null) return;
    BorderPane shell = (BorderPane) workspace.getScene().getRoot();
    var preferences = new SettingsPane(settings, runner, runner, executor, () -> {
      copilot.stop();
      prefetchOrganisationRepositories(); refresh();
      applyTheme(mainScene);
      if (config != null) applyTheme(config.getScene());
    }, () -> shell.setCenter(workspace));
    Label title = new Label("Settings"); title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
    HBox bar = new HBox(title); bar.setPadding(new Insets(12, 20, 12, 20));
    bar.getStyleClass().add("settings-titlebar");
    shell.setCenter(new BorderPane(preferences, bar, null, null, null));
  }

  @Override
  public void stop() {
    stopped = true;
    if (startupReveal != null) startupReveal.stop();
    if (startupPreparation != null) startupPreparation.cancel(true);
    executor.shutdownNow();
    if (copilot != null) {
      copilot.stop();
    }
  }

  /** Opens the Copilot prompts window, or brings it to the front. */
  private void showConfig() {
    if (config == null) {
      prompts = new PromptsPane(templates, url -> getHostServices().showDocument(url));
      config = new Stage();
      config.setTitle(CONFIG_TITLE);
      Scene configScene = new Scene(prompts, CONFIG_WIDTH, CONFIG_HEIGHT);
      applyTheme(configScene);
      config.setScene(configScene);
    }
    prompts.reload();
    config.show();
    config.toFront();
  }

  private CheckMenuItem commandsMenuItem() {
    CheckMenuItem toggle = new CheckMenuItem(COMMANDS);
    toggle.setId("view-commands");
    toggle.setSelected(workspace.getItems().contains(commands));
    workspace.getItems().addListener((javafx.collections.ListChangeListener<Node>) change ->
        toggle.setSelected(workspace.getItems().contains(commands)));
    toggle.setOnAction(event -> setCommandsVisible(toggle.isSelected()));
    return toggle;
  }

  private void applyTheme(Scene scene) {
    if (scene == null) return;
    boolean dark = "Dark".equalsIgnoreCase(settings.get("theme", "Light"));
    String stylesheet = dark ? "dark.css" : STYLESHEET;
    System.setProperty("kingpr.theme", dark ? "Dark" : "Light");
    scene.getRoot().getStyleClass().remove("theme-dark");
    if (stylesheet.equals("dark.css")) scene.getRoot().getStyleClass().add("theme-dark");
    scene.getStylesheets().setAll(KingPrApp.class.getResource(stylesheet).toExternalForm());
    if (copilot != null) copilot.refreshTheme();
  }

  private HBox commandsToggleBar() {
    ToggleButton toggle = new ToggleButton("Commands");
    toggle.setId("commands-toggle");
    toggle.setGraphic(commandsIcon());
    toggle.setAccessibleText("Show or hide command window");
    toggle.setTooltip(new Tooltip("Show or hide command window"));
    toggle.getStyleClass().add("tool-window-tab");
    toggle.setSelected(workspace.getItems().contains(commands));
    workspace.getItems().addListener((javafx.collections.ListChangeListener<Node>) change ->
        toggle.setSelected(workspace.getItems().contains(commands)));
    toggle.setOnAction(event -> setCommandsVisible(toggle.isSelected()));
    HBox bar = new HBox(toggle);
    bar.getStyleClass().add("commands-footer");
    bar.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
    bar.setPadding(new Insets(0, 8, 0, 8));
    return bar;
  }

  private SVGPath commandsIcon() {
    SVGPath icon = new SVGPath();
    icon.setContent("M2 2h12v12H2z M4.5 5.5l2 2-2 2 M8 9.5h3");
    icon.setFill(null);
    icon.getStyleClass().add("commands-toggle-icon");
    icon.setStrokeWidth(1.3);
    icon.setStrokeLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
    icon.setStrokeLineJoin(javafx.scene.shape.StrokeLineJoin.ROUND);
    return icon;
  }

  private void setCommandsVisible(boolean visible) {
    if (visible) {
      if (!workspace.getItems().contains(commands)) workspace.getItems().add(commands);
      workspace.setDividerPositions(WORKSPACE_SHARE);
    } else {
      workspace.getItems().remove(commands);
      if (!workspace.getItems().isEmpty()) workspace.setDividerPositions(1.0);
    }
  }

  private void loadRepos() {
    List<String> args = commandLineArguments();
    reposFile = Path.of(args.isEmpty() ? appRoot.resolve("repos.txt").toString() : args.getFirst());
    try {
      track(Files.exists(reposFile) ? RepositoryList.load(reposFile) : List.of());
    } catch (UncheckedIOException e) {
      status.setText(e.getMessage());
    }
  }

  protected List<String> commandLineArguments() {
    return getParameters() == null ? List.of() : getParameters().getRaw();
  }

  /** Starts listing the organisation's repositories in the background, so the picker opens at once. */
  private void prefetchOrganisationRepositories() {
    organisationRepositories = CompletableFuture.supplyAsync(() -> service.organisationRepositories(settings.get("gh.organisation", "")),
        executor);
  }

  private void chooseRepositories() {
    CompletableFuture<List<String>> listing = organisationRepositories;
    prefetchOrganisationRepositories();
    if (listing.isDone() && !listing.isCompletedExceptionally()) {
      new RepositoryPicker(listing.join(), repos).showAndWait().ifPresent(this::save);
      return;
    }
    run(LOADING_REPOSITORIES, organisationRepositories::join, available -> {
      Platform.runLater(() -> new RepositoryPicker(available, repos).showAndWait().ifPresent(this::save));
      return REPOSITORIES_AVAILABLE.formatted(available.size());
    });
  }

  private void save(List<String> chosen) {
    try {
      RepositoryList.save(reposFile, chosen);
      track(chosen);
    } catch (UncheckedIOException e) {
      status.setText(e.getMessage());
    }
  }

  private void track(List<String> chosen) {
    repos = List.copyOf(chosen);
    rows.setAll(repos.stream().map(RepositoryRow::new).toList());
    rowsByRepo = rows.stream().collect(Collectors.toMap(RepositoryRow::repo, Function.identity()));
    refresh();
  }

  private void refresh() {
    refresh("");
  }

  private void refresh(String note) {
    loadRuns(repoTable.getSelectionModel().getSelectedItem());
    long generation = ++loadGeneration;
    pullRequests.clear();
    rows.forEach(RepositoryRow::reset);
    loadingRepos.clear();
    loadingRepos.addAll(repos);
    updatePullRequestPlaceholder();
    loadLatestMainRuns(generation);
    BiConsumer<String, List<PullRequest>> show = (repo, loaded) -> Platform.runLater(() -> {
      if (generation == loadGeneration) {
        loaded.forEach(this::add);
        loadingRepos.remove(repo);
        updatePullRequestPlaceholder();
      }
    });
    run("Loading pull requests…", () -> {
      try {
        return service.openPullRequests(repos, show);
      } finally {
        Platform.runLater(() -> {
          if (generation == loadGeneration) {
            loadingRepos.clear();
            updatePullRequestPlaceholder();
          }
        });
      }
    }, loaded -> loaded.size() + " open pull requests" + note);
  }

  private void loadLatestMainRuns(long generation) {
    rows.forEach(row -> {
      row.latestMainRunError().set(null);
      row.latestMainRunProperty().set(null);
      CompletableFuture.supplyAsync(() -> service.latestRun(row.repo(), MAIN_BRANCH), executor)
          .whenComplete((latest, error) -> Platform.runLater(() -> {
            if (generation == loadGeneration) {
              row.latestMainRunError().set(error == null ? null
                  : Objects.requireNonNullElse(error.getCause(), error).getMessage());
              row.latestMainRunProperty().set(error == null ? latest : Optional.empty());
            }
          }));
    });
  }

  private void updatePullRequestPlaceholder() {
    RepositoryRow selected = repoTable.getSelectionModel().getSelectedItem();
    prTable.setPlaceholder(selected == null ? new Label(SELECT_REPOSITORY)
        : loadingRepos.contains(selected.repo()) ? Marks.loading() : new Label(NO_PULL_REQUESTS));
  }

  private void add(PullRequest pullRequest) {
    pullRequests.add(pullRequest);
    rowsByRepo.get(pullRequest.repo()).add(pullRequest);
  }

  private void rebase(PullRequest pullRequest) {
    rebasing.add(pullRequest.url());
    prTable.refresh();
    status.setText("Rebasing #" + pullRequest.number() + "…");
    long generation = loadGeneration;
    background(() -> service.rebase(pullRequest), refreshed -> {
      rebasing.remove(pullRequest.url());
      if (generation == loadGeneration) {
        replace(refreshed);
      }
      status.setText("#" + refreshed.number() + " is now " + refreshed.state());
    }, error -> {
      rebasing.remove(pullRequest.url());
      prTable.refresh();
      status.setText("Rebase of #" + pullRequest.number() + " failed: " + error.getMessage());
    });
  }

  private void loadRuns(RepositoryRow selected) {
    long generation = ++runsGeneration;
    runs.clear();
    runTable.setPlaceholder(selected == null ? new Label(SELECT_REPOSITORY) : Marks.loading());
    if (selected == null) {
      return;
    }
    fetchRuns(selected.repo(), generation, MAX_RUN_POLLS);
  }

  private void fetchRuns(String repo, long generation, int pollsLeft) {
    boolean mainBranchOnly = mainOnly.isSelected();
    background(() -> mainBranchOnly ? service.recentRuns(repo, MAIN_BRANCH) : service.recentRuns(repo), loaded -> {
      if (generation != runsGeneration) {
        return;
      }
      runTable.setPlaceholder(new Label(NO_RUNS));
      if (!runs.equals(loaded)) {
        runs.setAll(loaded);
      }
      pollWhileActive(repo, generation, pollsLeft);
    }, error -> {
      if (generation == runsGeneration) {
        runTable.setPlaceholder(new Label(NO_RUNS));
        status.setText("Loading actions failed: " + error.getMessage());
        pollWhileActive(repo, generation, pollsLeft);
      }
    });
  }

  private void pollWhileActive(String repo, long generation, int pollsLeft) {
    if (pollsLeft == 0 || runs.stream().noneMatch(run -> run.result().active())) {
      return;
    }
    PauseTransition poll = new PauseTransition(RUNS_POLL_INTERVAL);
    poll.setOnFinished(event -> {
      if (generation == runsGeneration) {
        fetchRuns(repo, generation, pollsLeft - 1);
      }
    });
    poll.play();
  }


  private void replace(PullRequest refreshed) {
    pullRequests.replaceAll(pullRequest -> pullRequest.sameAs(refreshed) ? refreshed : pullRequest);
    recount(refreshed.repo());
  }

  private void recount(String repo) {
    RepositoryRow row = rowsByRepo.get(repo);
    row.reset();
    pullRequests.stream().filter(pullRequest -> pullRequest.repo().equals(repo)).forEach(row::add);
  }

  private <T> void run(String message, Supplier<T> work, Function<T, String> onSuccess) {
    status.setText(message);
    actions.setDisable(true);
    background(work, value -> {
      actions.setDisable(false);
      status.setText(onSuccess.apply(value));
    }, error -> {
      actions.setDisable(false);
      status.setText("Failed: " + error.getMessage());
    });
  }

  private static <T> void background(Supplier<T> work, Consumer<T> onSuccess, Consumer<Throwable> onFailure) {
    Task<T> task = new Task<>() {
      @Override
      protected T call() {
        return work.get();
      }
    };
    task.setOnSucceeded(event -> onSuccess.accept(task.getValue()));
    task.setOnFailed(event -> onFailure.accept(task.getException()));
    Thread thread = new Thread(task);
    thread.setDaemon(true);
    thread.start();
  }

  private static <T> SortedList<T> sorted(ObservableList<T> items, TableView<T> table) {
    SortedList<T> sortedItems = new SortedList<>(items);
    sortedItems.comparatorProperty().bind(table.comparatorProperty());
    return sortedItems;
  }

  private static Node button(String text, Runnable action) {
    Button button = new Button(text);
    button.setId(switch (text) {
      case "Repositories…" -> "github-repositories-button";
      case "Refresh" -> "github-refresh";
      default -> null;
    });
    button.setOnAction(event -> action.run());
    return button;
  }

  /** Adds icons opening the row's GitHub page in the browser and copying its link to the clipboard. */
  private <T> TableColumn<T, Object> linksColumn(Function<T, String> url) {
    TableColumn<T, Object> column = column(LINKS_COLUMN, url::apply);
    column.setSortable(false);
    column.setCellFactory(unused -> new TableCell<>() {
      private final Button open = iconButton(LinkIcons.external(), OPEN_IN_BROWSER);
      private final Button copy = iconButton(LinkIcons.copy(), COPY_LINK);
      private final HBox icons = new HBox(ICON_SPACING, open, copy);

      @Override
      protected void updateItem(Object url, boolean empty) {
        super.updateItem(url, empty);
        if (empty) {
          setGraphic(null);
          return;
        }
        open.setOnAction(event -> getHostServices().showDocument(String.valueOf(url)));
        copy.setOnAction(event -> copyToClipboard(String.valueOf(url)));
        setGraphic(icons);
      }
    });
    return column;
  }

  private static Button iconButton(Node icon, String tooltip) {
    Button button = new Button(null, icon);
    button.setStyle(ICON_BUTTON_STYLE);
    button.setTooltip(new Tooltip(tooltip));
    button.setFocusTraversable(false);
    return button;
  }

  private void copyToClipboard(String text) {
    ClipboardContent content = new ClipboardContent();
    content.putString(text);
    Clipboard.getSystemClipboard().setContent(content);
    status.setText(COPIED.formatted(text));
  }

  private TableColumn<PullRequest, Object> rebaseColumn() {
    TableColumn<PullRequest, Object> column = column("", PullRequest::state);
    column.setSortable(false);
    column.setCellFactory(unused -> new TableCell<>() {
      private final Button button = new Button(REBASE);

      @Override
      protected void updateItem(Object state, boolean empty) {
        super.updateItem(state, empty);
        if (empty || state != MergeState.BEHIND) {
          setGraphic(null);
          return;
        }
        PullRequest pullRequest = getTableView().getItems().get(getIndex());
        button.setDisable(rebasing.contains(pullRequest.url()));
        button.setOnAction(event -> rebase(pullRequest));
        setGraphic(button);
      }
    });
    return column;
  }

  private static <T> TableColumn<T, Object> relativeTimeColumn(String header, Function<T, Object> time) {
    TableColumn<T, Object> column = column(header, time);
    column.setCellFactory(unused -> new TableCell<>() {
      @Override
      protected void updateItem(Object started, boolean empty) {
        super.updateItem(started, empty);
        Instant instant = empty ? null : (Instant) started;
        setText(instant == null ? null : RelativeTime.describe(instant, Instant.now()));
        setTooltip(instant == null ? null : new Tooltip(STARTED_FORMAT.format(instant)));
      }
    });
    return column;
  }

  private RepositoryPrompt repositoryPrompt(RepositoryRow row) {
    Optional<WorkflowRun> latestMainRun = Optional.ofNullable(row.latestMainRunProperty().get()).flatMap(run -> run);
    return new RepositoryPrompt(row.summaryProperty().get(), latestMainRun, templates.template(PromptKind.REPOSITORY));
  }

  private RunPrompt runPrompt(WorkflowRun run) {
    return new RunPrompt(run, templates.template(PromptKind.RUN));
  }

  private void askCopilot(Object item, CopilotTopic topic) {
    copilot.ask(topic);
    askingAbout = item;
    details.getSelectionModel().select(copilotTab);
    refreshAskButtons();
  }

  private void refreshAskButtons() {
    repoTable.refresh();
    prTable.refresh();
    runTable.refresh();
  }

  /** Adds an Ask Copilot button to each row, which spins while Copilot answers about that row. */
  private <T> TableColumn<T, T> askCopilotColumn(Function<T, CopilotTopic> topic) {
    TableColumn<T, T> column = new TableColumn<>("");
    column.setSortable(false);
    column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue()));
    column.setCellFactory(unused -> new TableCell<>() {
      private final Button button = new Button();
      { button.textProperty().bind(Bindings.concat("Ask ", settings.agentProperty())); }
      private final ProgressIndicator spinner = Marks.spinner();

      @Override
      protected void updateItem(T item, boolean empty) {
        super.updateItem(item, empty);
        if (empty || item == null) {
          setGraphic(null);
          return;
        }
        button.setOnAction(event -> askCopilot(item, topic.apply(item)));
        setGraphic(item.equals(askingAbout) ? spinner : button);
      }
    });
    return column;
  }

  private static TableColumn<WorkflowRun, Object> resultColumn() {
    TableColumn<WorkflowRun, Object> column = column("Result", WorkflowRun::result);
    column.setCellFactory(unused -> new TableCell<>() {
      private final ProgressIndicator spinner = Marks.spinner();
      private final Label tick = Marks.tick();
      private final Label cross = Marks.cross();

      @Override
      protected void updateItem(Object result, boolean empty) {
        super.updateItem(result, empty);
        setText(empty ? null : ((CheckStatus) result).label());
        setGraphic(empty ? null : resultMark((CheckStatus) result, spinner, tick, cross));
      }
    });
    return column;
  }

  private static TableColumn<RepositoryRow, Optional<WorkflowRun>> latestMainRunColumn() {
    TableColumn<RepositoryRow, Optional<WorkflowRun>> column = new TableColumn<>("Main");
    column.setCellValueFactory(cell -> cell.getValue().latestMainRunProperty());
    column.setComparator(Comparator.nullsFirst(Comparator.comparing(latest -> latest.map(WorkflowRun::result)
        .map(CheckStatus::label).orElse(NO_MAIN_RUN))));
    column.setCellFactory(unused -> new TableCell<>() {
      private final ProgressIndicator spinner = Marks.spinner();
      private final Label tick = Marks.tick();
      private final Label cross = Marks.cross();

      @Override
      protected void updateItem(Optional<WorkflowRun> latest, boolean empty) {
        super.updateItem(latest, empty);
        String error = empty ? null : getTableView().getItems().get(getIndex()).latestMainRunError().get();
        WorkflowRun run = empty || latest == null ? null : latest.orElse(null);
        setText(empty || latest == null ? null : error != null ? MAIN_RUN_ERROR
            : run == null ? NO_MAIN_RUN : run.result().label());
        setGraphic(empty ? null : latest == null ? spinner
            : run == null ? null : resultMark(run.result(), spinner, tick, cross));
        setTooltip(error != null ? new Tooltip(error) : run == null ? null : new Tooltip(MAIN_RUN_LINE.formatted(
            run.workflow(), run.title(), RelativeTime.describe(run.started(), Instant.now()))));
      }
    });
    return column;
  }

  private static Node resultMark(CheckStatus result, Node spinner, Node tick, Node cross) {
    return result == CheckStatus.RUNNING ? spinner
        : result == CheckStatus.PASSED ? tick
        : result == CheckStatus.FAILED ? cross : null;
  }

  private static TableColumn<PullRequest, Object> reviewColumn() {
    TableColumn<PullRequest, Object> column = column("Review", PullRequest::review);
    column.setCellFactory(unused -> new TableCell<>() {
      private final Label tick = Marks.tick();
      private final Label cross = Marks.cross();

      @Override
      protected void updateItem(Object review, boolean empty) {
        super.updateItem(review, empty);
        setText(empty ? null : String.valueOf(review));
        setGraphic(empty ? null : review == ReviewDecision.APPROVED ? tick
            : review == ReviewDecision.REVIEW_REQUIRED ? cross : null);
      }
    });
    return column;
  }

  private static TableColumn<PullRequest, Object> checksColumn() {
    TableColumn<PullRequest, Object> column = column("Checks", PullRequest::checksSummary);
    column.setPrefWidth(CHECKS_COLUMN_WIDTH);
    column.setCellFactory(unused -> new TableCell<>() {
      private final Label tick = Marks.tick();
      private final Label cross = Marks.cross();

      @Override
      protected void updateItem(Object summary, boolean empty) {
        super.updateItem(summary, empty);
        PullRequest pullRequest = empty ? null : getTableView().getItems().get(getIndex());
        setText(empty ? null : String.valueOf(summary));
        setGraphic(pullRequest == null ? null : pullRequest.failing() ? cross
            : pullRequest.passing() ? tick : null);
        setTooltip(pullRequest == null || pullRequest.checks().isEmpty() ? null : new Tooltip(
            pullRequest.checks().stream().map(KingPrApp::describe).collect(Collectors.joining(LINE_BREAK))));
      }
    });
    return column;
  }

  private static String describe(Check check) {
    return CHECK_LINE.formatted(check.name(), check.status().label());
  }

  private static TableColumn<RepositoryRow, Object> summaryColumn(
      String header, Function<RepositorySummary, Object> value) {
    TableColumn<RepositoryRow, Object> column = new TableColumn<>(header);
    column.setCellValueFactory(cell -> Bindings.createObjectBinding(
        () -> value.apply(cell.getValue().summaryProperty().get()), cell.getValue().summaryProperty()));
    return column;
  }

  private static <T> TableColumn<T, Object> column(String header, Function<T, Object> value) {
    TableColumn<T, Object> column = new TableColumn<>(header);
    column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(value.apply(cell.getValue())));
    return column;
  }
}
