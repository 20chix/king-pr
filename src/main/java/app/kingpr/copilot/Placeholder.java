package app.kingpr.copilot;

/** Names of the {@code {{placeholders}}} prompt templates may use. */
public final class Placeholder {

  public static final String REPO = "repo";
  public static final String URL = "url";
  public static final String OPEN_PULL_REQUESTS = "openPullRequests";
  public static final String READY_TO_MERGE = "readyToMerge";
  public static final String BEHIND = "behind";
  public static final String BLOCKED = "blocked";
  public static final String CONFLICTS = "conflicts";
  public static final String DEPENDABOT = "dependabot";
  public static final String LATEST_MAIN_RUN = "latestMainRun";
  public static final String NUMBER = "number";
  public static final String TITLE = "title";
  public static final String AUTHOR = "author";
  public static final String BRANCH = "branch";
  public static final String STATE = "state";
  public static final String REVIEW = "review";
  public static final String CHECKS = "checks";
  public static final String RUN_ID = "runId";
  public static final String WORKFLOW = "workflow";
  public static final String EVENT = "event";
  public static final String RESULT = "result";

  private Placeholder() {
  }
}
