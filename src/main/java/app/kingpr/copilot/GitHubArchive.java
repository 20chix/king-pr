package app.kingpr.copilot;

/** Where a repository's Copilot chats are saved. */
final class GitHubArchive {

  private static final String ARCHIVE = "github/%s";

  private GitHubArchive() {
  }

  /** Returns the archive of {@code owner/repo}. */
  static String of(String repo) {
    return ARCHIVE.formatted(repo);
  }
}
