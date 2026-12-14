package app.kingpr.ui;

import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;

/** Coloured ticks, crosses and spinners shared by the tables. */
final class Marks {

  private static final String TICK = "✔";
  private static final String TICK_STYLE = "-fx-text-fill: #16a34a; -fx-font-weight: bold;";
  private static final String CROSS = "✖";
  private static final String CROSS_STYLE = "-fx-text-fill: #dc2626; -fx-font-weight: bold;";
  private static final double SPINNER_SIZE = 14;
  private static final double LOADING_SPINNER_SIZE = 40;

  private Marks() {
  }

  /** Returns a green tick. */
  static Label tick() {
    return mark(TICK, TICK_STYLE);
  }

  /** Returns a red cross. */
  static Label cross() {
    return mark(CROSS, CROSS_STYLE);
  }

  /** Returns a small spinner that fits in a table cell. */
  static ProgressIndicator spinner() {
    ProgressIndicator spinner = new ProgressIndicator();
    spinner.setPrefSize(SPINNER_SIZE, SPINNER_SIZE);
    return spinner;
  }

  /** Returns a large spinner for a loading placeholder. */
  static ProgressIndicator loading() {
    ProgressIndicator spinner = new ProgressIndicator();
    spinner.setMaxSize(LOADING_SPINNER_SIZE, LOADING_SPINNER_SIZE);
    return spinner;
  }

  private static Label mark(String symbol, String style) {
    Label label = new Label(symbol);
    label.setStyle(style);
    return label;
  }
}
