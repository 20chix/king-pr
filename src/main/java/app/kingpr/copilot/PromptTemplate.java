package app.kingpr.copilot;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A prompt with {@code {{placeholder}}} slots. */
public record PromptTemplate(String text) {

  /** Matches {@code {{name}}}, capturing the name. */
  public static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(\\w+)}}");
  private static final String SLOT = "{{%s}}";

  /** Returns the text with each known placeholder replaced by its value, in one pass. */
  public String fill(Map<String, String> values) {
    return PLACEHOLDER.matcher(text).replaceAll(match ->
        Matcher.quoteReplacement(values.getOrDefault(match.group(1), match.group())));
  }

  /** Returns how a placeholder is written, e.g. {@code {{logs}}}. */
  public static String slot(String placeholder) {
    return SLOT.formatted(placeholder);
  }
}
