package app.kingpr.ui;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;

/** Renders Markdown into a styled, self-contained HTML page with raw HTML escaped. */
final class MarkdownPage {

  private static final String STYLESHEET = "copilot.css";
  private static final String PAGE = "<!DOCTYPE html><html><head><meta charset=\"utf-8\"><style>%s</style></head>"
      + "<body>%s</body></html>";
  private static final Parser PARSER = Parser.builder().build();
  private static final HtmlRenderer RENDERER = HtmlRenderer.builder().escapeHtml(true).sanitizeUrls(true).build();
  private static final ObjectMapper JSON = new ObjectMapper();
  /** Replaces the body, staying at the end if the reader was there. */
  private static final String UPDATE = "(function(html){var end=window.innerHeight+window.scrollY"
      + ">=document.body.scrollHeight-%d;document.body.innerHTML=html;"
      + "if(end){window.scrollTo(0,document.body.scrollHeight);}})(%s)";
  private static final int AT_END_PIXELS = 40;

  private MarkdownPage() {
  }

  /** Returns the Markdown as a styled HTML page. */
  static String render(String markdown) {
    return page(RENDERER.render(PARSER.parse(markdown)));
  }

  /** Wraps trusted HTML in the styled page. */
  static String page(String body) {
    return PAGE.formatted(stylesheet(), body);
  }

  static String retheme(String page) {
    return page.replaceFirst("(?s)<style>.*?</style>", java.util.regex.Matcher.quoteReplacement(
        "<style>" + stylesheet() + "</style>"));
  }

  /** Returns a script showing the Markdown in a page already rendered, without reloading it. */
  static String update(String markdown) {
    try {
      return UPDATE.formatted(AT_END_PIXELS, JSON.writeValueAsString(RENDERER.render(PARSER.parse(markdown))));
    } catch (JsonProcessingException e) {
      throw new IllegalStateException(e);
    }
  }

  private static String stylesheet() {
    String selected = "Dark".equalsIgnoreCase(System.getProperty("kingpr.theme", "Light"))
        ? "copilot-dark.css" : STYLESHEET;
    try (InputStream css = MarkdownPage.class.getResourceAsStream(selected)) {
      return new String(css.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
