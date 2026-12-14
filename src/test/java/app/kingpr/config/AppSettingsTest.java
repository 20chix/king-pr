package app.kingpr.config;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
class AppSettingsTest {
 @TempDir Path directory;
 @Test void persistsPreferencesWithoutOverwritingUnrelatedSettings() throws Exception {
  Path file=directory.resolve("settings.properties"); var settings=new AppSettings(file);
  settings.load(); assertEquals("Copilot",settings.agent());
  settings.save(Map.of("gh.host","github.example.com","agent","Claude","agent.path","/a path/claude"));
  settings.save(Map.of("gh.organisation","team"));
  var reopened=new AppSettings(file); reopened.load();
  assertEquals("Claude",reopened.agent()); assertEquals("/a path/claude",reopened.executable());
  assertEquals("github.example.com",reopened.get("gh.host",""));
 }
 @Test void reportsUnreadableSettingsInsteadOfOverwritingThem() throws Exception {
  var settings=new AppSettings(directory); assertThrows(java.io.IOException.class,settings::load);
 }
}
