package app.kingpr.copilot;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** {@link PromptTemplates} kept as {@code <root>/<kind>.md}, written from the default the first time. */
public class FilePromptTemplates implements PromptTemplates {

  private final Path root;

  /** Creates the store under the root folder. */
  public FilePromptTemplates(Path root) {
    this.root = root;
  }

  @Override
  public PromptTemplate template(PromptKind kind) {
    Path file = file(kind);
    try {
      if (Files.notExists(file)) {
        save(kind, kind.defaultTemplate());
      }
      return new PromptTemplate(Files.readString(file));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  @Override
  public void save(PromptKind kind, PromptTemplate template) {
    try {
      Files.createDirectories(root);
      Files.writeString(file(kind), template.text());
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  @Override
  public String location(PromptKind kind) {
    return file(kind).toString();
  }

  private Path file(PromptKind kind) {
    return root.resolve(kind.fileName());
  }
}
