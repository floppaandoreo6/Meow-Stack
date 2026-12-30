# Meow Stack (Web)

A standalone, zero-build-step browser version of **Meow Stack** ready for GitHub Pages. It runs directly with HTML, CSS, JavaScript ES modules, the bundled retro pixel fonts, and all 17 cat & goof sprites.

## Host on GitHub Pages

### Option A — Deploy straight from this repository
1. Push this repository to GitHub (make sure the default branch is `main`).
2. In your GitHub repo, go to **Settings → Pages**.
3. Under **Build and deployment → Source**, choose **GitHub Actions**.
4. The included `.github/workflows/deploy-web.yml` workflow will automatically publish the `./web` folder.

### Option B — Standalone repo
1. Copy everything inside this `web/` folder into a new GitHub repository root.
2. In **Settings → Pages**, set **Source** to **Deploy from a branch**, pick `main` and `/ (root)`, and save.

### Option C — Single HTML file
Open or upload `web/meow-stack.html` on its own — it includes all CSS, JavaScript, fonts, and all 17 cat sprites embedded directly inside one self-contained file. It works even when double-clicked locally with no server required (or rename it to `index.html` in a GitHub repo).

## Run locally
Because the game uses ES modules, open it through a local HTTP server:

```bash
python3 -m http.server 8000 --directory web
```

Then visit `http://localhost:8000`.

## Controls
- **Mouse / Touch:** Drag to aim, tap or click to drop
- **Keyboard:** `A` / `D` or `←` / `→` to aim, `Space` / `Enter` / `↓` to drop, `R` / `W` / `↑` to flip, `E` / `N` for sticky catnip, `P` / `Esc` to pause

## Modes
- **STACK** — 3 lives, classic tower
- **GOOF** — 60s frenzy with extra goofy props
- **ZEN** — Endless cozy stacking
- **Hamilton n Sylvie** — 3 lives, Bengal duo mode!

High scores, max altitude, and discovered Meme Cat Dex entries are saved automatically in your browser's `localStorage`.
