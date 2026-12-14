package app.kingpr.copilot;
import app.kingpr.config.AppSettings;
import app.kingpr.github.*;
import app.kingpr.model.RepositorySummary;
import app.kingpr.model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class AgentCliClientTest {
 @TempDir Path directory;
 @Test void keepsPromptAndExecutableAsSingleArgumentsForEveryProvider() {
  for(String provider:List.of("Claude","Codex","Gemini","Copilot")) {
   var command=AgentCliClient.command(provider,"/a path/agent","question $(anything); \"quoted\"");
   assertEquals("/a path/agent",command.getFirst()); assertTrue(command.contains("question $(anything); \"quoted\""));
   assertFalse(command.contains("--yolo")); assertFalse(command.contains("--dangerously-skip-permissions"));
  }
 }
 @Test void gathersEvidenceAndReplaysConversationThroughSelectedProvider() throws Exception {
  var settings=new AppSettings(directory.resolve("settings")); settings.save(Map.of("agent","Claude","agent.path","my-claude"));
  List<List<String>> streamed=new ArrayList<>(); List<List<String>> read=new ArrayList<>();
  var client=new AgentCliClient(settings,(command,line)->{streamed.add(command);line.accept("answer");return new RunningCommand(){public void waitFor(){}public void stop(){}};}, command->{read.add(command);return "evidence";});
  var topic=new RepositoryPrompt(RepositorySummary.empty("team/repo"),Optional.empty(),PromptKind.REPOSITORY.defaultTemplate());
  StringBuilder answer=new StringBuilder(); var listener=new CopilotListener(){public void text(String text){answer.append(text);}public void activity(String activity){}};
  client.followUp(topic,"session","Previous answer\nLatest question",listener).waitFor();
  assertEquals(2,read.size()); assertEquals("my-claude",streamed.getFirst().getFirst());
  assertTrue(read.stream().anyMatch(command -> command.containsAll(List.of("pr", "list", "-R", "team/repo"))));
  assertTrue(read.stream().anyMatch(command -> command.containsAll(List.of("run", "list", "-R", "team/repo"))));
  String prompt=streamed.getFirst().get(2); assertTrue(prompt.contains("evidence")); assertTrue(prompt.contains("Previous answer\nLatest question")); assertEquals("answer\n",answer.toString());
 }
 @Test void collectsFailedActionsLogsAndPullRequestReviewEvidence() throws Exception {
  var settings = new AppSettings(directory.resolve("settings"));
  List<List<String>> read = new ArrayList<>();
  var client = new AgentCliClient(settings, (command, line) -> new RunningCommand() {
    public void waitFor() { }
    public void stop() { }
  }, command -> { read.add(command); return "GitHub evidence"; });
  var run = new WorkflowRun("team/repo", 77, "CI", "CI failed", "main", "push", CheckStatus.FAILED,
      java.time.Instant.EPOCH, "https://github.com/team/repo/actions/runs/77");
  client.ask(new RunPrompt(run, PromptKind.RUN.defaultTemplate()), "run", new CopilotListener() {
    public void text(String text) { }
    public void activity(String activity) { }
  }).waitFor();
  assertEquals(List.of("gh", "run", "view", "77", "-R", "team/repo", "--log-failed"), read.getFirst());
  read.clear();
  var pr = new PullRequest("team/repo", 31, "Fix workflow", "qa", MergeState.BLOCKED,
      ReviewDecision.REVIEW_REQUIRED, List.of(), java.time.Instant.EPOCH, "fix-ci");
  client.ask(new PullRequestPrompt(pr, PromptKind.PULL_REQUEST.defaultTemplate()), "pr", new CopilotListener() {
    public void text(String text) { }
    public void activity(String activity) { }
  }).waitFor();
  assertTrue(read.stream().anyMatch(command -> command.containsAll(List.of("pr", "view", "31", "-R", "team/repo"))));
  assertTrue(read.stream().anyMatch(command -> command.containsAll(List.of("pr", "diff", "31", "-R", "team/repo"))));
 }
}
