package app.kingpr.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MarkdownPageTest {

  @Test
  void rendersHeadingsListsAndCode() {
    String html = MarkdownPage.render("""
        ## Root cause
        - `npm ci` failed
        ```
        exit code 1
        ```""");

    assertTrue(html.contains("<h2>Root cause</h2>"));
    assertTrue(html.contains("<li><code>npm ci</code> failed</li>"));
    assertTrue(html.contains("<pre><code>exit code 1"));
  }

  @Test
  void showsRawHtmlInTheAnswerAsText() {
    String html = MarkdownPage.render("<script>alert(1)</script>");

    assertFalse(html.contains("<script>"));
    assertTrue(html.contains("&lt;script&gt;"));
  }

  @Test
  void wrapsTheAnswerInAStyledPage() {
    String html = MarkdownPage.render("Done");

    assertTrue(html.startsWith("<!DOCTYPE html>"));
    assertTrue(html.contains("<style>"));
    assertTrue(html.contains("<p>Done</p>"));
  }

  @Test
  void updatesALoadedPageInPlaceWithTheAnswerSafelyQuoted() {
    String script = MarkdownPage.update("[run](https://a.b)\n\n**done**</script>");

    assertTrue(script.contains("innerHTML"), script);
    assertTrue(script.contains("<strong>done</strong>"), script);
    assertTrue(script.contains("href=\\\"https://a.b\\\""), script);
    assertFalse(script.contains("<style>"), script);
    assertFalse(script.contains("</script>"), script);
  }
}
