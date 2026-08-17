# Material 3 Expressive Design Migration

This plan details the steps to migrate the Notes app to the Material 3 Expressive design language. This involves updating the typography, color scheme, shapes, and overall UI components to be more dynamic, personality-driven, and modern.

## User Review Required

> [!IMPORTANT]
> This change will significantly alter the visual identity of the app. The current Calibri-based theme will be replaced with a more expressive typography and a vibrant color palette.

## Proposed Changes

### Theme & Styling

#### [MODIFY] [Color.kt](file:///C:/AI-Projects/notes/app/src/main/java/com/example/ui/theme/Color.kt)
- Define a more vibrant and expressive color palette with higher contrast.
- Add specific "expressive" accent colors.

#### [MODIFY] [Type.kt](file:///C:/AI-Projects/notes/app/src/main/java/com/example/ui/theme/Type.kt)
- Update `Typography` to use more expressive font weights and sizes.
- Introduce large `Display` styles for key screens (Notes List, Chat).
- If possible, transition to a more modern font (e.g., system sans-serif with varying weights).

#### [MODIFY] [Theme.kt](file:///C:/AI-Projects/notes/app/src/main/java/com/example/ui/theme/Theme.kt)
- Update `MaterialTheme` to use expressive `Shapes`.
- Fine-tune `ColorScheme` to leverage the new vibrant colors.

### UI Components

#### [MODIFY] [NotesApp.kt](file:///C:/AI-Projects/notes/app/src/main/java/com/example/ui/NotesApp.kt)
- Update `NotesListScreen` to use larger, expressive headlines.
- Refactor `NoteCard` to use expressive shapes (e.g., asymmetric rounded corners).
- Update `ChatViewScreen` to use more dynamic spacing and expressive typography in bubbles.
- Enhance animations for screen transitions and interactions.

## Verification Plan

### Manual Verification
- Deploy the app and verify the visual changes on all screens:
    - **Notes List:** Check if the headlines are bold and expressive, and cards have modern shapes.
    - **Chat View:** Ensure the bubble styles and typography look modern and distinct.
    - **Settings:** Verify the new color scheme is applied consistently.
- Verify both Light and Dark modes.
