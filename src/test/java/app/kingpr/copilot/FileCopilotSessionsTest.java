package app.kingpr.copilot;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileCopilotSessionsTest {

  private static final String ARCHIVE = "test/project/api";
  private static final Instant MORNING = Instant.parse("2026-10-30T09:00:00Z");
  private static final Instant NOON = Instant.parse("2026-10-30T12:00:00Z");

  @TempDir
  Path root;

  @Test
  void listsTheSavedSessionsOfAnArchiveNewestFirst() {
    FileCopilotSessions sessions = new FileCopilotSessions(root);
    CopilotSession morning = new CopilotSession("id-1", MORNING, "**OOMKilled**: raise the limit");
    CopilotSession noon = new CopilotSession("id-2", NOON, "Image tag missing");

    sessions.save(ARCHIVE, morning);
    sessions.save(ARCHIVE, noon);
    sessions.save("test/project/other", new CopilotSession("id-3", NOON, "Other app"));

    assertEquals(List.of(noon, morning), sessions.list(ARCHIVE));
  }

  @Test
  void savingASessionAgainKeepsItsLatestChat() {
    FileCopilotSessions sessions = new FileCopilotSessions(root);
    sessions.save(ARCHIVE, new CopilotSession("id-1", MORNING, "Summary"));

    sessions.save(ARCHIVE, new CopilotSession("id-1", MORNING, "Summary\n\n> **You:** why?\n\nBecause"));

    assertEquals(List.of(new CopilotSession("id-1", MORNING, "Summary\n\n> **You:** why?\n\nBecause")),
        sessions.list(ARCHIVE));
  }

  @Test
  void listsNoSessionsForAnArchiveNeverSaved() {
    assertEquals(List.of(), new FileCopilotSessions(root).list(ARCHIVE));
  }
}
