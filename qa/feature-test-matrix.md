# King PR QA matrix

Run with Java 21:

```sh
mvn test
mvn -Pe2e test
```

| Area | Automated coverage | Manual release check |
|---|---|---|
| GitHub connection | Configured `gh` executable, connection diagnostics, repository selection and pull request loading | Authenticate to a real GitHub account and confirm organisation access |
| Pull requests | Merge/review/check summaries, sorting, selection, rebase state and AI context | Confirm permissions on a non-production test repository before using rebase |
| GitHub Actions | Recent run listing, status rendering and active run polling | Confirm failed run logs are accessible to the signed-in account |
| AI assistant | Provider selection, executable check, streamed output, cancellation and saved follow-up context | Sign in to each CLI and verify its provider policy and account |
| Settings and startup | Apply/OK, theme, command panel and splash flow | Check native macOS menu and app identity on a packaged build |

Tests use fake command responses and temporary settings; they do not contact GitHub or AI providers.
