package app.kingpr.copilot;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;

/** What Copilot can be asked about, each with its own editable prompt template. */
public enum PromptKind {

  REPOSITORY("GitHub repository", "repository", Set.of(Placeholder.REPO, Placeholder.URL, Placeholder.OPEN_PULL_REQUESTS, Placeholder.READY_TO_MERGE, Placeholder.BEHIND, Placeholder.BLOCKED,
      Placeholder.CONFLICTS, Placeholder.DEPENDABOT, Placeholder.LATEST_MAIN_RUN)),
  PULL_REQUEST("GitHub pull request", "pull-request", Set.of(Placeholder.REPO, Placeholder.NUMBER, Placeholder.TITLE, Placeholder.AUTHOR, Placeholder.BRANCH, Placeholder.STATE, Placeholder.REVIEW, Placeholder.CHECKS,
      Placeholder.URL)),
  RUN("GitHub Actions run", "run", Set.of(Placeholder.REPO, Placeholder.RUN_ID, Placeholder.WORKFLOW, Placeholder.TITLE, Placeholder.BRANCH, Placeholder.EVENT, Placeholder.RESULT, Placeholder.URL));

  private static final String EXTENSION = ".md";
  private static final String DEFAULTS = "prompts/";

  private final String label;
  private final String name;
  private final Set<String> placeholders;

  PromptKind(String label, String name, Set<String> placeholders) {
    this.label = label;
    this.name = name;
    this.placeholders = placeholders;
  }

  /** Returns the name shown in the prompts page. */
  public String label() {
    return label;
  }

  /** Returns the template's file name, e.g. {@code run.md}. */
  public String fileName() {
    return name + EXTENSION;
  }

  /** Returns the placeholders this kind fills. */
  public Set<String> placeholders() {
    return placeholders;
  }

  /** Returns the built-in template. */
  public PromptTemplate defaultTemplate() {
    try (InputStream text = PromptKind.class.getResourceAsStream(DEFAULTS + fileName())) {
      return new PromptTemplate(new String(text.readAllBytes(), StandardCharsets.UTF_8));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  @Override
  public String toString() {
    return label;
  }
}
