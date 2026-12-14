package app.kingpr.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class RepositoryListTest {

  @Test
  void parsesOneRepositoryPerLineSkippingBlanksCommentsAndDuplicates() {
    String content = """
        # charger manager
        example-org/api-service
        example-org/api-service

          example-org/api-proxy \s
        """;

    assertEquals(List.of(
        "example-org/api-service",
        "example-org/api-proxy"), RepositoryList.parse(content));
  }

  @Test
  void formatsRepositoriesSoTheyParseBack() {
    List<String> repos = List.of("example-org/repo-a", "example-org/repo-b");

    assertEquals(repos, RepositoryList.parse(RepositoryList.format(repos)));
  }
}
