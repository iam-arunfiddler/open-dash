---
name: readme-showcase
description: Scans the codebase for features, captures app screenshots (via ADB or Playwright), and generates a polished interactive README.md with collapsible demos, badges, and feature tables. Use when asked to generate or update the project README or showcase.
---

# README Showcase Generator

## Workflow

1. **Extract Features:** Scan source files, `AndroidManifest.xml` / `package.json`, and build configs to list the app's real features, permissions, tech stack, and setup steps.

2. **Capture Screenshots:**
   - For Android / Android Auto apps: check if `adb` detects a connected device or emulator (`adb devices`). If available, capture screens to `assets/screenshots/` with `adb exec-out screencap -p > assets/screenshots/01-home.png`.
   - For web apps/landing pages: use Playwright or headless Chrome to capture desktop and mobile views into `assets/screenshots/`.
   - If no device/server is running, list the exact filenames needed under `assets/screenshots/` and use clean relative paths.

3. **Generate Interactive README.md:**
   - Add a centered hero header (logo, tagline, shields.io badges).
   - Embed captured screenshots in a clean side-by-side HTML `<table>` gallery.
   - Include a concise Feature Matrix table.
   - Use collapsible `<details><summary>...</summary>...</details>` blocks for Setup, Sideloading/Build Instructions, Troubleshooting, and Permissions so the README feels interactive and scannable on GitHub.
   - Include a driver-safety disclaimer if the project targets Android Auto.
