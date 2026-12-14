package app.kingpr.ui;

import javafx.scene.Node;
import javafx.scene.shape.SVGPath;

/** Small icons for opening a link in the browser and copying it, from GitHub's Octicons. */
final class LinkIcons {

  private static final String LINK_EXTERNAL = "M3.75 2h3.5a.75.75 0 0 1 0 1.5h-3.5a.25.25 0 0 0-.25.25v8.5c0 "
      + ".138.112.25.25.25h8.5a.25.25 0 0 0 .25-.25v-3.5a.75.75 0 0 1 1.5 0v3.5A1.75 1.75 0 0 1 12.25 14h-8.5A1.75 "
      + "1.75 0 0 1 2 12.25v-8.5C2 2.784 2.784 2 3.75 2Zm6.854-1h4.146a.25.25 0 0 1 .25.25v4.146a.25.25 0 0 1-.427"
      + ".177L13.03 4.03 9.28 7.78a.751.751 0 0 1-1.042-.018.751.751 0 0 1-.018-1.042l3.75-3.75-1.543-1.543A.25.25 "
      + "0 0 1 10.604 1Z";
  private static final String COPY = "M0 6.75C0 5.784.784 5 1.75 5h1.5a.75.75 0 0 1 0 1.5h-1.5a.25.25 0 0 0-.25"
      + ".25v7.5c0 .138.112.25.25.25h7.5a.25.25 0 0 0 .25-.25v-1.5a.75.75 0 0 1 1.5 0v1.5A1.75 1.75 0 0 1 9.25 16h-7.5"
      + "A1.75 1.75 0 0 1 0 14.25Zm5-5C5 .784 5.784 0 6.75 0h7.5C15.216 0 16 .784 16 1.75v7.5A1.75 1.75 0 0 1 14.25 "
      + "11h-7.5A1.75 1.75 0 0 1 5 9.25Zm1.75-.25a.25.25 0 0 0-.25.25v7.5c0 .138.112.25.25.25h7.5a.25.25 0 0 0 "
      + ".25-.25v-7.5a.25.25 0 0 0-.25-.25Z";
  private LinkIcons() {
  }

  /** Returns an arrow leaving a box. */
  static Node external() {
    return path(LINK_EXTERNAL);
  }

  /** Returns two overlapping sheets. */
  static Node copy() {
    return path(COPY);
  }

  private static SVGPath path(String content) {
    SVGPath path = new SVGPath();
    path.setContent(content);
    path.getStyleClass().add("link-icon");
    return path;
  }
}
