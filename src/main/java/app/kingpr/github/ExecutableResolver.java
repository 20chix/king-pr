package app.kingpr.github;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;

/** Resolves CLI tools for desktop-launched apps, whose PATH may differ from a terminal's PATH. */
public final class ExecutableResolver {
  private static final List<Path> COMMON_DIRECTORIES = List.of(
      Path.of("/opt/homebrew/bin"),
      Path.of("/usr/local/bin"),
      Path.of("/opt/local/bin"),
      Path.of("/Applications/Docker.app/Contents/Resources/bin"),
      Path.of("/usr/bin"), Path.of("/bin"));

  private ExecutableResolver() { }

  public static String resolve(String executable) {
    Path requested = Path.of(executable);
    if (requested.isAbsolute() || executable.contains("/")) {
      Path candidate = requested.toAbsolutePath().normalize();
      if (isExecutable(candidate)) return candidate.toString();
      throw missing(executable, List.of(candidate.getParent()));
    }
    var directories = new LinkedHashSet<Path>();
    String path = System.getenv("PATH");
    if (path != null) for (String entry : path.split(java.io.File.pathSeparator)) {
      if (!entry.isBlank()) directories.add(Path.of(entry));
    }
    directories.addAll(COMMON_DIRECTORIES);
    directories.addAll(userDirectories());
    for (Path directory : directories) {
      Path candidate = directory.resolve(executable).toAbsolutePath().normalize();
      if (isExecutable(candidate)) return candidate.toString();
    }
    throw missing(executable, new ArrayList<>(directories));
  }

  private static List<Path> userDirectories() {
    Path home = Path.of(System.getProperty("user.home"));
    var directories = new ArrayList<>(List.of(home.resolve(".local/bin"), home.resolve(".volta/bin"),
        home.resolve(".bun/bin"), home.resolve(".npm-global/bin"), home.resolve("bin")));
    Path nodeVersions = home.resolve(".nvm/versions/node");
    if (Files.isDirectory(nodeVersions)) {
      try (var versions = Files.list(nodeVersions)) {
        versions.filter(Files::isDirectory).sorted(Comparator.comparing(Path::toString).reversed())
            .map(version -> version.resolve("bin")).forEach(directories::add);
      } catch (java.io.IOException ignored) {
        // Keep resolving from the inherited PATH and standard install directories.
      }
    }
    return directories;
  }

  private static boolean isExecutable(Path path) {
    return Files.isRegularFile(path) && Files.isExecutable(path);
  }

  private static CommandException missing(String executable, List<Path> searched) {
    String paths = searched.stream().map(Path::toString).distinct().collect(java.util.stream.Collectors.joining(", "));
    return new CommandException("Could not find executable '" + executable + "'. Set its full path in King PR Settings. Searched: " + paths);
  }
}
