package app.kingpr.copilot;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** {@link CopilotSessions} saved as {@code <root>/<archive>/<started>_<id>.md} Markdown files. */
public class FileCopilotSessions implements CopilotSessions {

  private static final DateTimeFormatter STARTED =
      DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH-mm-ss'Z'").withZone(ZoneOffset.UTC);
  private static final String SEPARATOR = "_";
  private static final String EXTENSION = ".md";

  private final Path root;

  /** Creates the store under the root folder. */
  public FileCopilotSessions(Path root) {
    this.root = root;
  }

  @Override
  public void save(String archive, CopilotSession session) {
    Path folder = root.toAbsolutePath().resolve(archive).normalize();
    if (!folder.startsWith(root.toAbsolutePath().normalize())) throw new IllegalArgumentException("Invalid chat archive");
    try {
      Files.createDirectories(folder);
      Files.writeString(folder.resolve(STARTED.format(session.started()) + SEPARATOR + session.id() + EXTENSION),
          session.chat());
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  @Override
  public List<CopilotSession> list(String archive) {
    Path folder = root.toAbsolutePath().resolve(archive).normalize();
    if (!folder.startsWith(root.toAbsolutePath().normalize())) throw new IllegalArgumentException("Invalid chat archive");
    if (!Files.isDirectory(folder)) {
      return List.of();
    }
    try (Stream<Path> files = Files.list(folder)) {
      return files.filter(file -> file.getFileName().toString().endsWith(EXTENSION))
          .sorted(Comparator.comparing(Path::getFileName).reversed())
          .map(FileCopilotSessions::read).toList();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static CopilotSession read(Path file) {
    String name = file.getFileName().toString();
    String stem = name.substring(0, name.length() - EXTENSION.length());
    int separator = stem.indexOf(SEPARATOR);
    try {
      return new CopilotSession(stem.substring(separator + 1),
          STARTED.parse(stem.substring(0, separator), Instant::from), Files.readString(file));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
