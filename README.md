# OSRS Companion

A curated set of RuneLite plugins packaged as a one-click launcher. Drop the folder on any Windows machine with RuneLite installed and play — no source code, no build tools, no setup beyond a double-click.

## Plugins Included

| Plugin | Description |
|---|---|
| **Farm Run Guide** | Guides herb and tree farm runs patch by patch — bank checklist, directional overlay, and auto-advance when you plant |
| **Drop Highlighter** | Highlights noteworthy drops on the ground so nothing valuable gets left behind in a busy pile |
| **Cerberus Helper** | Audio cues for ghost summons and phase transitions, timed to the actual attack cycle |
| **Araxxor Helper** | Tracks open paths and phase state to remove the guesswork from rotation-dependent mechanics |
| **Kalphite Flinch Timer** | Overlay showing the optimal flinch window for the Kalphite Queen |
| **Sailing Steering Arrow** | Steering direction overlay for Sailing |
| **Spawn Timer** | Ctrl+right-click an NPC to time its respawn at that spot |
| **Doom Helper** | Prompts and timers for the Doom of Mokhaiotl |
| **Wardens Helper** | ToA Wardens: highlights the tiles falling boulders and enrage lightning will hit, and flashes a warning in the Nexus if you can't cast thralls (spellbook, runes, Book of the Dead) |
| **Maggot King Helper** | Shows which protection prayer (Magic or Missiles) you had on last, and highlights the falling carrion shadows |
| **Cursor Lock** | Ctrl+L keeps the mouse inside the RuneLite window |
| **OSRS MCP Bridge** | Exports live character data — stats, inventory, bank, quests — to a local file for use with an AI assistant. Nothing is sent anywhere; it does nothing unless you set up a reader for it |

## Setup

**Requirements:** Windows 10/11 and the official RuneLite installed. No Java, WSL or build tools needed.

### 1. Install RuneLite and log in once

Install RuneLite from [runelite.net](https://runelite.net), launch it the normal way (through the Jagex Launcher if you have a Jagex account), and log in once. This downloads the Java runtime the companion uses and creates your RuneLite settings. If you already play on RuneLite, skip this step.

### 2. Download the package

Go to [Releases](../../releases/latest) and download **`osrs-companion-setup.zip`**.

> Don't use **Source code (zip)** or the green **Code → Download ZIP** button. Those are the source code and don't contain the launcher.

### 3. Extract it somewhere permanent

Right-click the zip → **Extract All…** and put the folder somewhere it can stay, like `Documents\OSRS Companion`. Don't run it from inside the zip. The launcher updates itself in this folder, so don't move it around afterwards (the desktop shortcut points at it).

### 4. Launch

Double-click **`RuneLite (Extra Plugins).bat`**.

- If Windows shows "Windows protected your PC", click **More info → Run anyway**.
- **First launch:** a setup window offers to create a desktop shortcut. Use that shortcut from now on.
- **Every launch after that:** a window lets you choose the UI scale (1.0–3.0). Tick **Don't ask again** to skip it.

### 5. Log in

The companion runs RuneLite in developer mode, which can't log in through the Jagex Launcher directly. Instead, you have RuneLite save your Jagex account login to a file on your PC once, and the companion uses that file.

**Jagex account (most players), one-time setup:**

1. Close RuneLite if it's open.
2. Open the Start menu and run **RuneLite (configure)**.
3. In **Client arguments**, add:
   ```
   --insecure-write-credentials
   ```
   then click **Save**.
4. Open the **Jagex Launcher** and launch RuneLite from it as normal, then close RuneLite. RuneLite saves your login to `%USERPROFILE%\.runelite\credentials.properties`.
5. Launch the companion with your shortcut. It logs in with the saved login.

Optionally, go back into **RuneLite (configure)** afterwards and remove the argument. The saved file keeps working either way.

The saved login is for the character you picked in the Jagex Launcher. To switch characters, repeat step 4 with the other character selected.

> **Keep `credentials.properties` private.** It lets anyone who has it log in to your account without a password. Never share it or put it in a shared/synced folder. To revoke it, delete the file and end your sessions from your account settings on runescape.com.

**Old-style (legacy) account:** no setup needed; log in with your username and password on the login screen, like normal.

## Your RuneLite settings

The companion uses the **same RuneLite settings folder** as your normal RuneLite (`%USERPROFILE%\.runelite`). Your existing plugin configuration, Plugin Hub plugins, profiles and keybinds all carry over. Nothing is overwritten except switching the companion's own plugins on before each launch.

- **Backups:** before every launch and after RuneLite closes, the launcher copies your active settings profile to `Documents\osrs-companion-backups\`. It keeps the 10 most recent and skips the copy when nothing changed.
- **Restoring a backup:** close RuneLite, then copy the `.properties` file from the backup folder you want over the file with the same name in `%USERPROFILE%\.runelite\profiles2\`.
- **One client at a time:** don't run the companion and regular RuneLite at the same time. Two clients sharing one settings folder can wipe your settings, so the launcher waits for any open RuneLite to close before it starts.
- **Going back to normal RuneLite:** just launch RuneLite the usual way. Your settings are shared, so everything is still there (the companion's plugins simply won't load).

## Updates

**Plugin updates:** every launch, the launcher checks this repo for a newer release and downloads it before RuneLite opens. Nothing to do on your end.

**Game updates:** the package includes its own copy of the RuneLite client, and a new release is built automatically within about 6 hours of RuneLite shipping a new client. If login fails right after a game update (for example `error_game_js5connect_outofdate`), wait a little and launch again; the launcher will pick up the rebuilt version.

> **You never need a new zip.** Keep using the same shortcut — it handles updates automatically.

## Troubleshooting

| Problem | Fix |
|---|---|
| No `.bat` file in the folder | You downloaded the source code. Get `osrs-companion-setup.zip` from [Releases](../../releases/latest). |
| "Java not found" | Install RuneLite (step 1) and launch it once. |
| Can't log in with a Jagex account | Do the one-time setup in step 5 so `credentials.properties` exists. If it stopped working, delete the file and repeat step 4. |
| Login fails after a game update | See **Game updates** above. |
| "RuneLite is still running" | Close the other RuneLite window (check the system tray), then launch again. |
| Update problems | See `update.log` in the companion folder. |

## Uninstalling

Delete the companion folder and its desktop shortcut. Your RuneLite settings are untouched; backups stay in `Documents\osrs-companion-backups\` until you delete them.

## Contributing

Plugin source code is in `plugin/src/`. See [CONTRIBUTING.md](CONTRIBUTING.md) for setup instructions, project layout, and how to add a new plugin.

---

## Publishing an Update

Merging a pull request into `main` builds and publishes a new release automatically (see `.github/workflows/publish.yml`). The same workflow also rebuilds whenever RuneLite ships a new client. Everyone's launcher picks up the new release on their next launch.

`.\build-package.ps1` builds the package locally without publishing; `-Publish` is a manual fallback (needs WSL + Ubuntu and the `gh` CLI).
