# Security Audit — MemeGallery Android App

## MEDIUM-HIGH — FileProvider scope too broad

**File:** `app/src/main/res/xml/file_provider_paths.xml:8`

```xml
<external-path name="meme_images" path="." />
```

`path="."` authorizes the FileProvider to serve **any file under the external storage root** (`/sdcard/`), not just the `MemeGallery/` subdirectory. While the FileProvider is `exported="false"` and URI grants are required, the `shareImage()` function (`SearchScreen.kt:196`) passes `image.path` directly to `getUriForFile()`. Any path stored in the database (which accepts whatever `rescan()` finds) can be served to a receiving app via the share sheet. The path should be scoped to the specific subdirectory:

```xml
<!-- Current: exposes all of /sdcard/ -->
<external-path name="meme_images" path="." />

<!-- Should be: scoped to just the gallery folder -->
<external-path name="meme_images" path="MemeGallery/" />
```

---

## MEDIUM-HIGH — Arbitrary scan path with no validation

**Files:** `SettingsScreen.kt:161`, `ImageRepository.kt:27-33`

The scan folder is a free-form text field (`OutlinedTextField`). The value is saved verbatim to DataStore and passed directly to `repo.rescan(folderText)`. Inside `rescan()`, `folder.walkTopDown()` recursively scans every subdirectory — and Java's `walkTopDown` **follows symlinks by default**. There is zero path validation: a user (or someone who got access to the settings) can point the scan at `/sdcard/`, `/proc/`, or any symlinked path. Every discovered file path then goes into the Room database and becomes servable through the FileProvider.

Recommended mitigations:
- Validate the resolved canonical path starts with the expected base (`Environment.getExternalStorageDirectory()`)
- Pass `followLinks = false` to `walkTopDown()` (Kotlin's `FileTreeWalk` supports this)

---

## MEDIUM — `allowBackup="true"` enables data extraction

**File:** `AndroidManifest.xml:11`

```xml
android:allowBackup="true"
```

With the default setting, the Room database (`meme_gallery.db`) and DataStore settings file are included in Android cloud/local backups. On pre-Android-12 devices, `adb backup` can extract these without root, leaking the full list of image file paths and any user-edited tags. On a shared or work device this is a metadata privacy concern.

---

## LOW — Sidecar `.tags` files are trusted without sanitization

**File:** `TagParser.kt:28-35`

```kotlin
val sidecar = File(imageFile.parent, "${imageFile.nameWithoutExtension}.tags")
return sidecar.readText()
    .split(Regex("[,\\n]+"))
    .map { it.trim().lowercase() }
```

`.tags` files live on external storage, which any other app with file access can write. A malicious or compromised app could place a crafted `.tags` file next to an image and inject arbitrary tags into the search index, manipulating what images appear for which queries. There is no size limit on what is read (a huge `.tags` file would be read entirely into memory). This is a low-severity concern given the app's local-only threat model, but worth noting.

---

## LOW — No file existence check before sharing

**File:** `SearchScreen.kt:194-205`

`getUriForFile()` is called with `image.path` without verifying the file still exists on disk. If the file was deleted after the last scan, this throws an uncaught `IllegalArgumentException`, crashing the activity. Not a security issue but a robustness gap adjacent to the FileProvider path concerns.

---

## Informational — `Environment.getExternalStorageDirectory()` is deprecated

**File:** `PreferencesManager.kt:34`

Deprecated since API 29. On current Android it continues to work but may behave differently on some device configurations. The recommended replacement is `Context.getExternalFilesDir(null)` or `MediaStore`, but this would change the user-visible path.

---

## Summary

| Severity | Finding | File |
|---|---|---|
| Medium-High | FileProvider `path="."` exposes all of `/sdcard/` | `file_provider_paths.xml:8` |
| Medium-High | Arbitrary scan path, no validation, symlinks followed | `SettingsScreen.kt:161`, `ImageRepository.kt:32` |
| Medium | `allowBackup="true"` — DB extractable via adb backup | `AndroidManifest.xml:11` |
| Low | `.tags` sidecar files trusted without size limit or sanitization | `TagParser.kt:28` |
| Low | No file existence check before `getUriForFile()` | `SearchScreen.kt:194` |
| Info | `getExternalStorageDirectory()` deprecated | `PreferencesManager.kt:34` |

The most impactful fix to prioritize is scoping the FileProvider paths to the specific gallery subdirectory — it is a one-line XML change with the highest blast-radius reduction.
