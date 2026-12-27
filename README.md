# Jarvis Files

A local file manager for Android 11 and newer. Browse shared storage, find files by type or size, and organize folders without an account or network connection.

[Download the v1.0 APK](https://github.com/CerealNose/JarvisFile/releases/download/v1.0/JarvisFiles.apk) · [Release notes](https://github.com/CerealNose/JarvisFile/releases/tag/v1.0) · [Report a problem](https://github.com/CerealNose/JarvisFile/issues)

**Development preview** · Tested on a POCO M8 5G running Android 16. The APK signature and standalone filesystem checks also passed.

## Screenshots

| List view | Grid view | File actions |
| --- | --- | --- |
| ![Folders and files in a list](screenshots/list.png) | ![Two-column folder grid](screenshots/grid.png) | ![Actions for Notes.txt](screenshots/actions.png) |

Captured on Android 16 using a temporary folder with sample files.

### Device test results

The published v1.0 APK installed and launched successfully. With All files access enabled, search found the test folder. Switching between list and grid views worked. Creating and extracting a ZIP preserved the sample text. Moving the original to Trash removed it from the folder, and restoring it returned it to the original path. A byte comparison matched the extracted copy.

Testing covered one phone and internal shared storage. Removable storage, sharing with other apps and large batch operations remain unverified.

## Install

1. Download **JarvisFiles.apk** from the release above. The source code ZIP is for development.
2. Open the APK on an Android 11+ device. If prompted, allow your browser or file manager to install apps from this source. You can turn that permission off again after installation.
3. Launch **Jarvis Files**, tap **Open storage settings**, enable **All files access** for the app, and return to it.

The package name is `dev.jarvis.files`. The APK is signed with a development key. Android requires a matching signing key for in-place updates. Before uninstalling to switch builds, restore anything you want to keep from Trash.

## Explore your storage

| Goal | How to do it |
| --- | --- |
| Switch storage | Tap the free-space value on the storage card. The menu lists writable volumes Android makes available. |
| Open common folders | Use Downloads, DCIM or Documents on the Browse screen. |
| Find a file | Open a folder and tap Search. The app matches names in that folder and its subfolders, ignoring case. |
| Find large files | Swipe across the category strip and tap Large for files of at least 100 MiB. |
| Browse by type | Choose Images, Videos, Audio, Docs or ZIP. Images can display thumbnails. |
| See recent changes | Recent shows up to 150 files by modification time on the selected volume. |
| Change the view | Switch between Grid and List. More offers sorting, hidden files, refresh and selection. |
| Keep shortcuts | Use the three-dot menu to add a file or folder to Starred. Shortcuts follow paths, so add them again after a move or rename. |

## Organize files

Tap **+ New** in a folder to create a folder or an empty file. Tap a file to open it in a compatible app. The three-dot menu provides details, rename, sharing and other actions. Long-press an item, tap additional items, then open the selection menu for batch actions.

**Copy or move** by choosing the action, browsing to the destination, and tapping **Copy here** or **Move here**. A conflicting name stops the batch. Earlier successful operations remain in place. Check both locations if a batch stops. Keep the app open during long operations.

**Create a ZIP** by selecting items and choosing **Compress to ZIP**. The archive is saved alongside the first selected item. To unpack, tap a ZIP and choose **Extract beside ZIP**. Extraction creates a new folder, rejects unsafe paths, limits archives to 20,000 entries and 4 GiB of unpacked data, and reserves 32 MiB of free space.

## Trash and recovery

Moving an item to Trash keeps it on the same volume in a hidden `.JarvisTrash` directory. It still occupies space. Open **Trash** and use **Details** to check the original path, then choose **Restore** or **Delete permanently**. Permanent deletion also removes folder contents.

- If the original parent folder is gone, recreate it before restoring. Resolve any conflicting name first.
- Reconnect removable storage to access its trashed items.
- **Restore important items before clearing app data or uninstalling.** The original paths are stored in app preferences. If those records are lost, use another file manager with hidden files enabled to look inside `.JarvisTrash` on the original volume.

## Permissions and privacy

Android's **All files access** permission lets the app manage files across shared storage. Android still restricts private app directories and some system locations. The app has no internet permission, analytics SDK or account system. Settings, starred paths and trash records are stored locally. Opening or sharing a file grants the receiving app read access to that file. That app's own privacy practices apply.

## Build from source

Use JDK 17, Gradle 8.9, Android SDK Platform 35 and Android SDK Build Tools 35.0.0. The project uses Android Gradle Plugin 8.7.3 and the Android framework. Minimum API 30, target API 35.

Clone the project and configure the SDK location through Android Studio or ANDROID_HOME. The repository uses an installed Gradle distribution and does not include a wrapper.

```sh
git clone https://github.com/CerealNose/JarvisFile.git
cd JarvisFile
gradle :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. The published preview was built directly with Android SDK tools. The Gradle build path has not been verified.

### Run the filesystem checks

From the repository root with a JDK on PATH, run

```sh
javac -d build/test app/src/main/java/dev/jarvis/files/Ops.java tests/OpsTest.java
java -cp build/test dev.jarvis.files.OpsTest
```

The checks use a temporary directory to exercise copy, move, name conflicts, recursive-copy prevention, ZIP round trips, path traversal rejection and cleanup. They do not cover Android permissions, content sharing or UI behavior.

### Project layout

- [Main.java](app/src/main/java/dev/jarvis/files/Main.java) handles navigation, search, thumbnails, selection and trash records.
- [Ops.java](app/src/main/java/dev/jarvis/files/Ops.java) implements filesystem and ZIP operations.
- [Reader.java](app/src/main/java/dev/jarvis/files/Reader.java) provides read-only file access for opening and sharing.
- [OpsTest.java](tests/OpsTest.java) runs the standalone checks.

## Reporting issues

Include the Android version, device model, storage type, steps to reproduce and the error message. Remove private filenames, paths and personal information from screenshots before posting.

