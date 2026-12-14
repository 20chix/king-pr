package app.kingpr.ui;

import app.kingpr.command.CommandEntry;
import app.kingpr.command.CommandHistory;
import app.kingpr.command.CommandStatus;
import java.time.Duration;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Function;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.Priority;
import javafx.scene.shape.SVGPath;

/** Live list of the commands run in the background, with the selected command's output. */
class CommandsPane extends BorderPane {

  private static final int MAX_ENTRIES = 200;
  private static final double COMMAND_COLUMN_WIDTH = 450;
  private static final double TABLE_SHARE = 0.6;
  private static final String NO_COMMANDS = "No commands run yet";
  private static final String SECONDS = "%.1fs";
  private static final double MILLIS_PER_SECOND = 1000.0;
  private static final DateTimeFormatter STARTED_FORMAT =
      DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());

  private final ObservableList<CommandEntry> entries = FXCollections.observableArrayList();
  private final CommandHistory history = new CommandHistory(entries, MAX_ENTRIES);

  /** Creates the empty pane. */
  CommandsPane() {
    this(() -> { });
  }

  CommandsPane(Runnable minimise) {
    var title = new Label("Commands");
    var spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);
    var minimiseButton = new Button();
    minimiseButton.setId("commands-minimise");
    minimiseButton.setGraphic(minimiseIcon());
    minimiseButton.setTooltip(new Tooltip("Minimise command window"));
    minimiseButton.setAccessibleText("Minimise command window");
    minimiseButton.getStyleClass().add("toolwindow-minimise");
    minimiseButton.setOnAction(event -> minimise.run());
    var toolbar = new HBox(8, title, spacer, minimiseButton);
    toolbar.getStyleClass().add("commands-toolbar");
    setTop(toolbar);

    TableView<CommandEntry> table = new TableView<>(entries);
    table.setId("command-history");
    TableColumn<CommandEntry, Object> command = column("Command", CommandEntry::command);
    command.setPrefWidth(COMMAND_COLUMN_WIDTH);
    table.getColumns().addAll(List.of(command, statusColumn(),
        column("Started", entry -> STARTED_FORMAT.format(entry.started())),
        column("Duration", CommandsPane::duration)));
    table.setPlaceholder(new Label(NO_COMMANDS));
    TextArea output = new TextArea();
    output.setId("command-output");
    output.setEditable(false);
    table.getSelectionModel().selectedItemProperty().addListener((observable, previous, selected) ->
        output.setText(selected == null ? null : selected.output()));
    var split = new SplitPane(table, output);
    split.setDividerPositions(TABLE_SHARE);
    setCenter(split);
  }

  private static SVGPath minimiseIcon() {
    var icon = new SVGPath();
    icon.setContent("M2 8h12");
    icon.setFill(null);
    icon.getStyleClass().add("commands-minimise-icon");
    icon.setStrokeWidth(2);
    icon.setStrokeLineCap(javafx.scene.shape.StrokeLineCap.SQUARE);
    return icon;
  }

  /** Shows a new or updated entry; safe to call from any thread. */
  void show(CommandEntry entry) {
    Platform.runLater(() -> history.apply(entry));
  }

  private static String duration(CommandEntry entry) {
    Duration duration = entry.duration();
    return duration == null ? null : SECONDS.formatted(duration.toMillis() / MILLIS_PER_SECOND);
  }

  private static TableColumn<CommandEntry, Object> statusColumn() {
    TableColumn<CommandEntry, Object> column = column("Status", CommandEntry::status);
    column.setCellFactory(unused -> new TableCell<>() {
      private final ProgressIndicator spinner = Marks.spinner();
      private final Label tick = Marks.tick();
      private final Label cross = Marks.cross();

      @Override
      protected void updateItem(Object status, boolean empty) {
        super.updateItem(status, empty);
        setGraphic(empty ? null : status == CommandStatus.RUNNING ? spinner
            : status == CommandStatus.SUCCEEDED ? tick : cross);
      }
    });
    return column;
  }

  private static TableColumn<CommandEntry, Object> column(String header, Function<CommandEntry, Object> value) {
    TableColumn<CommandEntry, Object> column = new TableColumn<>(header);
    column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(value.apply(cell.getValue())));
    return column;
  }
}
