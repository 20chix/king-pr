package app.kingpr.model;

/** Something that belongs to an {@code owner/repo} repository. */
public interface RepositoryRef {

  /** Separator between owner and repository name. */
  String OWNER_SEPARATOR = "/";

  /** Format of a repository's GitHub page. */

  /** Returns the full {@code owner/repo}. */
  String repo();

  /** Returns the repository name without its owner. */
  default String repoName() {
    return repo().substring(repo().indexOf(OWNER_SEPARATOR) + 1);
  }

  /** Returns the repository's GitHub page. */
  default String repoUrl() {
    return "https://" + System.getProperty("kingpr.gh.host", "github.com") + "/" + repo();
  }
}
