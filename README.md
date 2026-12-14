# King PR

King PR is a desktop app for GitHub pull requests and GitHub Actions failures, with a configurable AI assistant to explain what needs attention. It is built with Java 21 and JavaFX.

## Run from source

There is no packaged release yet. Clone the source from GitHub:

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

The first screen opens the GitHub workspace. Choose **Repositories…** to pick repositories your GitHub account can access. Select one to see its pull requests and Actions runs. Active runs refresh automatically.

The GitHub features only need Java, Maven, the GitHub CLI, and a `gh` login. To use **Ask …**, install and sign in to one supported AI CLI—Copilot, Claude, Codex, or Gemini—then select it under **Settings → Connections… → AI tools** and check its executable path.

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

## Downloading a macOS app

No installer is published yet. On macOS, the easiest local option is to build the app once and open it from Finder. From the project folder run:

```sh
SKIP_TESTS=true ./scripts/package-macos.sh
```

The script creates `target/macos-<timestamp>/King PR.app` with its own Java runtime and icon. Double-click **King PR.app** in that folder to start the app; you do not need to run Maven again. The GitHub CLI and an AI CLI (if you want AI features) must still be installed separately. The app bundle is unsigned, so it is currently for local use; public distribution needs a signed and notarized build. When public releases are available, this section should link to the GitHub Releases download page.

## Publishing the Maven package

After pushing this repository to GitHub, update the Maven version in `pom.xml`, commit the change, and push a matching version tag such as `v0.1.0`. The **Publish Maven package** workflow deploys the artifact to that repository's GitHub Packages Maven registry. It runs the Maven build and tests before publishing and checks that the tag matches the version in `pom.xml`.

This Maven package is for Java/Maven consumers; it is not the downloadable macOS app. GitHub requires a classic personal access token to install Maven packages, including public ones. For a no-token app download, publish the signed `.dmg` or `.zip` as an asset on a GitHub Release instead.

## Development

```sh
mvn test
mvn -Pe2e test
```

The headless JavaFX suite exercises the GitHub workspace, settings, streamed AI output, prompts and startup using fake service responses. See [the QA coverage matrix](qa/feature-test-matrix.md).

Code is under `src/main/java/app/kingpr`. Existing `~/.buildmon` preferences and sessions migrate to `~/.king-pr` at first launch when the new data folder does not exist.
