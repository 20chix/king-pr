package app.kingpr.ui;

import app.kingpr.model.RepositoryRef;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.CheckBoxListCell;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/** Dialog to tick which organisation repositories are tracked. */
class RepositoryPicker extends Dialog<List<String>> {

  private static final String TITLE = "Tracked repositories";
  private static final String SEARCH_PROMPT = "Filter repositories";
  private static final double SPACING = 8;
  private static final double LIST_HEIGHT = 450;

  private final Map<String, BooleanProperty> tickedByRepo = new LinkedHashMap<>();

  /** Creates the picker with the available repositories, ticking those already tracked. */
  RepositoryPicker(List<String> available, Collection<String> tracked) {
    Set<String> trackedSet = Set.copyOf(tracked);
    available.forEach(repo -> tickedByRepo.put(repo, new SimpleBooleanProperty(trackedSet.contains(repo))));

    FilteredList<String> visible = new FilteredList<>(FXCollections.observableArrayList(available));
    TextField search = new TextField();
    search.setPromptText(SEARCH_PROMPT);
    search.textProperty().addListener((observable, previous, text) ->
        visible.setPredicate(repo -> name(repo).contains(text.strip())));

    ListView<String> list = new ListView<>(visible);
    list.setCellFactory(CheckBoxListCell.forListView(tickedByRepo::get, new StringConverter<>() {
      @Override
      public String toString(String repo) {
        return name(repo);
      }

      @Override
      public String fromString(String name) {
        return name;
      }
    }));
    list.setPrefHeight(LIST_HEIGHT);

    setTitle(TITLE);
    getDialogPane().setContent(new VBox(SPACING, search, list));
    getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
    setResultConverter(button -> button == ButtonType.OK ? ticked() : null);
  }

  private static String name(String repo) {
    return repo;
  }

  private List<String> ticked() {
    return tickedByRepo.entrySet().stream()
        .filter(entry -> entry.getValue().get())
        .map(Map.Entry::getKey)
        .toList();
  }
}
