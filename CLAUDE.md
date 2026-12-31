# OSRS Companion — Project Context

## What this is

A self-contained Windows package that launches RuneLite with a set of custom plugins. Users download a zip, extract it anywhere, and double-click a bat file. No WSL, Gradle, or Java install required on the recipient's machine.

The project lives at `C:\Users\Tyler\Documents\projects\osrs-companion\` on the dev machine.

---

## Repository

GitHub: `tjennings5/osrs-companion` (public)  
Releases: `gh release create` via `build-package.ps1 -Publish`

---

## git push / gh from a Claude Code WSL session

The Bash tool's default shell resolves `git` to `/usr/bin/git` (native Linux git) and has no `gh` on PATH. Neither has any GitHub credentials configured — `git push` fails with `could not read Username for 'https://github.com'`, and plain `gh` is "command not found".

The actual GitHub auth lives in Windows: `gh.exe` is logged in (`tjennings5`) via Windows Credential Manager, and Windows `git.exe` uses Git Credential Manager (`credential.helper=manager`) wired to that same login. So for any `git push` or `gh` command, call the Windows binaries explicitly instead of the bare `git`/`gh` commands:

```bash
"/mnt/c/Program Files/Git/cmd/git.exe" push --set-upstream origin <branch>
"/mnt/c/Program Files/GitHub CLI/gh.exe" pr create --title "..." --body "..."
```

Run these from the repo directory as normal (the `/mnt/c/...` path already works as the cwd) — only the binary invoked needs the full Windows path. All read-only git operations (`status`, `diff`, `log`, `commit`, local `fetch` on a public repo) work fine with the plain Linux `git`; this only matters for anything that needs to authenticate to GitHub (`push`, `gh pr create`, `gh release create`, etc.).

---

## Directory structure

```
osrs-companion/
  companion-launch.ps1    # Launcher template — stamped by build-package.ps1 into dist\launch.ps1
  build-package.ps1       # Dev script: builds JAR, assembles dist\, optionally publishes GitHub release
  setup.ps1               # First-time setup script for new users (not part of the launcher flow)
  plugin/                 # Gradle project — all plugin source code
    src/main/java/
      com/bridge/         # OsrsMcpBridgePlugin — exports character data to JSON for the MCP server
      com/araxxor/        # AraxxorHelperPlugin
      com/cerberus/       # CerberusHelperPlugin
      com/dropHighlighter/ # DropHighlighterPlugin
      com/farmrun/        # FarmRunPlugin
      com/kalphite/       # KalphiteFlinchPlugin
      com/spawntimer/     # SpawnTimerPlugin — ctrl+right-click NPC spawn point timers
      com/doom/           # DoomHelperPlugin — Doom of Mokhaiotl prompts/timers + fight recorder (.runelite/doom-helper/recordings)
      com/wardens/        # WardensHelperPlugin — ToA Wardens: highlights tiles falling boulders and enrage lightning will hit; Nexus warning when thralls can't be cast
      com/cursorlock/     # CursorLockPlugin — hotkey (Ctrl+L) confines the mouse to the RuneLite window via Win32 ClipCursor
      com/blowpipe/       # BlowpipeDartsPlugin — dart count on each blowpipe (toxic/drygore/camphor/ironwood/rosewood), coloured by dart type
      com/maggotking/     # MaggotKingHelperPlugin — Maggot King: icon for last protection prayer (magic/missiles), highlights falling carrion shadows
      com/combat/         # Shared combat utilities (AttackClock, HealthBar, XpDamage)
    src/test/java/com/bridge/
      OsrsMcpBridgePluginTest.java  # Dev entrypoint: loads all plugins via ExternalPluginManager
  dist/                   # Output folder — this is what gets zipped and published
    RuneLite (Extra Plugins).bat
    launch.ps1            # Stamped from companion-launch.ps1 (GITHUB_REPO filled in)
    extra-plugins.jar     # Fat JAR built by shadowJar (all plugin classes + deps)
    version.txt           # Current version tag (e.g. v20250831-143005)
```

---

## Build & publish workflow

All plugin changes go in `plugin/` (not in the separate `osrs-mcp` repo).

**Local dev testing (use this while iterating on a plugin):**
```powershell
.\dev-test.ps1
```
Builds the fat JAR and launches RuneLite directly with your real settings — skips the GitHub update check, first-run setup, and zip/release steps that `build-package.ps1` does for distribution. Doesn't touch `dist\` or GitHub, safe to run repeatedly.

**Build only (no publish):**
```powershell
.\build-package.ps1
```

**Build + publish GitHub release (manual, rarely needed now):**
```powershell
.\build-package.ps1 -Publish
```

This:
1. Runs `./gradlew shadowJar` via WSL to compile `extra-plugins.jar`
2. Copies the JAR and stamped launcher into `dist\`
3. Zips `dist\` → `osrs-companion-setup.zip`
4. Creates a GitHub release with the zip as the only asset

Gradle is run through WSL (Ubuntu). The Gradle wrapper is at `plugin/gradle/wrapper/gradle-wrapper.properties` — if it's missing, copy it from the `osrs-mcp` repo.

In normal use you don't run this yourself — merging a PR to `main` publishes automatically (see below). This script is kept for local dry-run builds (`.\build-package.ps1` without `-Publish`) or as a manual fallback.

---

## Branching, PRs & CI

`main` is protected on GitHub via a ruleset: no direct pushes (force-push/deletion blocked too), PRs required, 1 approval required. Tyler (repo owner) has a pull-request-only bypass on the approval count, so he can merge his own PRs without a second reviewer — he still can't push directly. Anyone else's PR needs an actual approval.

All work (plugin changes, launcher changes, CLAUDE.md updates) goes on a feature branch, e.g. `fix/cerberus-audio-path`, and gets merged via PR — don't merge on the user's behalf unless asked to.

**On every merge to `main`**, `.github/workflows/publish.yml` runs on GitHub-hosted `ubuntu-latest` runners and automatically:
1. Builds `extra-plugins.jar` via `./gradlew shadowJar` (JDK 17, no WSL needed in CI)
2. Assembles `dist\` (jar, `version.txt`, `launch.ps1` stamped from `companion-launch.ps1`, the `.bat`, `README.txt`)
3. Zips it to `osrs-companion-setup.zip`
4. Publishes a GitHub release (tag `vYYYYMMDD-HHMMSS`) via `gh release create`, marked `--latest`

Release runs share a `concurrency` group, so merges made close together publish one after another rather than racing. (Two merges in the same minute once produced the same `HHMM` tag and the second publish failed with "tag_name already exists".)

**Every 6 hours** (and on manual `workflow_dispatch`) the same workflow checks the latest RuneLite client release on repo.runelite.net. If the latest GitHub release's notes don't already say `RuneLite client: <that version>`, it rebuilds and publishes. This matters because the JAR bundles the RuneLite client current at build time; after a game update an old build fails login with `error_game_js5connect_outofdate`, and a rebuild is the fix.

No RuneLite settings are bundled into releases (removed — see below); the workflow needs nothing from a real dev machine to run.

---

## Auto-update mechanism

`dist\launch.ps1` checks GitHub releases on every launch:
1. Fetches `https://api.github.com/repos/tjennings5/osrs-companion/releases/latest`
2. Compares `tag_name` to `dist\version.txt`
3. If different: downloads `osrs-companion-setup.zip`, extracts `extra-plugins.jar`, replaces local copy
4. Writes progress to `dist\update.log`

Key implementation details:
- Temp zip must be named `.zip` — `Expand-Archive` rejects other extensions
- Use `Copy-Item` (not `Move-Item -Force`) to overwrite the JAR; `Move-Item` fails when the destination already exists on Windows
- `$ProgressPreference = 'SilentlyContinue'` around `Expand-Archive` prevents the progress bar from overwriting console output

---

## Launcher UI flow

Two phases controlled by `$scriptDir\.setup-done` flag file:

**First run** (flag absent): WinForms dialog with:
- "Create Desktop shortcut" checkbox (checked by default)
- "Continue" button → writes `.setup-done`, creates shortcut

There is no bundled/imported RuneLite settings feature — that was removed since a settings snapshot only ever reflected Tyler's own account and wasn't useful to other users. Each user keeps their own RuneLite config; only `.setup-done` and `launcher-settings.txt` are launcher-managed state.

**Subsequent runs** (flag present): Scale dialog with:
- Slider (1.0–3.0 in 0.1 steps), text box showing current value
- "Don't ask again" checkbox
- "Launch" button → saves `launcher-settings.txt` (with `skipScale=true` if checked), launches

If `skipScale=true` is in `launcher-settings.txt`, the scale dialog is skipped entirely and RuneLite launches immediately.

Settings file (`launcher-settings.txt`) format:
```
uiScale=2.0
skipScale=true   # optional, omit to show slider every time
```

Color scheme: dark OSRS-gold (`#120E08` background, `#D4A030` gold accent, `#EDE4CC` text).

---

## Plugin loading

All plugins are loaded via `ExternalPluginManager.loadBuiltin()` in `OsrsMcpBridgePluginTest.java`. This is the dev-client loading path — plugins aren't submitted to the Plugin Hub.

Launch command (in `companion-launch.ps1`):
```powershell
& $java -ea "-Dsun.java2d.uiScale=$uiScale" -jar $jarPath --developer-mode
```

Where `$jarPath` is `dist\extra-plugins.jar` (the shadowJar fat JAR).

Plugin enabled states are forced to `true` in the RuneLite config before each launch because dev-loaded plugins reset to disabled every session. The keys written are:
- `runelite.osrsmcpbridgeplugin`
- `runelite.cerberushelperplugin`
- `runelite.araxxorhelperplugin`
- `runelite.drophighlighterplugin`
- `runelite.kalphiteflinchplugin`
- `runelite.farmrunplugin`
- `runelite.spawntimerplugin`
- `runelite.doomhelperplugin`
- `runelite.wardenshelperplugin`
- `runelite.cursorlockplugin`
- `runelite.blowpipedartsplugin`
- `runelite.maggotkinghelperplugin`

---

## OsrsMcpBridgePlugin

Exports character data to `%USERPROFILE%\.runelite\osrs-mcp-bridge\{username}.json` every 2 seconds.

Exports: stats (level + XP per skill), quest states, inventory, equipment, bank (persists across sessions once opened), group storage.

The MCP server (`osrs-mcp` repo, running on the Pi at 192.168.2.170) reads these JSON files to answer Claude's questions about the character. The plugin already supports multiple characters — each account gets its own file named by username.

---

## Double-launch guard

Before launching, the script tries to exclusively open the RuneLite config file. If it's locked (another RuneLite is running), it waits up to 20 seconds then errors out. This prevents RuneLite from wiping settings when two instances start simultaneously.

---

## Config backup

Backups saved to `%USERPROFILE%\Documents\osrs-companion-backups\` (timestamped folders). Keeps the 10 most recent, skips if unchanged (SHA-256 comparison). Runs pre-launch and on RuneLite exit.

---

## Related repo

`osrs-mcp` (separate project, `C:\Users\Tyler\Documents\projects\osrs-mcp\`) contains:
- `server.py` — Python MCP server that Claude Desktop connects to; reads the JSON files the bridge plugin writes
- `runelite-plugin/` — older copy of the bridge plugin (not used for building; `osrs-companion/plugin/` is the active source)

The MCP server runs on the Pi (192.168.2.170) as a plain background process started with `nohup`. To restart it after changing `server.py`:
```bash
scp server.py tyler@192.168.2.170:~/osrs-mcp/server.py
ssh tyler@192.168.2.170 "kill $(pgrep -f server.py); cd ~/osrs-mcp && nohup venv/bin/python3 server.py > server.log 2>&1 &"
```
