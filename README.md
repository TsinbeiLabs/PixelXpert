## Tsinbei Pixel Xpert

This is a **personal fork** of [siavash79/PixelXpert](https://github.com/siavash79/PixelXpert), maintained for our own Pixel devices. It is not distributed through any module repository and no support is offered — build and flash it at your own risk.

For the original project introduction, feature list, compatibility chart, installation steps, and release channels, see the [upstream repository](https://github.com/siavash79/PixelXpert).

### Differences from upstream

- Application ID and module renamed to `com.tsinbei.pixelxpert` / `TsinbeiPixelXpert`
- Xposed hooks migrated to the libxposed API (102)
- The app installs as a regular **user app** (like PixelXpert-Next) instead of being mounted as a system priv-app, so it survives OTAs and temporary root loss; existing system-app installs migrate automatically (device-protected preferences are backed up during flashing and restored on the next boot)
- Various fixes and enhancements of our own; see `CanaryChangelog.md` and the git history

### Backported from other Pixel modules

Assorted Pixel tweaks ported from the community (all GPL/MIT compatible):

- Skip face-unlock confirmation, unlimited concurrent QS tiles, background clipboard allow-list, screenshot app-name pill (PillShot), hide launcher search bar, and a custom empty-shade message — from [hxreborn/PixelInjector](https://github.com/hxreborn/PixelInjector), [biometric-bypass](https://github.com/hxreborn/biometric-bypass), and [qs-boundless-tiles](https://github.com/hxreborn/qs-boundless-tiles)
- Three-finger swipe-down screenshot — from [RovianDev/PixelSuite](https://github.com/RovianDev/PixelSuite)

### Backported from Pixel Launcher Enhanced

Launcher customizations ported from [Mahmud0808/PixelLauncherEnhanced](https://github.com/Mahmud0808/PixelLauncherEnhanced) (GPL-3.0):

- Status bar / top shadow / page indicator appearance, wallpaper-dim restart prevention, and opacity controls for the search bar, drawer, recents, and folders
- Home, drawer, and folder grid layout (rows/columns), icon/text size, and free widget resizing
- Notification dot count and per-app dot blocking, custom themed icon colors
- Dock disable and spacing, drawer scrollbar hiding, and app-drawer disable
- Home double-tap and pinch gestures, recents memory info, recents app locking, and freeform gestures

### Backported from Pixel Taskbar Enabler

Taskbar and bubble enhancements ported from [beymans-code/pixel-taskbar-enabler](https://github.com/beymans-code/pixel-taskbar-enabler):

- Whole-taskbar visual scaling (touch targets and app insets follow) with Android 17 support
- Taskbar dock icon count control
- Mobile-style recents while the taskbar is enabled, bottom-aligned grid rows, and recents header icon scaling
- Bottom bubble layout (one-handed bubbles) with a configurable dismiss target position

### Backported from PixelXpert-Next

The following features and fixes were ported from [anirudhgupta109/PixelXpert-Next](https://github.com/anirudhgupta109/PixelXpert-Next/):

- Caffeine QS tile (keep the screen awake, timed or infinite)
- High Brightness Flashlight QS tile and gesture integration, using the Pixel experimental torch API
- Brightness slider below QS tiles / always-visible brightness slider in collapsed (Quick) QS
- Pin wireless ADB to a static port via an internal TCP forwarder
- Easy Unlock through the native `LockPatternUtils` auto-confirm mechanism, with a direct-boot (FBE) safeguard
- Shuffle PIN fix for the Compose-based lock screen bouncer
- Android 17 Compose status bar clock support: clock repositioning (left/center/right), custom clock formats and custom text variables, show-seconds and 24-hour leading-zero handling, plus a new "move clock to bottom row" option for multi-row notification icons
- Carrier text hook fixes (duplicate hooks, renamed SystemUI fields, keyguard root view fallback)
- Android 17 fixes: background camera/torch access from the framework, network traffic freeze and fake spikes, `calculateChargingSpeed` signature change, one-finger QS pulldown on CP3A/CP41, status bar icon hiding, default notification expansion, immediate lock on double-tap-to-sleep, long-press power remapping, and A17 build-ID detection
- Hardening: concurrent-safe modpack list, null-safe class reflection, dialer call-recording/notes TTS suppression
- Compose right-side clock placement and right-side network traffic container resolution

### Backported from NativeComplements

Selected implementations adapted from [AIXINJUELUOAI/NativeComplements](https://github.com/AIXINJUELUOAI/NativeComplements) (Apache-2.0):

- Status bar content vertical offset, independent of status bar height
- Simple native rotation suggestion glyph and icon scaling in SystemUI and Pixel Launcher
- Notification body-click AOSP freeform windows for background apps, excluding fullscreen foreground tasks, calls and alarms; shared inset-aware window bounds for launcher and notification entry points
- Stacked Compose dual-SIM support for existing combined-signal and mobile-icon hiding preferences, retaining native signal levels and subscription identities
- ZIP/MTZ dual-layer launcher icon imports, theme-directory selection, per-app original-icon exclusions, monochrome foreground masks and per-package cache refresh/restoration

Sources, changes, and upstream resource credits are recorded in [NativeComplements-NOTICE.txt](app/src/main/resources/META-INF/licenses/NativeComplements-NOTICE.txt); its Apache license and notice are included in the APK. Third-party icon artwork is supplied by the user.

### AOSP Perfect Icons integration

Under **Theme → Launcher icon overrides**, choose **Icon source → AOSP Perfect Icons**, then enable **Use selected icons**. Install the [AOSP Perfect Icons APK](https://github.com/TsinbeiLabs/AOSP-Perfect-Icons) separately; its adaptive resources and component mappings are read directly from the installed package. Existing ZIP/MTZ imports remain selectable, and importing an archive selects that library. The separate **System UI icon packs** page handles compatible packs for System UI and Settings graphic resources.

The integration preserves the pack's background and foreground layout, matches activity components before explicit package mappings, supports per-app original-icon exclusions, and refreshes affected packages on source or package changes. Missing monochrome layers are derived from the transparent foreground for themed icons. Disabling overrides restores affected native icons. Use one Launcher icon replacement module at a time; remove Launcher from Global Icon Pack's scope when validating this integration.

Artwork originates from [elliana-wt/Pixel-Launcher-Icons](https://github.com/elliana-wt/Pixel-Launcher-Icons), maintained and extended by Hsukqi Lee in **TsinbeiLabs/AOSP-Perfect-Icons** (GPL-3.0). PixelXpert does not bundle the pack's artwork. See [the icon pack review](ICON_PACK_REVIEW.md) for device findings and validation steps.

### Community update review

The November 28–30 follow-up adds an experimental **Duo status bar** (battery,
Wi-Fi and up to two SIM signals), optional progress from separately installed
[Punch-hole Download Progress](https://github.com/hxreborn/punch-hole-download-progress),
Google DocumentsUI default date sorting, a now-playing title chip and a
notification-progress chip. The two chips share a bounded start-side container,
leave native icons intact and hide on the lock screen or during pinned heads-up
notifications. The progress chip displays one task with determinate notification
progress; it does not classify every task as a download. Both chips are display-only.
Ongoing-notification protection uses the existing QS setting, not a duplicate switch.
Lockscreen gestures now share the active window-root path across Scene and view
pipelines, with actual double-tap detection and event-driven torch-session cleanup.
Shortcut transparency now preserves activated/selected backgrounds and native
drawable state. **Phone → Hide call transcription feedback** optionally removes
Google Phone's transcription-feedback chips and notifications; reopen Phone
after changing it.
Duo follows system visibility changes while enabled and restores their latest state
when disabled. Ring values use short transitions that respect disabled system
animations, and state descriptions are available in English and Simplified Chinese.
The chips use remaining start-side width after native content and subscribe to
native heads-up pin/unpin events.
Duo replaces the entire supported system icon cluster, including secondary icons;
do not enable the standalone Duo module alongside this implementation.
These changes require device validation. PHDP supplies progress, not a measured
per-download network speed. Its styling and animations are not reproduced here.
The device handoff is in [COMMUNITY_DEVICE_CHECKLIST.md](COMMUNITY_DEVICE_CHECKLIST.md).
See [Community-NOTICE.txt](app/src/main/resources/META-INF/licenses/Community-NOTICE.txt)
for pinned sources and modifications. The APK includes this notice and the project GPL-3.0 text.

See [the November 2026 review](COMMUNITY_REVIEW.md) for the latest PixelXpert-Next follow-up items and an assessment of NativeComplements features and implementation tradeoffs.

### Build

```
./gradlew build          # or: gradlew.bat build on Windows
./makeMagisk.bat         # packages PixelXpert.zip from MagiskModBase + built APK
```

Requires the Android SDK and a JDK 21+. Release builds additionally need `ReleaseKey.properties` or `PIXELXPERT_*` signing environment variables.

### Credits / Thanks

- [kvmy666/duoStatusBar](https://github.com/kvmy666/duoStatusBar) — Duo ring presentation and integration design (GPL-3.0)
- [hxreborn/punch-hole-download-progress](https://github.com/hxreborn/punch-hole-download-progress) — optional Duo download-progress protocol (GPL-3.0); installed separately
- [hxreborn/PixelInjector](https://github.com/hxreborn/PixelInjector) — file-picker date sorting, now-playing and notification-progress chips, idle shortcut background handling, and Google Phone transcription-feedback hiding (GPL-3.0-only)

- [PixelXpert](https://github.com/siavash79/PixelXpert) — brought to you by @siavash79 & @ElTifo
- [anirudhgupta109/PixelXpert-Next](https://github.com/anirudhgupta109/PixelXpert-Next/) by Anirudh Gupta and contributors, for the features and fixes backported into this fork (GPLv3)
- [beymans-code/pixel-taskbar-enabler](https://github.com/beymans-code/pixel-taskbar-enabler) by beyman-dev, for the taskbar scaling, dock icon count, mobile recents, and bubble layout enhancements (GPLv3)
- [hxreborn/PixelInjector](https://github.com/hxreborn/PixelInjector), [biometric-bypass](https://github.com/hxreborn/biometric-bypass) and [qs-boundless-tiles](https://github.com/hxreborn/qs-boundless-tiles) by hxreborn, for the biometric bypass, unlimited QS tiles, background clipboard, PillShot, hide search bar, and empty-shade message tweaks (GPLv3 / MIT)
- [RovianDev/PixelSuite](https://github.com/RovianDev/PixelSuite) by RovianDev, for the three-finger screenshot gesture (GPLv3)
- [Mahmud0808/PixelLauncherEnhanced](https://github.com/Mahmud0808/PixelLauncherEnhanced) by Mahmud0808 (DrDisagree), for the launcher grid, appearance, icon, dock, gesture, and recents enhancements (GPLv3)
- eXtreames for the original PillShot screenshot app-name stamp
- [chenxiaolong/PixelLight](https://github.com/chenxiaolong/PixelLight) by Andrew Gunnerson, for the High Brightness Flashlight implementation (GPLv3)
- [LineageOS](https://review.lineageos.org/c/LineageOS/android_frameworks_base/+/491217) contributors (Keith Mok, chillger, Michael Bestas, Pranav Vashi; icon by Mayur Varde) for the original Caffeine tile implementation
- DrDisagree (@Mahmud0808) for the original QS brightness slider implementation in Iconify
- Android Team
- @topjohnwu for Magisk
- @rovo89 for Xposed
- Team LSPosed
- [LSPosed/CorePatch](https://github.com/LSPosed/CorePatch) for package-manager signature bypass compatibility research (GPLv2)
- apsun@github for remote-preferences
- @nijel8 for double-tap to wake
- [Juby210/AppInfoFix](https://github.com/Juby210/AppInfoFix) by Juby210 for the app info version-code and user-app enable/disable enhancements (MIT License)
- [theDjay2529/TouchMeNot](https://github.com/theDjay2529/TouchMeNot) by Dhananjaya K for the lockscreen power-menu, sensitive Quick Settings, and ringer-mode protection design (Apache License 2.0)
- [gboard-material-expressive-black](https://github.com/hxreborn/gboard-material-expressive-black) by rafareborn for the AMOLED Material Expressive color-matching design (MIT License)
- [chenyue404/GboardHook](https://github.com/chenyue404/GboardHook) by chenyue404 for the Gboard clipboard history query and compatibility research (GPLv3)
- [NawafCode/KeyFlux](https://github.com/NawafCode/KeyFlux) contributors for Gboard feature-flag, privacy, clipboard, and input enhancement research (MIT License)
- [AIXINJUELUOAI/NativeComplements](https://github.com/AIXINJUELUOAI/NativeComplements) for the status-bar offset, native rotation presentation, notification freeform admission, stacked Compose signal adaptation, and launcher icon import/cache implementations adapted into this fork (Apache License 2.0)
- [TsinbeiLabs/AOSP-Perfect-Icons](https://github.com/TsinbeiLabs/AOSP-Perfect-Icons) by Hsukqi Lee and [elliana-wt/Pixel-Launcher-Icons](https://github.com/elliana-wt/Pixel-Launcher-Icons) for the separately installed adaptive icon pack and artwork used by the Launcher integration (GPL-3.0)
- [RichardLuo0/global-icon-pack-android](https://github.com/RichardLuo0/global-icon-pack-android) for Launcher IconProvider overload and activity-component handling reference during the AOSP Perfect Icons integration, and for the device-side icon replacement used in compatibility investigation
- [Codecity001/PixelXpert](https://github.com/Codecity001/PixelXpert) for the adaptive-brightness QS shortcut and portrait/landscape status-bar padding ideas adapted into this fork

The in-app updater stages the downloaded module and APK, then starts one detached root transaction. The module installation completes before the APK replacement can terminate the running PixelXpert process.

**UI design:**

- @Mahmud0808

**Graphic design:**

- JstormZx@Telegram (Icon and Banner)
- RKBDI@Telegram (Icon)
