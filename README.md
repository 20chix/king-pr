# King PR

King PR is a desktop command center for reviewing GitHub pull requests and investigating GitHub Actions failures. It brings repository health, pull requests, CI runs, command history, and your chosen AI coding assistant into one workspace.

Built with Java 21 and JavaFX. GitHub access uses the GitHub CLI (`gh`), and the AI assistant can use Copilot, Claude, Codex, or Gemini.

## Screenshots

### Pull request workspace

The repository table summarizes open PRs, review readiness, merge state, Dependabot activity, and the latest main branch run. Select a repository to see its pull requests and checks.

![King PR workspace with demo repositories and pull requests](screenshots/king-pr-workspace.png)

### GitHub Actions

Review workflow runs by repository, inspect their status, and ask your selected assistant to help investigate a failure.

![King PR Actions tab with sample CI runs](screenshots/king-pr-actions.png)

## Features

### GitHub workspace

- Track repositories available to your GitHub CLI account, or filter the list to an organisation.
- Compare open pull requests and counts for ready, behind, blocked, conflicted, and Dependabot updates.
- See each repository’s latest main branch workflow result.
- Review pull request title, author, age, state, review decision, and check results.
- Open repositories, pull requests, and workflow runs in GitHub.
- Rebase a pull request branch from its row when GitHub allows the update.
- Browse recent GitHub Actions runs by repository, with an option to show only main branch runs.
- Refresh repository and pull request data; active workflow runs are polled for updates.

### AI assistant

- Choose Copilot, Claude, Codex, or Gemini through the provider’s local CLI.
- Ask about a repository, pull request, or workflow run, including failed Actions logs.
- Watch answers stream into the AI assistant tab; ask follow-up questions in the same conversation or stop a running request.
- Reopen saved conversations and edit or reset the repository, pull request, and run prompt templates.

### Settings and command history

- Configure the GitHub CLI executable, hostname, organisation filter, and optional CLI config directory.
- Test GitHub connectivity and test whether the selected AI CLI runs.
- Apply or save settings, and switch between light and dark appearance.
- Show or hide the command panel and inspect recent GitHub and AI commands, their status, timing, and output.
- Keep preferences, prompt templates, and conversations in the local `~/.king-pr/` directory.

### Build and distribution

- Run the desktop app from source with Java 21 and Maven.
- Build a self-contained macOS app bundle with the included packaging script.
- Publish the Maven artifact to GitHub Packages on pushes to `main`.

To try the workspace with sample data, select the public [backend](https://github.com/20chix/king-pr-backend), [frontend](https://github.com/20chix/king-pr-frontend), [API](https://github.com/20chix/king-pr-api), [ingestors](https://github.com/20chix/king-pr-ingestors), [docs](https://github.com/20chix/king-pr-docs), [worker](https://github.com/20chix/king-pr-worker), or [infrastructure](https://github.com/20chix/king-pr-infra) demo repository. Each has a sample pull request and a passing Demo CI workflow.

## Run from source

There is no desktop installer yet. Clone the source from GitHub:

```sh
git clone https://github.com/20chix/king-pr.git
cd king-pr
```

Then run King PR from that source checkout:

1. Install a Java 21 JDK, [Apache Maven](https://maven.apache.org/install.html), and the [GitHub CLI](https://cli.github.com/).
2. Open a terminal in the `king-pr` project folder and sign in to GitHub:

   ```sh
   gh auth login
   ```

3. Start the app:

   ```sh
   mvn javafx:run
   ```

The first screen opens the GitHub workspace. Choose **Repositories…** to pick repositories your GitHub account can access. Select one to see its pull requests and Actions runs. King PR refreshes the workspace and keeps active run status up to date.

The GitHub features only need Java, Maven, the GitHub CLI, and a `gh` login. To use **Ask …**, install and sign in to one supported AI CLI—Copilot, Claude, Codex, or Gemini—then select it under **Settings → Connections… → AI tools** and check its executable path.

## GitHub and AI settings

Open **Settings → Connections…** from the macOS menu bar or application menu.

- **GitHub:** configure the `gh` executable, hostname, optional CLI config directory, and optional organisation. Leave organisation blank to discover all accessible repositories. **Test GitHub connection** runs `gh --version` and `gh api user --jq .login` with the current values. Authentication remains in the GitHub CLI credential store or inherited environment variables.
- **AI tools:** choose Copilot, Claude, Codex or Gemini, set its executable, and test that it runs. Sign in through that CLI first. The **Ask …** actions update to match your selected assistant.
- **Appearance:** choose Light or Dark. Apply saves settings and keeps the page open; OK saves and returns to the workspace.

King PR gathers GitHub evidence before asking your assistant: repository summaries and recent runs, PR details, reviews, checks and diffs, or failed Actions logs. Responses stream into the AI assistant tab. Evidence can include private repository content; it is sent to the provider you selected. Provider subscriptions and usage charges are separate from King PR. Follow-ups retain the conversation context, and **Stop** cancels a running provider process.

King PR does not store GitHub or AI credentials. GitHub authentication stays in the GitHub CLI credential store, and each AI CLI manages its own sign-in. Only the evidence needed for your question is passed to the selected AI tool.

Claude runs with built-in and MCP tools disabled. Gemini uses a generated deny-all tool policy. Copilot disables shell and write tools. Codex uses its read-only sandbox. Provider credentials, local CLI configuration, extensions and approval settings remain managed by each provider CLI.

Prompt templates are editable through **Settings → AI prompts…** and stored in `~/.king-pr/prompts/`. Chats and preferences are stored in `~/.king-pr/`.

## Workspace

**View → Commands** toggles the command panel; its checkmark shows whether it is visible. The **Commands** tool-window tab at the bottom left also toggles it. The command panel records recent GitHub and AI CLI commands with timing and output.

## Downloading a macOS app

No installer is published yet. On macOS, the easiest local option is to build the app once and open it from Finder. From the project folder run:

```sh
SKIP_TESTS=true ./scripts/package-macos.sh
```

The script creates `target/macos-<timestamp>/King PR.app` with its own Java runtime and icon. Double-click **King PR.app** in that folder to start the app; you do not need to run Maven again. The GitHub CLI and an AI CLI (if you want AI features) must still be installed separately. The app bundle is unsigned, so it is currently for local use; public distribution needs a signed and notarized build. When public releases are available, this section should link to the GitHub Releases download page.

## Publishing the Maven package

Every push to `main`, including merge commits, triggers the **Publish Maven package** workflow. It runs the Maven build and tests, then publishes to this repository's GitHub Packages Maven registry with a unique version such as `0.1.0-main.42` based on the version in `pom.xml` and the Actions run number.

This Maven package is for Java/Maven consumers; it is not the downloadable macOS app. GitHub requires a classic personal access token to install Maven packages, including public ones. For a no-token app download, publish the signed `.dmg` or `.zip` as an asset on a GitHub Release instead.

## Development

```sh
mvn test
mvn -Pe2e test
```

The headless JavaFX suite exercises the GitHub workspace, settings, streamed AI output, prompts and startup using fake service responses. See [the QA coverage matrix](qa/feature-test-matrix.md).

Code is under `src/main/java/app/kingpr`. Existing `~/.buildmon` preferences and sessions migrate to `~/.king-pr` at first launch when the new data folder does not exist.

Bug reports and feature ideas are welcome through [GitHub Issues](https://github.com/20chix/king-pr/issues).
