package app.kingpr.config;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Repositories to manage, read from a plain-text file with one {@code owner/repo} per line. */
public final class RepositoryList {

  private static final String COMMENT_PREFIX = "#";
  private static final String HEADER =
      COMMENT_PREFIX + " Tracked repositories, one owner/repo per line. Edit here or via the Repositories button.";
  private static final String NEWLINE = "\n";

  private RepositoryList() {
  }

  /** Parses repositories, skipping blank lines, comments and duplicates. */
  public static List<String> parse(String content) {
    return content.lines()
        .map(String::strip)
        .filter(line -> !line.isEmpty() && !line.startsWith(COMMENT_PREFIX))
        .distinct()
        .toList();
  }

  /** Formats repositories as file content that {@link #parse} reads back. */
  public static String format(List<String> repos) {
    return Stream.concat(Stream.of(HEADER), repos.stream()).collect(Collectors.joining(NEWLINE, "", NEWLINE));
  }

  /** Saves repositories to a file. */
  public static void save(Path file, List<String> repos) {
    try {
      Files.writeString(file, format(repos));
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot write repository list " + file, e);
    }
  }

  /** Loads repositories from a file. */
  public static List<String> load(Path file) {
    try {
      return parse(Files.readString(file));
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot read repository list " + file, e);
    }
  }
}
