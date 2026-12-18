# AiCode — v0.2 Build Guide (Direct APIs + Fold 5 UI Upgrades)

## What's Included
- Direct OpenAI-compatible endpoint presets only: Z.ai, OpenAI, DeepSeek, Local Ollama (no key required), Custom
- Fold 5 unfolded split pane (>=600 dp) with draggable divider
- Slash prompt library (`/`) + `{{variable}}` fill dialog
- Inline message Edit + fork & Regenerate on last assistant reply
- Live token/context meter (`~x / y`, amber >50%, red >80%)
- Live SSE status events (`data: {"type":"status","text":"..."}`)
- Lightweight Markdown rendering + fullscreen WebView Preview for `html`/`svg` code blocks
- Voice dictation mic button (`RecognizerIntent`)

## Build via GitHub Actions (Codespaces)
Upload `AiCode-v2.zip` to Codespaces and run:
```bash
unzip -o AiCode-v2.zip && cp -r AiCode/. . && rm -rf AiCode AiCode-v2.zip && git add -A && git commit -m "v0.2: Direct API presets + Fold 5 UX upgrades" && git push
```
Download `AiCode-v2-debug-apk` from the GitHub **Actions** tab and install `app-debug.apk`.
