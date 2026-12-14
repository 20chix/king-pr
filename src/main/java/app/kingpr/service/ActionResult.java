package app.kingpr.service;

import app.kingpr.model.PullRequest;
import java.util.List;
import java.util.Map;

/** Outcome of a batch action: pull requests acted on and failures with their reason. */
public record ActionResult(List<PullRequest> succeeded, Map<PullRequest, String> failures) {
}
