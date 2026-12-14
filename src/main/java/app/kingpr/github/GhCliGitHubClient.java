package app.kingpr.github;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import app.kingpr.model.Check;
import app.kingpr.model.CheckStatus;
import app.kingpr.model.MergeState;
import app.kingpr.model.PullRequest;
import app.kingpr.model.ReviewDecision;
import app.kingpr.model.WorkflowRun;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/** {@link GitHubClient} backed by the {@code gh} CLI and its existing login. */
public class GhCliGitHubClient implements GitHubClient {

  private static final String GH = "gh";
  private static final String API = "api";
  private static final String PR = "pr";
  private static final String REPO_FLAG = "-R";
  private static final String GRAPHQL = "graphql";
  private static final String FIELD_FLAG = "-F";
  private static final String RAW_FIELD_FLAG = "-f";
  private static final String JQ_FLAG = "--jq";
  private static final String ORGANISATION_FIELD = "organisation=";
  private static final String ACTIVE_REPOS_QUERY = "query=query($organisation: String!, $endCursor: String) { "
      + "organization(login: $organisation) { repositories(first: 100, after: $endCursor, isArchived: false) { "
      + "nodes { nameWithOwner } pageInfo { hasNextPage endCursor } } } }";
  private static final String NAMES = ".data.organization.repositories.nodes[].nameWithOwner";
  private static final String PAGINATE_FLAG = "--paginate";
  private static final String LIST = "list";
  private static final String VIEW = "view";
  private static final String STATE_FLAG = "--state";
  private static final String OPEN = "open";
  private static final String LIMIT_FLAG = "--limit";
  private static final String MAX_OPEN_PULL_REQUESTS = "1000";
  private static final String JSON_FLAG = "--json";
  private static final String FIELDS =
      "number,title,author,mergeStateStatus,reviewDecision,statusCheckRollup,createdAt,headRefName";
  private static final String RUN = "run";
  private static final String MAX_RUNS = "30";
  private static final String LATEST_RUN = "1";
  private static final String BRANCH_FLAG = "--branch";
  private static final String RUN_FIELDS =
      "databaseId,workflowName,displayTitle,headBranch,event,status,conclusion,createdAt,url";
  private static final String RUN_ID = "databaseId";
  private static final String WORKFLOW = "workflowName";
  private static final String DISPLAY_TITLE = "displayTitle";
  private static final String BRANCH = "headBranch";
  private static final String EVENT = "event";
  private static final String CREATED_AT = "createdAt";
  private static final String URL = "url";
  private static final String HEAD_REF = "headRefName";
  private static final String NUMBER = "number";
  private static final String TITLE = "title";
  private static final String AUTHOR = "author";
  private static final String MERGE_STATE = "mergeStateStatus";
  private static final String REVIEW = "reviewDecision";
  private static final String CHECKS = "statusCheckRollup";
  private static final String CHECK_NAME = "name";
  private static final String STATUS_CONTEXT = "context";
  private static final String CONCLUSION = "conclusion";
  private static final String STATUS_STATE = "state";
  private static final String RUN_STATUS = "status";
  private static final String LOGIN = "login";
  private static final String GHOST_AUTHOR = "ghost";

  private final CommandRunner runner;
  private final ObjectMapper mapper = new ObjectMapper();

  /** Creates a client running {@code gh} through the given runner. */
  public GhCliGitHubClient(CommandRunner runner) {
    this.runner = runner;
  }

  @Override
  public List<String> organisationRepositories(String organisation) {
    if (organisation.isBlank()) {
      return runner.run(List.of(GH, API, "user/repos?per_page=100", "--paginate", "--jq",
          ".[] | select(.archived == false) | .full_name")).lines().filter(line -> !line.isBlank()).distinct().sorted().toList();
    }
    return runner.run(List.of(GH, API, GRAPHQL, PAGINATE_FLAG, FIELD_FLAG, ORGANISATION_FIELD + organisation,
            RAW_FIELD_FLAG, ACTIVE_REPOS_QUERY, JQ_FLAG, NAMES))
        .lines().filter(line -> !line.isBlank()).sorted().toList();
  }

  @Override
  public List<PullRequest> openPullRequests(String repo) {
    JsonNode list = parse(runner.run(List.of(GH, PR, LIST, REPO_FLAG, repo, STATE_FLAG, OPEN,
        LIMIT_FLAG, MAX_OPEN_PULL_REQUESTS, JSON_FLAG, FIELDS)));
    return stream(list).map(node -> pullRequest(repo, node)).toList();
  }

  @Override
  public PullRequest refresh(PullRequest pullRequest) {
    String repo = pullRequest.repo();
    return pullRequest(repo, parse(runner.run(List.of(GH, PR, VIEW,
        String.valueOf(pullRequest.number()), REPO_FLAG, repo, JSON_FLAG, FIELDS))));
  }

  @Override
  public List<WorkflowRun> recentRuns(String repo) {
    return runs(repo, MAX_RUNS);
  }

  @Override
  public List<WorkflowRun> recentRuns(String repo, String branch) {
    return runs(repo, MAX_RUNS, BRANCH_FLAG, branch);
  }

  @Override
  public Optional<WorkflowRun> latestRun(String repo, String branch) {
    return runs(repo, LATEST_RUN, BRANCH_FLAG, branch).stream().findFirst();
  }

  private List<WorkflowRun> runs(String repo, String limit, String... filters) {
    List<String> command = new ArrayList<>(List.of(GH, RUN, LIST, REPO_FLAG, repo, LIMIT_FLAG, limit,
        JSON_FLAG, RUN_FIELDS));
    command.addAll(List.of(filters));
    JsonNode runs = parse(runner.run(command));
    return stream(runs).map(node -> new WorkflowRun(repo, node.get(RUN_ID).asLong(), node.path(WORKFLOW).asText(),
        node.path(DISPLAY_TITLE).asText(), node.path(BRANCH).asText(), node.path(EVENT).asText(),
        CheckStatus.fromGitHub(outcome(node, RUN_STATUS)),
        Instant.parse(node.get(CREATED_AT).asText()), node.path(URL).asText())).toList();
  }

  private static PullRequest pullRequest(String repo, JsonNode node) {
    return new PullRequest(repo, node.get(NUMBER).asInt(), node.get(TITLE).asText(),
        node.path(AUTHOR).path(LOGIN).asText(GHOST_AUTHOR),
        MergeState.fromGitHub(node.path(MERGE_STATE).asText(null)),
        ReviewDecision.fromGitHub(node.path(REVIEW).asText(null)),
        stream(node.path(CHECKS)).map(GhCliGitHubClient::check).toList(),
        Instant.parse(node.get(CREATED_AT).asText()), node.path(HEAD_REF).asText());
  }

  private static Check check(JsonNode node) {
    String name = node.has(CHECK_NAME) ? node.get(CHECK_NAME).asText() : node.path(STATUS_CONTEXT).asText();
    String progressField = node.has(CONCLUSION) ? RUN_STATUS : STATUS_STATE;
    return new Check(name, CheckStatus.fromGitHub(outcome(node, progressField)));
  }

  private static String outcome(JsonNode node, String progressField) {
    String conclusion = node.path(CONCLUSION).asText();
    return conclusion.isEmpty() ? node.path(progressField).asText() : conclusion;
  }

  @Override
  public void rebase(PullRequest pullRequest) {
    runPr("update-branch", pullRequest, "--rebase");
  }

  @Override
  public void merge(PullRequest pullRequest) {
    runPr("merge", pullRequest, "--squash", "--delete-branch");
  }

  private void runPr(String subcommand, PullRequest pullRequest, String... flags) {
    List<String> command = new ArrayList<>(List.of(GH, PR, subcommand,
        String.valueOf(pullRequest.number())));
    command.addAll(List.of(flags));
    command.addAll(List.of(REPO_FLAG, pullRequest.repo()));
    runner.run(command);
  }

  private static Stream<JsonNode> stream(JsonNode array) {
    return StreamSupport.stream(array.spliterator(), false);
  }

  private JsonNode parse(String json) {
    try {
      return mapper.readTree(json);
    } catch (JsonProcessingException e) {
      throw new CommandException("Unexpected GitHub response", e);
    }
  }
}
