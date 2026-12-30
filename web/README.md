# Meow Stack (Web)

`web/index.html` is a single, self-contained HTML file containing the complete **Meow Stack** game: HTML, CSS styling, JavaScript physics/audio/engine, both retro pixel fonts, the sky backdrop, favicon, and all 17 cat & goof sprites embedded directly inside it (653 KB total).

## Host on GitHub Pages

### Option A — Deploy straight from this repository
1. Push this repository to GitHub (default branch `main`).
2. In your GitHub repo, go to **Settings → Pages**.
3. Under **Build and deployment → Source**, choose **GitHub Actions**.
4. `.github/workflows/deploy-web.yml` publishes `./web` automatically.

### Option B — Single-file repo
Upload just `web/index.html` to any GitHub repository root and enable **GitHub Pages** from `main` / `/ (root)`.

## Run locally
Double-click `web/index.html` in any browser—no server needed!

## Controls
- **Mouse / Touch:** Drag to aim, tap or click to drop
- **Keyboard:** `A` / `D` or `←` / `→` to aim, `Space` / `Enter` / `↓` to drop, `R` / `W` / `↑` to flip, `E` / `N` for sticky catnip, `P` / `Esc` to pause

## Modes
- **STACK** — 3 lives, classic tower
- **GOOF** — 60s frenzy with extra goofy props
- **ZEN** — Endless cozy stacking
- **Hamilton n Sylvie** — 3 lives, Bengal duo mode!

High scores, max altitude, and discovered Meme Cat Dex entries are saved automatically in your browser's `localStorage`.
