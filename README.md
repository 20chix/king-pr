# King PR

King PR is a desktop command center focused on GitHub pull requests and GitHub Actions failures, with a configurable AI assistant to explain what needs attention. Built with Java 21 and JavaFX.

## Run

Install Java 21+, Maven, and the [GitHub CLI](https://cli.github.com/). Sign in with `gh auth login`, then run:

```sh
mvn javafx:run
```

Choose repositories with **Repositories…**. The GitHub view summarizes open PRs, review and merge state, checks, Dependabot activity, and the latest main branch run. Select a repository to inspect its pull requests and Actions history. Active runs refresh automatically.

## GitHub and AI settings

Open **Settings → Connections…** from the macOS menu bar or application menu.

- **GitHub:** configure the `gh` executable, hostname, optional CLI config directory, and optional organisation. Leave organisation blank to discover all accessible repositories. **Test GitHub connection** runs `gh --version` and `gh api user --jq .login` with the current values. Authentication remains in the GitHub CLI credential store or inherited environment variables.
- **AI tools:** choose Copilot, Claude, Codex or Gemini, set its executable, and test that it runs. Sign in through that CLI first. The **Ask …** actions update to match your selected assistant.
- **Appearance:** choose Light or Dark. Apply saves settings and keeps the page open; OK saves and returns to the workspace.

King PR gathers GitHub evidence before asking your assistant: repository summaries and recent runs, PR details, reviews, checks and diffs, or failed Actions logs. Responses stream into the AI assistant tab. Evidence can include private repository content; it is sent to the provider you selected. Provider subscriptions and usage charges are separate from King PR. Follow-ups retain the conversation context, and **Stop** cancels a running provider process.

Claude runs with built-in and MCP tools disabled. Gemini uses a generated deny-all tool policy. Copilot disables shell and write tools. Codex uses its read-only sandbox. Provider credentials, local CLI configuration, extensions and approval settings remain managed by each provider CLI.

Prompt templates are editable through **Settings → AI prompts…** and stored in `~/.king-pr/prompts/`. Chats and preferences are stored in `~/.king-pr/`.

## Workspace

**View → Commands** toggles the command panel; its checkmark shows whether it is visible. The **Commands** tool-window tab at the bottom left also toggles it. The command panel records recent GitHub and AI CLI commands with timing and output.

## Development

```sh
mvn test
mvn -Pe2e test
```

The headless JavaFX suite exercises the GitHub workspace, settings, streamed AI output, prompts and startup using fake service responses. See [the QA coverage matrix](qa/feature-test-matrix.md).

Code is under `src/main/java/app/kingpr`. Existing `~/.buildmon` preferences and sessions migrate to `~/.king-pr` at first launch when the new data folder does not exist.

On macOS, `./scripts/package-macos.sh` creates `target/macos-<timestamp>/King PR.app`, including its own Java runtime and icon. The bundle is unsigned; signing and notarization are needed for public macOS distribution.
