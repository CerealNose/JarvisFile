# Jarvis Files

[![Google Play – internal testing](https://img.shields.io/badge/Google_Play-Internal_testing-087F5B?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=dev.jarvis.files) [![Download the public APK v1.0](https://img.shields.io/badge/APK-v1.0-1976D2?logo=android&logoColor=white)](https://github.com/CerealNose/JarvisFile/releases/download/v1.0/JarvisFiles.apk) [![Join Jarvis Pocket Works Testers](https://img.shields.io/badge/Join-Jarvis_Pocket_Works_Testers-673AB7?logo=googlegroups&logoColor=white)](https://groups.google.com/g/jarvis-pocket-works-testers)

**Want to test Jarvis Files?** Join the group with your Google Play account, then check the group for the separate Play opt-in link when the closed test opens.

**Google Play 1.3** is for enrolled testers only. Sign in with the Google account you used to join the test. The public **APK 1.0** is the earlier phone build without TV support.

A local file manager for Android 11 and newer. Browse shared storage, find files by type or size, and organize folders without an account or network connection.

## Version 1.3 · Android TV preview

![Jarvis Files TV launcher banner](app/src/main/res/drawable-xhdpi/tv_banner.png)

Build 4 is on the Google Play internal testing track. Android TV distribution through Play is still pending. The source supports Android 11 and later on phones and TVs. The banner above is the launcher artwork. A physical NVIDIA SHIELD test is still pending.

On TV, use the D-pad to move the highlighted outline. Press OK on an item and choose **Open folder**, **Open with** or a file action. To work with several items, choose **Select for multiple actions**, mark the other items, then open the selected count at the top. Back clears the selection or goes up one folder.

**Testing on a SHIELD?** Check that the launcher tile appears, grant All files access, then try copying a disposable file and restoring it from Trash. If a control is unreachable, [report the last focused item and the direction you pressed](https://github.com/CerealNose/JarvisFile/issues). Include the model and SHIELD Experience version. Keep personal filenames out of screenshots.

The file-operation and analysis tests passed locally. The signed bundle passed validation. Play device eligibility alone does not confirm remote navigation, storage access or USB behaviour on an individual TV.

## Earlier public APK · version 1.0

The download below predates TV support. Its signing key differs from Google Play's. Restore anything you want to keep from Trash before switching installations.

[Download the v1.0 APK](https://github.com/CerealNose/JarvisFile/releases/download/v1.0/JarvisFiles.apk) · [Release notes](https://github.com/CerealNose/JarvisFile/releases/tag/v1.0) · [Report a problem](https://github.com/CerealNose/JarvisFile/issues)

**Development preview** · Tested on a POCO M8 5G running Android 16. The APK signature and standalone filesystem checks also passed.

## Storage and editing tools introduced in 1.2

**Storage analysis** shows totals by immediate subfolder, files directly in the folder and the ten largest files. Tap a row to explore. Use the Browse shortcut for a whole volume or More → Analyze this folder for a smaller scan.

**Find duplicates** groups non-empty files by size and SHA-256 content hash. The extra space estimate counts all but one file in each group. Review the full paths before moving any copies to Trash. Scans never delete anything. Trashed copies still occupy storage until permanently removed.

Both scans skip Trash, symbolic links and inaccessible paths. The hidden files setting applies to both. Results cover readable files and can differ from Android’s total used space. Cancel a scan by tapping Cancel.

**Text editor** opens from + New → Text document or the file menu → Edit text. It supports UTF-8 text up to 512 KiB. Save checks for external changes and uses an atomic replacement in the same directory. If the storage provider cannot replace the file atomically, saving fails rather than deliberately overwriting it in place. Save before leaving the app. Unsaved drafts are held in memory.

**Support Jarvis Files** under More opens a draft in your email app if you choose to ask about tipping. All features are free. There is no in-app checkout. [Ask about a voluntary tip](mailto:jarvisapps.uk@gmail.com?subject=Supporting%20Jarvis%20Files).

The local filesystem tests cover the new tools. Device screenshots and Android test results below are for the 1.0 preview.

## Phone screenshots from version 1.0

| List view | Grid view | File actions |
| --- | --- | --- |
| ![Folders and files in a list](screenshots/list.png) | ![Two-column folder grid](screenshots/grid.png) | ![Actions for Notes.txt](screenshots/actions.png) |

| Multi-select | Batch actions | Select all |
| --- | --- | --- |
| ![Two selected files](screenshots/selection.png) | ![Actions for two files](screenshots/batch.png) | ![100 selected test files](screenshots/hundred.png) |

| Destination picker | File details | Trash |
| --- | --- | --- |
| ![Copy 100 files into Target](screenshots/hundred-copy.png) | ![Path, type, size and modification time](screenshots/details.png) | ![Restore or delete the test folder](screenshots/trash.png) |

<details>
<summary>View options, sorting and hidden files</summary>

| View options | Sort order | Largest first |
| --- | --- | --- |
| ![View menu](screenshots/options.png) | ![Three sort options](screenshots/sort.png) | ![Hidden files enabled with files sorted by size](screenshots/largest.png) |

</details>

Captured on Android 16 using temporary folders with sample files.

### Device test results

**POCO M8 5G · Android 16 · v1.0 · internal shared storage**

The published APK installed and launched. With All files access enabled, the app copied **100 small text files** into an empty folder in one operation. All 100 copies matched their sources byte for byte. After the copied folder was moved to Trash and permanently deleted, all 100 source files remained.

| Feature | What was verified |
| --- | --- |
| Browse | List and grid views, PNG thumbnail, refresh, storage picker and shortcuts to Downloads, DCIM and Documents |
| Find files | Folder search, recently modified entries, hidden-file toggle and sorting by name, modification time and size |
| Categories | Images, Videos, Audio, Docs and ZIP found matching names. Large included a file exactly 100 MiB in size. Video, audio and ZIP filter checks used filename placeholders. |
| Organize | Created a folder and an empty file, renamed the file, inspected details, added and removed a star, selected individual files and selected all |
| Copy and move | Compared both files in a two-file copy, verified a same-name move was blocked, then moved one copy into a different folder and checked its contents |
| ZIP and recovery | Created and extracted a ZIP. Restored the original from Trash and compared it byte for byte with the extracted copy. |
| Android integration | Open with displayed the Android app picker. Share displayed the system share sheet. Both were dismissed without choosing a recipient or another app. |

**Coverage limits** · No removable volume was mounted. Reading files in a receiving app, completing a share, cross-volume transfers, and performance with large payloads remain unverified. The 100-file check measured file count, not throughput.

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

[Read the Jarvis Files privacy policy](PRIVACY.md)

Android's **All files access** permission lets the app manage files across shared storage. Android still restricts private app directories and some system locations. The app has no internet permission, analytics SDK or account system. Settings, starred paths and trash records are stored locally. Opening or sharing a file grants the receiving app read access to that file. That app's own privacy practices apply.

## Build from source

Use JDK 17, Gradle 8.11.1, Android SDK Platform 36 and Android SDK Build Tools 35.0.0. The project uses Android Gradle Plugin 8.10.1 and the Android framework. Minimum API 30, target API 36.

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
javac -encoding UTF-8 -d build/test app/src/main/java/dev/jarvis/files/Ops.java app/src/main/java/dev/jarvis/files/FileTools.java tests/OpsTest.java tests/ToolsTest.java
java -cp build/test dev.jarvis.files.OpsTest
java -cp build/test dev.jarvis.files.ToolsTest
```

The checks use a temporary directory to exercise copy, move, name conflicts, recursive-copy prevention, ZIP round trips, path traversal rejection and cleanup. They do not cover Android permissions, content sharing or UI behavior.

### Project layout

- [Main.java](app/src/main/java/dev/jarvis/files/Main.java) handles navigation, search, thumbnails, selection and trash records.
- [Ops.java](app/src/main/java/dev/jarvis/files/Ops.java) implements filesystem and ZIP operations.
- [Reader.java](app/src/main/java/dev/jarvis/files/Reader.java) provides read-only file access for opening and sharing.
- [OpsTest.java](tests/OpsTest.java) runs the standalone checks.

## Reporting issues

Include the Android version, device model, storage type, steps to reproduce and the error message. Remove private filenames, paths and personal information from screenshots before posting.
