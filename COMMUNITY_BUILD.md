# Community Edition alpha source

This independent starter uses application ID `com.swpad.community`, local Room storage,
Kotlin and Compose. It does not contain or require any original SW Pad Studio source,
cloud credentials, signing keys or user data. The repository's existing MIT license applies.

Implemented in source: novel and chapter creation, rename/delete, editor, save status,
local autosave, Unicode word count, code-point character count, case-sensitive literal
find/replace, basic read/focus modes. Character count is not a grapheme count.
PDF/DOCX export, long-document benchmarking, recovery/export/backup, localization and
release signing are not implemented yet. Wait for "Saved offline" before closing; abrupt
process termination can lose pending changes. Do not use the alpha for irreplaceable drafts.

Build with JDK 17, Android SDK 35, and Gradle 8.7 installed:
`gradle :app:testDebugUnitTest :app:assembleDebug`.
No Gradle wrapper binary is included; CI provisions Gradle automatically.
GitHub Actions produces a debug artifact, not a signed production release. Debug signatures
may change between CI runs. Uninstalling the app deletes its local data.

## Device test checklist
- Install on Android 8.0+; verify original app remains separate.
- Create a Tamil novel and chapter. Enter Tamil/English text and check word count.
- Wait for Saved offline. Close and reopen, then verify title and text.
- Replace a Tamil word, verify count and persistence.
- Verify read-only mode, focus, rename, and delete confirmation.
- Rotate or background the app during editing; check latest saved draft.
- Test 3,800–4,500 and 12,000–18,000 word chapters before claiming long-editor support.
