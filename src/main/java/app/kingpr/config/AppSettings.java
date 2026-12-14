package app.kingpr.config;

import java.nio.file.*;
import java.io.*;
import java.util.*;
import javafx.beans.property.*;

/** Non-secret preferences. Authentication remains in each CLI's own credential store. */
public final class AppSettings {
  public static final Path ROOT = Path.of(System.getProperty("user.home"), ".king-pr");
  private static final Path LEGACY_ROOT = Path.of(System.getProperty("user.home"), ".buildmon");
  private final Path file;
  private final Properties values = new Properties();
  private final StringProperty agent = new SimpleStringProperty("Copilot");
  public static Path defaultRoot() {
    if (Files.notExists(ROOT) && Files.isDirectory(LEGACY_ROOT)) {
      try {
        Files.move(LEGACY_ROOT, ROOT);
      } catch (IOException ignored) {
        return LEGACY_ROOT;
      }
    }
    return ROOT;
  }
  public AppSettings(Path file) { this.file = file; }
  public synchronized void load() throws IOException {
    if (Files.exists(file)) try (var in = Files.newInputStream(file)) { values.load(in); }
    agent.set(get("agent", "Copilot"));
  }
  public synchronized String get(String key, String fallback) { return values.getProperty(key, fallback); }
  public synchronized void save(Map<String,String> changes) throws IOException {
    Properties next = new Properties(); next.putAll(values); next.putAll(changes);
    Files.createDirectories(file.getParent());
    Path temp = Files.createTempFile(file.getParent(), "settings-", ".tmp");
    try {
      try (var out = Files.newOutputStream(temp)) { next.store(out, "King PR settings (no credentials)"); }
      try { Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
      catch (AtomicMoveNotSupportedException e) { Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING); }
      values.clear(); values.putAll(next); agent.set(get("agent", "Copilot"));
    } finally { Files.deleteIfExists(temp); }
  }
  public StringProperty agentProperty() { return agent; }
  public String agent() { return agent.get(); }
  public String executable() { return get("agent.path", agent().toLowerCase(Locale.ROOT)); }
}
