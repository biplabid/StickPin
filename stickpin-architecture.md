# StickPin — Architecture

`com.biplab.stickpin` · Kotlin · Compose + Glance · Room · Google Drive · Hilt

Drop this in the repo as `docs/ARCHITECTURE.md`. Claude Code should keep it updated as milestones land.

---

## 1. System context

```mermaid
graph TB
    User(("Biplab<br/>Tab S11 Ultra"))

    subgraph Device["Android Device"]
        App["StickPin App<br/>(Compose UI)"]
        Widgets["Home-screen Widgets<br/>(Glance)"]
        DB[("Room DB +<br/>ink/image files")]
    end

    subgraph Google["Google Cloud"]
        Drive["Google Drive API v3<br/>scope: drive.file"]
        Auth["Google Identity<br/>(Credential Manager)"]
    end

    MLKit["ML Kit Digital Ink<br/>(optional, on-device)"]

    User -->|"S Pen + keyboard"| App
    User -->|"glance, quick-add"| Widgets
    App <--> DB
    Widgets --> DB
    App -->|"sign in"| Auth
    App <-->|"backup / restore / sync"| Drive
    App -.->|"handwriting → text"| MLKit

    style App fill:#FFE082,stroke:#F9A825,color:#000
    style Widgets fill:#FFE082,stroke:#F9A825,color:#000
    style DB fill:#B3E5FC,stroke:#0288D1,color:#000
    style Drive fill:#C8E6C9,stroke:#388E3C,color:#000
    style Auth fill:#C8E6C9,stroke:#388E3C,color:#000
```

**Key boundary decision:** the widgets read from the same Room database as the app — never from a separate cache. One source of truth means a note edited in the editor is correct on the home screen the moment the write commits.

---

## 2. Layered architecture

```mermaid
graph TD
    subgraph P["PRESENTATION"]
        direction LR
        Screens["Compose Screens<br/>List · Editor · Settings"]
        Quick["QuickNoteActivity<br/>(dialog-themed)"]
        Glance["Glance Widgets<br/>SingleNote · Board · QuickInk"]
        VM["ViewModels<br/>(StateFlow + UiState)"]
    end

    subgraph D["DOMAIN"]
        direction LR
        Models["Models<br/>Note · InkStroke · Checklist · Reminder"]
        UC["Use Cases<br/>SaveNote · SyncNotes · ExportNote<br/>ResolveConflict · ScheduleReminder"]
        RepoI["Repository Interfaces"]
    end

    subgraph DA["DATA"]
        direction LR
        RepoImpl["NoteRepositoryImpl<br/>SyncRepositoryImpl"]
        Local["Local Sources<br/>Room DAO · InkBlobStore<br/>ImageStore · DataStore prefs"]
        Remote["Remote Source<br/>DriveDataSource"]
        Workers["WorkManager<br/>SyncWorker · ReminderWorker"]
    end

    subgraph PL["PLATFORM"]
        direction LR
        Ink["Jetpack Ink API<br/>stylus pipeline"]
        DriveSDK["Drive REST v3"]
        Alarm["AlarmManager +<br/>Notifications"]
        Cred["Credential Manager"]
    end

    Screens --> VM
    Quick --> VM
    Glance --> UC
    VM --> UC
    UC --> RepoI
    UC --> Models
    RepoI -.implemented by.-> RepoImpl
    RepoImpl --> Local
    RepoImpl --> Remote
    Workers --> UC
    Local --> Ink
    Remote --> DriveSDK
    Remote --> Cred
    Workers --> Alarm

    style P fill:#FFF3E0,stroke:#EF6C00
    style D fill:#F3E5F5,stroke:#7B1FA2
    style DA fill:#E1F5FE,stroke:#0277BD
    style PL fill:#ECEFF1,stroke:#455A64
```

**Dependency rule:** arrows point inward only. Domain knows nothing about Room, Compose, Glance, or Drive — which is what makes the sync-merge logic unit-testable without an emulator.

---

## 3. Package structure

```
com.biplab.stickpin
├── StickPinApplication.kt          @HiltAndroidApp
├── di/                             Hilt modules (Database, Network, Repository, Dispatchers)
├── domain/
│   ├── model/                      Note, NoteColor, InkStroke, ChecklistItem, Reminder, SyncState
│   ├── repository/                 NoteRepository, SyncRepository (interfaces)
│   └── usecase/                    SaveNoteUseCase, SyncNotesUseCase, ExportNoteUseCase, …
├── data/
│   ├── local/
│   │   ├── db/                     StickPinDatabase, NoteDao, entities, TypeConverters, migrations
│   │   ├── ink/                    InkBlobStore, InkSerializer (versioned format v1)
│   │   └── prefs/                  SettingsDataStore
│   ├── remote/
│   │   ├── drive/                  DriveDataSource, DriveFileMapper, DriveAuthManager
│   │   └── dto/                    NoteDto (the JSON written to Drive)
│   ├── repository/                 NoteRepositoryImpl, SyncRepositoryImpl
│   └── sync/                       SyncEngine, ConflictResolver, SyncQueue
├── ui/
│   ├── theme/                      Color, Type, Theme (M3 + dynamic color)
│   ├── notes/                      NotesListScreen, NoteCard, NotesListViewModel
│   ├── editor/                     NoteEditorScreen, RichTextToolbar, ChecklistBlock, EditorViewModel
│   ├── ink/                        InkCanvas, PenToolbar, StrokeRenderer, LassoSelection
│   ├── quicknote/                  QuickNoteActivity
│   ├── settings/                   SettingsScreen, SyncStatusCard
│   └── navigation/                 StickPinNavHost, ListDetail scaffold
├── widget/
│   ├── SingleNoteWidget.kt         GlanceAppWidget + Receiver
│   ├── NotesBoardWidget.kt
│   ├── QuickInkWidget.kt
│   ├── WidgetUpdater.kt            central updateAll() trigger
│   └── config/                     Widget configuration activities
└── work/                           SyncWorker, ReminderWorker, WorkScheduler
```

---

## 4. Data model

```mermaid
erDiagram
    NOTE ||--o{ CHECKLIST_ITEM : contains
    NOTE ||--o{ INK_STROKE_BLOB : "has ink layer"
    NOTE ||--o{ ATTACHMENT : embeds
    NOTE ||--o| REMINDER : "may have"
    NOTE ||--o| WIDGET_BINDING : "pinned to"

    NOTE {
        string id PK "UUID — stable across devices"
        string title
        string richTextJson "formatting spans"
        string color "enum NoteColor"
        bool isPinned
        bool isArchived
        long createdAt
        long modifiedAt "drives conflict resolution"
        long deletedAt "null unless in trash"
        int sortOrder "manual ordering"
        string driveFileId "null until first sync"
        long lastSyncedAt
        string syncState "SYNCED|DIRTY|CONFLICT"
    }
    CHECKLIST_ITEM {
        string id PK
        string noteId FK
        string text
        bool isChecked
        int position
    }
    INK_STROKE_BLOB {
        string id PK
        string noteId FK
        string filePath "app-private, versioned format"
        int formatVersion
        string thumbnailPath "for widget rendering"
    }
    ATTACHMENT {
        string id PK
        string noteId FK
        string localPath
        string driveFileId
        string mimeType
    }
    REMINDER {
        string id PK
        string noteId FK
        long triggerAtMillis
        string repeatRule
    }
    WIDGET_BINDING {
        int glanceWidgetId PK
        string noteId FK
        string widgetType "SINGLE|BOARD|QUICK_INK"
    }
```

`modifiedAt` + `syncState` are the two fields the entire sync design hangs on — everything else is presentation.

---

## 5. Ink pipeline (S Pen)

```mermaid
flowchart LR
    Pen["S Pen<br/>MotionEvent"] --> Filter{"Tool type?"}
    Filter -->|"STYLUS"| Route["Route to ink layer"]
    Filter -->|"FINGER while<br/>stylus down"| Reject["Palm rejection<br/>(drop event)"]
    Filter -->|"FINGER, no stylus"| Scroll["Pan / scroll canvas"]

    Route --> Btn{"Barrel button<br/>held?"}
    Btn -->|"yes"| Eraser["Eraser tool"]
    Btn -->|"no"| Tool["Active tool<br/>pen · highlighter · lasso"]

    Tool --> Build["StrokeBuilder<br/>pressure → width<br/>tilt → shape"]
    Build --> Front["Front-buffered render<br/>(low latency, wet strokes)"]
    Front --> Commit["Commit on lift<br/>→ dry stroke layer"]
    Eraser --> Commit
    Commit --> Undo["Undo/redo stack<br/>(command pattern)"]
    Commit --> Auto["Autosave debounce<br/>→ InkBlobStore"]
    Auto --> Thumb["Regenerate thumbnail<br/>→ widget update"]
    Auto -.->|"if enabled"| MLKit["ML Kit recognition<br/>→ searchable text"]

    style Reject fill:#FFCDD2,stroke:#C62828,color:#000
    style Front fill:#FFE082,stroke:#F9A825,color:#000
```

**Why front-buffered rendering matters:** normal Compose recomposition puts a frame or two of latency between the pen tip and the ink. On a 120 Hz Tab S11 Ultra with an S Pen, that gap is visible and makes writing feel wrong. The wet-stroke front buffer draws ahead of the compositor, then hands off to the normal dry layer on pen-lift.

---

## 6. Drive sync flow

```mermaid
sequenceDiagram
    participant U as User
    participant E as Editor
    participant R as NoteRepository
    participant DB as Room
    participant Q as SyncQueue
    participant W as SyncWorker
    participant D as Drive API

    U->>E: edits note / draws stroke
    E->>R: saveNote(note)
    R->>DB: upsert(syncState = DIRTY)
    R->>Q: enqueue(noteId)
    R-->>E: Flow emits → UI + widgets refresh

    Note over W: WorkManager trigger<br/>(network available / periodic)
    W->>Q: drain pending
    W->>D: list remote changes since lastSyncToken
    D-->>W: remote metadata

    alt local DIRTY only
        W->>D: upload JSON + ink + images
        W->>DB: syncState = SYNCED, store driveFileId
    else remote newer, local clean
        W->>D: download
        W->>DB: replace note
    else both changed (conflict)
        W->>DB: keep local as-is
        W->>DB: insert remote as "Note (conflict copy)"
        W->>DB: syncState = CONFLICT
        W->>U: notification — review conflict
    end

    W->>W: exponential backoff on failure
```

**Chosen strategy:** last-write-wins by `modifiedAt`, but *never destructive* — a true conflict always produces a second note rather than discarding a version. Losing handwritten notes silently is the one failure mode that would make the app untrustworthy.

---

## 7. Widget update path

```mermaid
flowchart TD
    Edit["Note changed<br/>(editor, quick-add, or sync)"] --> Repo["NoteRepositoryImpl"]
    Repo --> Room[("Room")]
    Repo --> Updater["WidgetUpdater"]

    Room -->|"Flow<List<Note>>"| App["App UI recomposes"]

    Updater --> Which{"Which widgets<br/>are affected?"}
    Which -->|"bound to this note"| Single["SingleNoteWidget<br/>.update(glanceId)"]
    Which -->|"any board"| Board["NotesBoardWidget<br/>.updateAll()"]

    Single --> Render["Glance composition<br/>text or ink thumbnail"]
    Board --> Render
    Render --> Host["One UI launcher<br/>portrait + landscape sizes"]

    Host -.->|"tap note"| Deep["Deep link → editor"]
    Host -.->|"tap +"| QuickAdd["QuickNoteActivity"]
    Host -.->|"tap pen"| InkNew["Blank ink canvas"]

    style Host fill:#FFE082,stroke:#F9A825,color:#000
```

Widgets use `SizeMode.Responsive` with explicit layouts for the tall (portrait) and wide (landscape) cells so the marked home-screen region looks deliberate in both orientations rather than stretched.

---

## 8. Milestone → architecture mapping

| Milestone | Components built |
|---|---|
| 1 · Scaffold | `di/`, theme, Application, Gradle setup |
| 2 · Notes CRUD | `domain/model`, Room, `NoteRepositoryImpl`, list + editor screens |
| 3 · Rich text | `RichTextToolbar`, `ChecklistBlock`, formatting spans in `richTextJson` |
| 4 · Ink | `ui/ink/`, `InkBlobStore`, `InkSerializer`, palm rejection |
| 5 · Widgets | `widget/`, `WidgetUpdater`, pinning API, `QuickNoteActivity` |
| 6 · Drive | `data/remote/`, `data/sync/`, `SyncWorker`, `DriveAuthManager` |
| 7 · Polish | reminders, PDF/PNG export, adaptive two-pane, keyboard shortcuts |

Each row is independently buildable and testable on the tablet — the reason the milestone order is what it is.
