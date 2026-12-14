package app.kingpr.copilot;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FilePromptTemplatesTest {

  @TempDir
  Path root;

  @Test
  void writesTheDefaultToAnMdFileTheFirstTime() throws IOException {
    PromptTemplate template = new FilePromptTemplates(root).template(PromptKind.RUN);

    assertEquals(PromptKind.RUN.defaultTemplate(), template);
    assertEquals(PromptKind.RUN.defaultTemplate().text(), Files.readString(root.resolve("run.md")));
  }

  @Test
  void savesAnEditedTemplateAndResetsItToTheDefault() {
    FilePromptTemplates templates = new FilePromptTemplates(root);

    templates.save(PromptKind.RUN, new PromptTemplate("What happened in {{url}}?"));
    assertEquals(new PromptTemplate("What happened in {{url}}?"), templates.template(PromptKind.RUN));

    templates.reset(PromptKind.RUN);
    assertEquals(PromptKind.RUN.defaultTemplate(), templates.template(PromptKind.RUN));
  }

  @Test
  void readsATemplateEditedOutsideTheApp() throws IOException {
    FilePromptTemplates templates = new FilePromptTemplates(root);
    templates.template(PromptKind.PULL_REQUEST);

    Files.writeString(root.resolve("pull-request.md"), "Edited {{title}}");

    assertEquals(new PromptTemplate("Edited {{title}}"), templates.template(PromptKind.PULL_REQUEST));
  }
}
