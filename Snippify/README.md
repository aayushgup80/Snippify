# Snippify 3.1

A compact, rounded dark-mode Java desktop snippet manager and text expander.

## Run on Windows

1. Install **JDK 17 or newer** (a JDK is required because the launcher compiles the app).
2. Keep `src`, `Run-Snippify.bat`, and `Launch-Snippify.ps1` together. The `lib` folder may be created automatically.
3. Double-click **Run-Snippify.bat**.
4. A centered Snippify startup window checks Java, downloads JNativeHook 2.2.2 if missing, prepares the output folder, compiles `src/Main.java`, and launches the app.
5. Launcher and compiler logs are written to the local `logs` folder.

You do **not** need Maven, Gradle, or an IDE to run it.

## Features

- Global command expansion: type a saved command and press its assigned function key (F6–F12).
- Create, edit, duplicate, save, and delete snippets.
- Per-snippet activation-key dropdown containing only F6–F12.
- Language selection with local heuristic auto-detection.
- Category dropdown with a working **+ Add category** action.
- Enabled, favorite, and case-sensitive options.
- Search snippets by name, command, language, category, or description.
- **Clipboard** or **Simulated typing** insertion mode.
- Configurable simulated typing speed (1–40 ms per character).
- Multiline clipboard expansion uses Windows CRLF line endings. Simulated typing preserves ordinary ASCII text and falls back to clipboard for uncommon/Unicode characters.
- Minimise to a draggable, always-on-top **60 × 60 px** floating **S** widget. Its screen position is saved.
- Local persistence in `%USERPROFILE%\\.snippify\\snippets.properties`.
- Imports snippets from the earlier command-keyed properties format when it finds them.

## Keyboard workflow

1. Create a snippet and give it a command such as `jmain`.
2. Select its activation key, for example **F8**.
3. Choose **Clipboard** or **Simulated typing**. Adjust the speed slider if using simulated typing.
4. Save the snippet.
5. Type `jmain` in the target application and press **F8**. Snippify removes the command and inserts the saved expansion.

The global listener can be paused from the main window. Snippify ignores typing while its own editor window is focused. Closing Snippify unregisters the listener.

## Privacy

Snippify uses a global keyboard hook only to recognise the configured command/function-key workflow. It keeps a short in-memory command buffer, does not save general keystrokes, and does not send typed text over the network. Clipboard mode temporarily replaces the system clipboard. The listener can be paused at any time.

## Troubleshooting

- If the launcher says `javac` is missing, install a JDK (not only a JRE) and make sure its `bin` directory is on PATH.
- The first launch needs internet access to download JNativeHook.
- Some security tools may ask permission for global keyboard monitoring. Allow it only if you trust this app.
- Simulated typing depends on the active keyboard layout. Clipboard mode is more reliable for non-English characters and complex symbols.
- Global hooks and synthetic input may behave differently on other operating systems or restricted desktop sessions.
