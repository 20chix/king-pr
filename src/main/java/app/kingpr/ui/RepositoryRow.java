package app.kingpr.ui;

import app.kingpr.model.PullRequest;
import app.kingpr.model.RepositorySummary;
import app.kingpr.model.WorkflowRun;
import app.kingpr.model.RepositoryRef;
import java.util.Optional;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;

/** Table row for one repository whose summary updates in place, keeping selection stable. */
class RepositoryRow implements RepositoryRef {

  private final String repo;
  private final ObjectProperty<RepositorySummary> summary = new SimpleObjectProperty<>();
  private final ObjectProperty<Optional<WorkflowRun>> latestMainRun = new SimpleObjectProperty<>();
  private final ObjectProperty<String> latestMainRunError = new SimpleObjectProperty<>();

  /** Creates a row with an empty summary. */
  RepositoryRow(String repo) {
    this.repo = repo;
    reset();
  }

  @Override
  public String repo() {
    return repo;
  }

  /** Returns the observable summary. */
  ObjectProperty<RepositorySummary> summaryProperty() {
    return summary;
  }

  /** Returns the observable latest main branch run, null while loading. */
  ObjectProperty<Optional<WorkflowRun>> latestMainRunProperty() {
    return latestMainRun;
  }

  /** Returns why the latest main branch run could not be loaded, null if it loaded. */
  ObjectProperty<String> latestMainRunError() {
    return latestMainRunError;
  }

  /** Clears the summary. */
  void reset() {
    summary.set(RepositorySummary.empty(repo));
  }

  /** Counts a loaded pull request. */
  void add(PullRequest pullRequest) {
    summary.set(summary.get().add(pullRequest));
  }
}
