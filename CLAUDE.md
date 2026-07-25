# Claude Code Project Prompt — "StickPin" (Sticky Notes for Android)

Copy everything below the line into Claude Code as your initial prompt (or save it as `CLAUDE.md` in an empty project folder and ask Claude Code to scaffold the project from it).

---

## Project Brief

Build a native Android app called **StickPin** — a Sticky Notes–style note app (in the spirit of Microsoft Sticky Notes) designed primarily for the **Samsung Galaxy Tab S11 Ultra**, with first-class **S Pen handwriting** support, **keyboard text** support, and **Google Drive backup/sync**. The app must ship with **resizable home-screen widgets** so individual notes (or a notes board) can be pinned to a dedicated region of the tablet home screen in both portrait and landscape orientations.

Develop this as an **Android Studio (latest stable)** project. I will open, build, and run it in Android Studio and deploy to my Tab S11 Ultra over ADB.

## Tech Stack (use exactly this)

- **Application ID:** `com.biplab.stickpin` (permanent — set this in `build.gradle.kts` from the very first commit and never change it)
- **App name:** StickPin (launcher label, widget labels, and Drive folder name)
- **Branding:** launcher icon = a pastel yellow sticky note with a red push-pin through its top edge, slightly tilted; generate adaptive icon (foreground/background layers) + monochrome themed-icon variant for Android 13+
- **Language:** Kotlin (2.x), Gradle Kotlin DSL, version catalogs (`libs.versions.toml`)
- **Min SDK:** 29 · **Target/Compile SDK:** latest stable (35+)
- **UI:** Jetpack Compose + Material 3, dynamic color, dark/light themes
- **Widgets:** Jetpack **Glance** for AppWidgets (resizable, multiple sizes)
- **Ink/handwriting:** Jetpack **Ink API** (`androidx.ink`) for low-latency stylus rendering; fall back to a custom `MotionEvent`-based canvas if a needed feature is missing
- **Local storage:** Room (notes DB) + app-private files for ink strokes (serialized) and note thumbnails
- **Sync:** Google Drive REST API v3 via Google Sign-In / Credential Manager + OAuth 2.0 (`drive.file` scope). Store notes in a visible "StickPin" folder in the user's My Drive so the user can see and manage the files. Use WorkManager for periodic + on-change background sync with exponential backoff.
- **Architecture:** MVVM, single-module to start (`app`), Repository pattern, Kotlin Coroutines + Flow, Hilt for DI
- **Testing:** JUnit + a few instrumented tests for the Room DAO and sync merge logic

## Core Features

### 1. Notes (Sticky Notes parity)
- Create, edit, delete, archive notes; each note has a pastel background color (yellow, green, pink, blue, purple, gray, charcoal — user selectable)
- Text formatting: bold, italic, underline, strikethrough, bullet list (like Sticky Notes toolbar)
- Checklist support (tap-to-toggle checkboxes)
- Insert images from camera/gallery into a note
- Search across all notes (text content + note titles); handwriting notes searchable by optional title/label
- Notes list view (grid of sticky cards) + full-screen note editor
- Pin/favorite notes; sort by modified date, created date, color, manual order
- Trash with 30-day retention and restore
- Reminders per note (exact alarm + notification, respecting Android 14+ permission flow)

### 2. Input — keyboard AND S Pen
- Every note supports **two layers**: rich text (keyboard) and an ink layer (S Pen) that can coexist on the same note
- **S Pen / stylus:**
  - Low-latency inking (front-buffered rendering via Jetpack Ink), pressure- and tilt-sensitive stroke width
  - Pen tools: pen, highlighter, eraser (stroke eraser), lasso-select to move/resize strokes, undo/redo
  - Palm rejection: while a stylus is down, ignore touch input on the canvas
  - S Pen button gesture: hold button = eraser (Samsung convention)
  - Optional: convert handwriting to text using ML Kit Digital Ink Recognition (behind a toggle; keep it an optional Gradle dependency)
- **Keyboard:** full hardware keyboard support (Tab S11 Ultra book cover keyboard) with shortcuts: Ctrl+N new note, Ctrl+F search, Ctrl+B/I/U formatting, Ctrl+Z/Y undo/redo, Esc closes editor

### 3. Home-screen widgets (this is critical)
- **Single Note widget:** shows one chosen note (rendered text or ink thumbnail); tap opens that note in the editor; resizable from 2×2 up to large sizes; provide clean layouts for tall/portrait and wide/landscape cells since the tablet reflows widgets between orientations
- **Notes Board widget:** scrollable list/grid of recent or pinned notes with a "+" quick-add button; tapping "+" opens a small floating quick-note activity (`Theme.Material3.DayNight.Dialog`-style) so I can jot a note without leaving the home screen
- **Quick Ink widget action:** a button that opens straight into a blank ink canvas for instant S Pen capture
- Widgets must update reliably when notes change (Glance `updateAll` triggered from the repository) and look correct on Samsung One UI in both orientations
- Support Android's widget pinning API (`requestPinAppWidget`) from within the app ("Add to home screen" button on any note)

### 4. Google Drive backup & sync
- Sign in with Google (Credential Manager); show account + sync status in Settings
- Each note serialized as a JSON file (metadata + rich text) plus attached ink data (serialized strokes) and images, stored under `My Drive/StickPin/`
- Also export any note manually as **PDF** or **PNG** to Drive or local storage (share sheet)
- Sync strategy: last-write-wins with per-note `modifiedAt` timestamps; detect conflicts and keep a conflict copy rather than silently losing data; queue offline changes and sync when online
- Manual "Back up now" and "Restore from Drive" actions; automatic background sync via WorkManager (charging/unmetered constraints configurable)

### 5. Tablet UX polish
- Two-pane adaptive layout on the tablet: notes list on the left, editor on the right (canonical list-detail with `NavigableListDetailPaneScaffold`); single-pane on small widths
- Full support for portrait and landscape, multi-window/DeX safe
- Predictive back, edge-to-edge, per-app language support scaffold
- Samsung-friendly: test hover events (S Pen Air view tooltips on toolbar icons)

## Non-functional requirements
- No crashes on process death: editor state saved continuously (autosave every stroke batch / text debounce)
- Ink data format must be versioned and documented (I may build companion apps later)
- Keep Drive credentials/config in `local.properties` / not committed; add a `SETUP.md` explaining how to create the Google Cloud project, enable the Drive API, configure the OAuth consent screen, and add the SHA-1 for my debug/release keystores
- Provide a `README.md` with build/run instructions and an architecture overview diagram (Mermaid)

## How I want you (Claude Code) to work
1. Start by generating the full Gradle project structure and confirm it builds (`./gradlew assembleDebug`) before adding features.
2. Implement in this order, committing after each milestone: (1) project scaffold + theme, (2) Room + notes CRUD + list/editor UI, (3) rich text formatting + checklists, (4) ink canvas + S Pen tools, (5) Glance widgets + pinning, (6) Google Drive sign-in + sync, (7) reminders + export + polish.
3. After each milestone, run the build and any tests, and give me a short summary of what to manually verify on the Tab S11 Ultra.
4. Ask me before adding any dependency not listed in the tech stack.
5. Write idiomatic, well-commented Kotlin; no deprecated APIs (no GoogleSignInClient legacy API — use Credential Manager; no RemoteViews hand-rolling — use Glance).
