package app.kingpr.copilot;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class PromptKindTest {

  private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(\\w+)}}");

  @ParameterizedTest
  @EnumSource(PromptKind.class)
  void defaultTemplateUsesEveryPlaceholderOfItsKindAndNoOthers(PromptKind kind) {
    Matcher used = PLACEHOLDER.matcher(kind.defaultTemplate().text());

    assertEquals(kind.placeholders(), used.results().map(match -> match.group(1)).collect(Collectors.toSet()));
  }
}
