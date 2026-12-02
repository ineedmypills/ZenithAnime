# Zenith.App Control Protocol & Agent Driving Specification

## 1. Overview
The **Zenith Control Protocol** provides a lightweight, local IPC/TCP channel enabling automated tools and tests to inspect, drive, and verify running Zenith.App instances headlessly or interactively.

It enables closing the feedback loop on UI changes by executing actions, inspecting runtime state, and capturing screenshots for visual verification.

---

## 2. Server Startup & Architecture
The Control Protocol server is embedded in `:desktopApp` and activated exclusively when a control port flag is supplied:

```bash
./gradlew :desktopApp:run --args="--control 7979"
```

### 2.1 Security & Networking
- **Localhost Binding**: The socket listener binds exclusively to `127.0.0.1` (never `0.0.0.0`).
- **Port Conflict Handling**: If the specified port is already in use, the application logs the error clearly and exits or falls back to an ephemeral free port.

---

## 3. Wire Protocol & Message Format
The protocol operates over standard TCP streams using **newline-delimited JSON (JSON Lines)**.

### 3.1 Request Frame
```json
{
  "id": 1,
  "method": "ui.dump_tree",
  "params": {}
}
```

### 3.2 Response Frame
```json
{
  "id": 1,
  "result": {
    "status": "ok",
    "data": { ... }
  },
  "error": null
}
```

---

## 4. Method Catalog

| Method | Parameters | Description |
|---|---|---|
| `app.ping` | `{}` | Simple liveness healthcheck. Returns `{"pong": true}`. |
| `app.status` | `{}` | Returns current runtime status (`activeScreen`, `activeTab`, `activeOverlay`, `windowBounds`, `activeChild`, `playbackState`, `uptimeMs`). |
| `app.navigate` | `{"route": "<route_name>", "args": { ... }}` | Requests navigation to a top-level route (`home`, `search`, `bookmarks`, `settings`, `details`, `player`, `commandpalette`, `dismissoverlay`, `providersettings`). |
| `app.logs` | `{"limit": <int>}` | Retrieves recent in-memory log entries captured from Kermit structured logger. |
| `ui.dump_tree` | `{"format": "json" \| "compact"}` | Dumps the live Compose semantics hierarchy (test tags, text content, bounds). |
| `ui.click` | `{"tag": "<test_tag>"}` or `{"x": <int>, "y": <int>}` | Simulates a pointer tap on a tagged node or coordinate. |
| `ui.screenshot` | `{"path": "/path/to/screen.png"}` | Renders the presented Compose window frame and writes a PNG file to disk. |
| `ui.key_press` | `{"key": "<KeyName>", "modifiers": [ ... ]}` | Synthesizes an AWT keyboard event (e.g. `Escape`, `Enter`, `Tab`). |
| `ui.type_text` | `{"text": "<string>"}` | Synthesizes keyboard text entry into the focused component. |
| `ui.assert_visual` | `{"golden": "<name>", "tolerance": <float>}` | Compares current screen against a golden snapshot with perceptual diffing. |
| `ui.record_golden` | `{"name": "<name>"}` | Saves current frame as a reference golden screenshot for visual regression testing. |
| `player.command` | `{"command": "<mpv_command>", "args": [ ... ]}` | Dispatches an MPV command directly to the active `libmpv` instance. |
| `player.status` | `{}` | Returns MPV engine and render pipeline telemetry: playback state, position, duration, cache, active shaders, `renderBackend` (`"OPENGL_FBO"` \| `"SW_BITMAP"` \| `"LEGACY_WID"`), `frameSize`, and `renderedFramesCount`. |
| `provider.resolve` | `{"providerId": "<id>", "mediaId": "<id>", "episode": <int>}` | Executes provider resolution and returns video stream URLs and headers. |

### 4.1 `app.status` Response Structure
```json
{
  "id": 1,
  "result": {
    "status": "ready",
    "activeScreen": "Main",
    "activeTab": "Home",
    "activeOverlay": null,
    "activeChild": {
      "type": "MainChild",
      "index": 0
    },
    "windowBounds": {
      "x": 100,
      "y": 100,
      "width": 1280,
      "height": 720
    },
    "playbackState": {
      "isPlaying": false,
      "title": null
    },
    "uptimeMs": 42500
  },
  "error": null
}
```

### 4.2 `player.status` Response Structure
```json
{
  "id": 1,
  "result": {
    "status": "playing",
    "isPlaying": true,
    "position": 142.5,
    "duration": 1440.0,
    "cacheSec": 45.2,
    "videoFps": 23.976,
    "activeShaders": [
      "ArtCNN_C4F32.glsl",
      "CAS.glsl"
    ],
    "renderBackend": "OPENGL_FBO",
    "frameSize": {
      "width": 1920,
      "height": 1080
    },
    "renderedFramesCount": 3418
  },
  "error": null
}
```

---

## 5. Agent Work Loop Integration
When an agent performs UI refactoring or bug fixes:
1. Start the desktop app in the background with `--control 7979`.
2. Connect using a Python script or CLI tool:
   ```bash
   python3 tools/control_client.py --port 7979 --method ui.screenshot --params '{"path": "/tmp/after_edit.png"}'
   ```
3. Inspect the resulting screenshot to verify layout alignment, Material 3 Expressive spring physics, and color tokens.
4. Shut down or disconnect gracefully.
