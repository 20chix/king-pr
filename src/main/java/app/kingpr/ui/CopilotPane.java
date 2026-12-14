package app.kingpr.ui;

import app.kingpr.copilot.CopilotClient;
import app.kingpr.copilot.CopilotListener;
import app.kingpr.copilot.CopilotSession;
import app.kingpr.copilot.CopilotSessions;
import app.kingpr.copilot.CopilotTopic;
import app.kingpr.github.CommandStoppedException;
import app.kingpr.github.RunningCommand;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.concurrent.Task;
import javafx.concurrent.Worker;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.util.Duration;

/** Streams Copilot's investigation of one topic at a time and takes follow-up questions. */
class CopilotPane extends BorderPane {

  private static final double SPACING = 8;
  private static final String ASKING = "Asking AI assistant about %s…";
  private static final String GATHERING = "Gathering events and logs of %s for AI assistant…";
  private static final String NOT_ASKED = "Could not ask AI assistant about %s: %s";
  private static final String STARTING = "Starting AI assistant…";
  private static final String NO_ACTIVITY = "";
  private static final Duration RENDER_EVERY = Duration.millis(150);
  private static final String ANSWERED = "AI assistant on %s";
  private static final String FAILED = "AI assistant failed on %s: %s";
  private static final String STOPPED = "Stopped asking AI assistant about %s";
  private static final String STOP = "Stop";
  private static final String ASK = "Ask";
  private static final String QUESTION_PROMPT = "Ask AI assistant a follow-up…";
  private static final String QUESTION = "%n%n---%n%n> **You:** %s%n%n";
  private static final String OPEN = "Open";
  private static final String SCROLL_TO_END = "window.scrollTo(0, document.body.scrollHeight)";
  private static final String PAGE_SCHEME = "about:";
  private static final String HISTORY_PROMPT = "Past chats";
  private static final String PAST = "Past chat on %s";
  private static final String NOT_SAVED = "%s (not saved: %s)";
  private static final DateTimeFormatter STARTED =
      DateTimeFormatter.ofPattern("EEE d MMM HH:mm").withZone(ZoneId.systemDefault());

  private final CopilotClient client;
  private final CopilotSessions sessions;
  private final ComboBox<CopilotSession> history = new ComboBox<>();
  private final Consumer<String> openUrl;
  private final Label heading;
  private final ProgressIndicator spinner = Marks.spinner();
  private final Button stop = new Button(STOP);
  private final Hyperlink open = new Hyperlink(OPEN);
  private final Label detail = new Label();
  private final Label activity = new Label();
  private final ReadOnlyBooleanWrapper busy = new ReadOnlyBooleanWrapper();
  private final PauseTransition renderLater = new PauseTransition(RENDER_EVERY);
  private final WebView answer = new WebView();
  private final TextField question = new TextField();
  private final BooleanProperty canFollowUp = new SimpleBooleanProperty();
  private final StringBuilder markdown = new StringBuilder();
  private boolean renderScheduled;
  private RunningCommand current;
  private CopilotTopic topic;
  private String sessionId;
  private Instant started;
  private CopilotTopic browsing;
  private long asking;

  /** Creates an idle pane showing {@code idle}, asking Copilot through the client and saving chats to sessions. */
  CopilotPane(CopilotClient client, CopilotSessions sessions, Consumer<String> openUrl, String idle) {
    this.client = client;
    this.sessions = sessions;
    this.openUrl = openUrl;
    heading = new Label(idle);
    stop.setOnAction(event -> stop());
    activity.getStyleClass().add("assistant-activity");
    renderLater.setOnFinished(event -> {
      renderScheduled = false;
      renderInPlace();
    });
    open.setVisible(false);
    showRunning(false);
    WebEngine engine = answer.getEngine();
    engine.locationProperty().addListener((unused, before, location) -> openExternally(location));
    engine.getLoadWorker().stateProperty().addListener((unused, before, state) -> {
      if (state == Worker.State.SUCCEEDED) {
        engine.executeScript(SCROLL_TO_END);
      }
    });
    render();
    historyPicker();
    answer.setId("copilot-answer");
    HBox header = new HBox(SPACING, spinner, heading, detail, activity, open, stop, history);
    header.setAlignment(Pos.CENTER_LEFT);
    header.setPadding(new Insets(SPACING));
    setTop(header);
    setCenter(answer);
    setBottom(followUpBar());
  }

  /** Stops any current investigation and asks Copilot about the topic, in a new session. */
  void ask(CopilotTopic asked) {
    stop();
    topic = asked;
    browsing = asked;
    sessionId = UUID.randomUUID().toString();
    started = Instant.now();
    reloadHistory();
    markdown.setLength(0);
    question.clear();
    render();
    detail.setText(asked.detail());
    open.setOnAction(event -> openUrl.accept(asked.url()));
    open.setVisible(asked.url() != null);
    String session = sessionId;
    start(listener -> client.ask(asked, session, listener));
  }

  /** Shows that the evidence about {@code title} is being gathered before asking. */
  void gathering(String title) {
    stop();
    asking++;
    markdown.setLength(0);
    render();
    heading.setText(GATHERING.formatted(title));
    detail.setText(NO_ACTIVITY);
    open.setVisible(false);
    showRunning(true);
    stop.setDisable(true);
  }

  /** Shows that gathering the evidence about {@code title} failed. */
  void notAsked(String title, String reason) {
    heading.setText(NOT_ASKED.formatted(title, reason));
    showRunning(false);
  }

  /** Returns whether Copilot is being asked, including gathering the evidence first. */
  ReadOnlyBooleanProperty busyProperty() {
    return busy.getReadOnlyProperty();
  }

  void refreshTheme() {
    render();
  }

  /** Lists the topic's past chats to pick from, without asking anything. */
  void browse(CopilotTopic topic) {
    browsing = topic;
    reloadHistory();
  }

  /** Stops the current question, if any. */
  void stop() {
    if (current != null) {
      current.stop();
      current = null;
    }
  }

  private void historyPicker() {
    history.setPromptText(HISTORY_PROMPT);
    history.managedProperty().bind(history.visibleProperty());
    history.setVisible(false);
    history.disableProperty().bind(busy);
    history.setButtonCell(new SessionCell());
    history.setCellFactory(unused -> new SessionCell());
    history.setOnAction(event -> reopen(history.getValue()));
  }

  private void reopen(CopilotSession past) {
    if (past == null || past.id().equals(sessionId)) {
      return;
    }
    topic = browsing;
    sessionId = past.id();
    started = past.started();
    markdown.setLength(0);
    markdown.append(past.chat());
    heading.setText(PAST.formatted(topic.title()));
    detail.setText(topic.detail());
    open.setVisible(false);
    showRunning(false);
    render();
  }

  private void reloadHistory() {
    String archive = browsing == null ? null : browsing.archive();
    history.setVisible(archive != null);
    history.getItems().setAll(archive == null ? List.of() : sessions.list(archive));
    history.getItems().stream().filter(past -> past.id().equals(sessionId)).findFirst()
        .ifPresentOrElse(history::setValue, () -> history.setValue(null));
  }

  private void save() {
    String archive = topic.archive();
    if (archive == null || markdown.isEmpty()) {
      return;
    }
    try {
      sessions.save(archive, new CopilotSession(sessionId, started, markdown.toString()));
      reloadHistory();
    } catch (UncheckedIOException e) {
      heading.setText(NOT_SAVED.formatted(heading.getText(), e.getMessage()));
    }
  }

  /** Shows a past chat by when it started. */
  private static class SessionCell extends ListCell<CopilotSession> {
    @Override
    protected void updateItem(CopilotSession past, boolean empty) {
      super.updateItem(past, empty);
      setText(empty || past == null ? HISTORY_PROMPT : STARTED.format(past.started()));
    }
  }

  private HBox followUpBar() {
    question.setPromptText(QUESTION_PROMPT);
    question.disableProperty().bind(canFollowUp.not());
    question.setOnAction(event -> followUp());
    Button ask = new Button(ASK);
    ask.disableProperty().bind(canFollowUp.not().or(Bindings.createBooleanBinding(
        () -> question.getText().isBlank(), question.textProperty())));
    ask.setOnAction(event -> followUp());
    HBox.setHgrow(question, Priority.ALWAYS);
    HBox bar = new HBox(SPACING, question, ask);
    bar.setAlignment(Pos.CENTER_LEFT);
    bar.setPadding(new Insets(SPACING));
    return bar;
  }

  private void followUp() {
    String text = question.getText().strip();
    if (!canFollowUp.get() || text.isEmpty()) {
      return;
    }
    question.clear();
    markdown.append(QUESTION.formatted(text));
    render();
    String session = sessionId;
    CopilotTopic asked = topic;
    String conversation = markdown.toString();
    start(listener -> client.followUp(asked, session, client instanceof app.kingpr.copilot.AgentCliClient ? conversation : text, listener));
  }

  private void start(Function<CopilotListener, RunningCommand> asker) {
    String title = topic.title();
    long id = ++asking;
    heading.setText(ASKING.formatted(title));
    showRunning(true);
    activity.setText(STARTING);
    try {
      current = asker.apply(new CopilotListener() {
        @Override
        public void text(String text) {
          Platform.runLater(() -> {
            if (id == asking) {
              markdown.append(text);
              scheduleRender();
            }
          });
        }

        @Override
        public void activity(String doing) {
          Platform.runLater(() -> {
            if (id == asking) {
              activity.setText(doing);
            }
          });
        }
      });
    } catch (RuntimeException e) {
      finish(id, failure(title, e));
      return;
    }
    RunningCommand running = current;
    Task<Void> task = new Task<>() {
      @Override
      protected Void call() {
        running.waitFor();
        return null;
      }
    };
    task.setOnSucceeded(event -> finish(id, ANSWERED.formatted(title)));
    task.setOnFailed(event -> finish(id, failure(title, task.getException())));
    Thread thread = new Thread(task);
    thread.setDaemon(true);
    thread.start();
  }

  private static String failure(String title, Throwable error) {
    return error instanceof CommandStoppedException
        ? STOPPED.formatted(title)
        : FAILED.formatted(title, Objects.requireNonNullElse(error.getMessage(), error.toString()));
  }

  private void finish(long id, String text) {
    if (id == asking) {
      current = null;
      heading.setText(text);
      showRunning(false);
      renderInPlace();
      save();
    }
  }

  private void scheduleRender() {
    if (!renderScheduled) {
      renderScheduled = true;
      renderLater.playFromStart();
    }
  }

  /** Shows the answer so far without reloading the page, so it does not flicker or jump while streaming. */
  private void renderInPlace() {
    WebEngine engine = answer.getEngine();
    if (engine.getLoadWorker().getState() == Worker.State.SUCCEEDED) {
      engine.executeScript(MarkdownPage.update(markdown.toString()));
    } else {
      render();
    }
  }

  private void render() {
    renderLater.stop();
    renderScheduled = false;
    answer.getEngine().loadContent(MarkdownPage.render(markdown.toString()));
  }

  /** Opens a clicked link in the browser and keeps the answer on screen. */
  private void openExternally(String location) {
    if (location != null && !location.isEmpty() && !location.startsWith(PAGE_SCHEME)) {
      openUrl.accept(location);
      Platform.runLater(this::render);
    }
  }

  private void showRunning(boolean running) {
    busy.set(running);
    activity.setText(NO_ACTIVITY);
    spinner.setVisible(running);
    stop.setDisable(!running);
    canFollowUp.set(!running && sessionId != null);
  }
}
