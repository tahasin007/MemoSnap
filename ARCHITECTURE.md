# Architecture

This document explains how MemoSnap is built and why, for anyone who wants to change it. For what
the app does and how to build it, see the [README](README.md).

## Overview

MemoSnap has one Gradle module, one activity and one feature, notes. It follows MVVM with a
repository layer:

```mermaid
flowchart TD
    Screen["Screen (Compose)"] -- events --> ViewModel
    ViewModel -- state --> Screen
    ViewModel --> UseCase["Use case, if there is a rule"]
    ViewModel --> Repository["Repository interface"]
    UseCase --> Repository
    RepositoryImpl["Repository implementation"] -. implements .-> Repository
    RepositoryImpl --> Room[("Room database")]
    ViewModel --> ImageStore
    ImageStore --> Files[("Image files")]
```

State flows up and events flow down. A screen sends events such as `AddEditNoteEvent.EnteredTitle` to
its ViewModel, and redraws when the state changes. It never changes data itself.

## Packages

All paths are below `app/src/main/java/com/android/memosnap`.

| Package | Contents |
|---|---|
| `launcher` | `LauncherActivity`, the only activity |
| `app` | The application class, the root composable and undoing a deletion |
| `core/theme` | Color schemes and note colors |
| `core/navigation`, `core/screens` | The navigation graph and its routes |
| `core/database` | The Room database and its migrations |
| `core/image` | `ImageStore`, which keeps photos as files |
| `core/di` | Hilt modules |
| `core/component` | Composables shared by several screens |
| `feature/note/domain` | Models, repository interfaces and use cases |
| `feature/note/data` | Room entities, DAOs, mappers and repository implementations |
| `feature/note/presentation` | One package per screen, with its composables and ViewModel |
| `feature/note/util` | Markdown parsing and formatting helpers |

Rules for dependencies:

- `domain` is plain Kotlin. It does not depend on Android, Room or the other layers.
- `presentation` uses `domain`, never `data`. Hilt connects the two.
- `core` is not independent of the feature: the database, the navigation graph and the Hilt module
  list what the feature provides. This would have to change before splitting the app into modules.

## Data

```mermaid
erDiagram
    Category |o--o{ note : "groups"
    note ||--o{ checklist_item : "has"
    note ||--o{ NoteTagCrossRef : ""
    notetag ||--o{ NoteTagCrossRef : ""
```

- Deleting a note also deletes its checklist items and tag links, and deleting a tag deletes its links.
  Foreign keys take care of that.
- Deleting a category keeps its notes. `categoryId` has no foreign key, so the repository clears it.
- `NoteRepository.saveNote` writes a note, its checklist items and its tags in one transaction.
- Notes are written with `@Upsert`. `REPLACE` would delete the row first, and its checklist items with it.

### Migrations

Every change to an entity needs:

1. A higher `version` in `AppDatabase`.
2. An `AutoMigration`, or a `Migration` that is registered in `AppModule`.
3. The new schema file in `app/schemas`, which the build creates. Commit it.
4. A test in `MigrationTest`.

Versions 1 to 4 were used before the first release. Their data is deleted when the app is updated. All
later versions have to be migrated.

## Decisions

### The editor owns its draft

`AddEditNoteViewModel` reads a note once and then keeps the only current copy. If it observed the
database, a change to any related table, such as a new tag, would replace what is being typed. Lists
only display data, so they do observe it.

### Saving outlives the screen

There is no save button. The editor saves half a second after the last change, when the app goes to the
background, and when it closes.

`viewModelScope` is cancelled when the editor closes, which could lose the last edit. Saves run in the
`@ApplicationScope` instead. A mutex lets only one run at a time, so an older one cannot overwrite a
newer one. A saved note that is emptied is deleted on closing, which can be undone.

### Use cases contain rules

ViewModels call repositories directly. A use case exists only if there is a rule to apply:

- `SaveNote` drops empty checklist items, keeps items only for checklists and sets the time of the edit.
- `ToggleNoteCompletion` records when a note was completed.
- `NoteDeletion` remembers the last deleted note, so that any screen can offer to undo it.

### Photos are files

The database stores the name of a photo, not its content, because changing one note makes Room read the
whole list again. `ImageStore` scales photos to at most 2048 pixels and applies their rotation.

Photos that no note uses are deleted when the app starts, once they are a day old. Deleting them earlier
would break undo.

### Formatting is Markdown

Formatting is part of the text, so it needs no extra columns and stays readable outside the app.

- `Markdown` finds the formatting in a text.
- `MarkdownEditing.kt` contains what the toolbar and the Enter key do, as functions from one text and
  selection to another.
- `MarkdownTransformation` displays it. The symbols are dimmed while editing and hidden otherwise,
  without changing the stored text.

### Notes store which color they have

The number in `note.color` identifies a `NoteColor`. The theme decides how it looks: a soft tint in the
light theme, a muted tone in the dark one. Shades can be changed without touching the database, but an
`id` must never change.

## Tests

The tests run on the JVM with Robolectric and need no device. `DatabaseTest` is their base class: it sets
up the real ViewModels and repositories with the Room database that the app uses. There are no mocks, so
the tests also cover the queries, transactions and foreign keys.

| To check | Look at |
|---|---|
| Saving, autosave and undo | `EditorSaveTest`, `EditorAutosaveTest`, `NoteDeletionTest` |
| Screens and names for screen readers | `ScreensTest` |
| Formatting | `MarkdownTest`, `MarkdownEditingTest`, `MarkdownTextTest` |
| Migrations | `MigrationTest`, `AppDatabaseTest` |
| Readable colors | `ContrastTest` |

Room delivers its results on other threads. Use `awaitEquals` or `awaitUntil` for them, not a fixed wait.

## Known gaps

- Due dates do not notify anyone yet. The `reminderAt` column is reserved for that.
- `NotesViewModel` can filter by tag, type, completion and pinning, but the home screen only offers
  categories and the search.
- The search runs in memory over all loaded notes. That is fine for hundreds of notes, but thousands
  would need full-text search in the database.
- The creation date is stored as English text, so it is not translated.
