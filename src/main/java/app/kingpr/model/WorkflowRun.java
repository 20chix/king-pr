package app.kingpr.model;

import java.time.Instant;

/** A GitHub Actions workflow run of a repository. */
public record WorkflowRun(String repo, long id, String workflow, String title, String branch, String event,
    CheckStatus result, Instant started, String url) implements RepositoryRef {
}
