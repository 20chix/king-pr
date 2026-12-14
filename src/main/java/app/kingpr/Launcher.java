package app.kingpr;

/** Native launcher entry point; JavaFX is loaded from the bundled dependencies. */
public final class Launcher {
  private Launcher() { }
  public static void main(String[] args) {
    System.setProperty("apple.awt.application.name", "King PR");
    System.setProperty("com.apple.mrj.application.apple.menu.about.name", "King PR");
    javafx.application.Application.launch(app.kingpr.ui.KingPrApp.class, args);
  }
}
