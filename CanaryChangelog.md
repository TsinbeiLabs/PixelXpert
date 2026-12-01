**canary-602**

- Fix duplicate status-bar clocks by resolving Compose LocalView from its retained field and identifying Composer by its runtime type
- Bind Duo to SystemUI's system_icons cluster so it works with Compose battery indicators while preserving relocated clocks
- Remove the custom carrier text translation that clipped its first letter on the lockscreen
- Fix Canary metadata staging when the optional latestCanary.json file is absent

**canary-601**

- Bound community chips to remaining start-side width after native content, and observe native heads-up pin/unpin callbacks with listener cleanup
- Restore the latest system-requested icon visibility when disabling Duo; add short cancellable ring transitions and English/Chinese accessibility state descriptions
- Clean up native tint registration when its initial callback fails, and continue media/subscription cleanup after individual callback failures
- Added an experimental Duo Canvas status ring with battery, Wi-Fi, dual-SIM state and optional separately installed PHDP progress; replaces the supported system icon cluster
- Added opt-in Google DocumentsUI default date sorting; ongoing-notification protection reuses its existing setting
- Added display-only now-playing and notification-progress chips with shared start-side placement, lockscreen/heads-up hiding and callback cleanup
- Unified Scene/view lockscreen gestures with real double-tap detection, live dozing state, main-thread ambient-tap scheduling and torch cleanup on movement/release/cancel/unlock
- Registered native per-view status-bar tint receivers for Duo and the chips, with detach cleanup
- Preserve activated/selected lockscreen shortcut backgrounds; restore native tint/state handling and target the Compose shortcut Painter lambda
- Added opt-in Google Phone transcription-feedback chip and notification hiding, adapted from PixelInjector
- Followed PixelXpert-Next v6.1.6 compatibility fixes for capture models, call vibration registration, Scene pulldown, power gestures, flat standby, AOD icons, Compose clock/chip separation, volume tile long-click and taskbar targets
- Refuse unsafe module hot reload until full listener/thread/view retirement is implemented
- Added community source revisions, modification notices and README credits; Debug and test-signed Release/R8 builds were verified on November 30, with device validation still pending

- Added an optional adaptive-brightness shortcut beside the QS brightness slider and separate portrait/landscape status-bar padding controls

**6.0.0**

- Fixed Gboard clipboard history limits and age filtering on Android 17 Gboard 18.6
- Added installed AOSP Perfect Icons as a Launcher icon source, with exact activity/package mappings, native adaptive color layers, foreground-derived themed masks, per-app exclusions and cache restoration
- Fixed in-app module updates by detaching the complete module and APK installation transaction from the app process before Package Manager replaces it
- Adapted NativeComplements status-bar vertical offset and native rotation suggestion icon styling/scaling
- Added opt-in notification body-click AOSP freeform windows for background apps, with foreground/freeform task filtering and inset-aware window bounds shared with the launcher gesture
- Enable AOSP freeform support for module freeform entry points and restore the native capability when they are disabled
- Applied combined-signal and mobile-icon hiding preferences to Stacked Compose dual-SIM rendering while retaining native signal levels and subscription identities
- Added ZIP/MTZ layered launcher icon imports, theme selection, per-app original-icon exclusions, themed masks, and per-package cache refresh/restoration
- Included NativeComplements Apache-2.0 license, source/change notices and README attribution
- Followed PixelXpert-Next's Compose right-side clock and network traffic container fixes

**canary-544**

- Fixed shuffle PIN on Android 17 canary: shuffled digits now remain unchanged on press and release, and the displayed digit is the one submitted, including the bottom zero-slot button
- Fixed R8 optimizing away Compose parameter detection in release builds by resolving the target-process Composer class at runtime
- Keep the Compose PIN layout stable when unrelated preferences change
- Verified the signed, R8-optimized build on a Pixel 9 Pro running ZP11.261016.008
- Replaces the withdrawn canary-539, canary-540, canary-541, and canary-543 releases (canary-542 was not published)

**canary-543**

_Withdrawn._

- Fixed the shuffle PIN digits (1-9) changing on first tap on Android 17 canary: the bouncer no longer reshuffles after the pad has already been composed, so the shown digit stays the same before and after a tap

**canary-542**

_Not published._

- Fixed the "0" PIN button changing on every press/release on Android 17 canary: removed the stale R8 `$r8$classId` workaround that corrupted the shared click lambda

**canary-541**

_Withdrawn._

- Additional shuffle PIN diagnostic logging for the Android 17 canary Compose bouncer

**canary-540**

_Withdrawn._

- Fixed shuffle PIN display on the latest Android 17 canary: the digit was remapped inconsistently (reverting on release) because the hook gated on the unstable Compose $changed bitmask; it now always remaps, which is idempotent for a fixed shuffle

**canary-539**

_Withdrawn._

- Fixed shuffle PIN on the latest Android 17 canary (Compose DigitButton gained parameters, shifting the $changed bitmask; the hook now locates it by scanning for the Composer parameter)
- Hardened a batch of hook points against the canary's SystemUI/framework/launcher changes (verified against the decompiled builds): status bar header clock/date, status icon container, screen gestures fields, screenshot helper signature, ADB port argument, keyboard quick-switch argument, taskbar recents guards, and more

**canary-538**

- Followed up on more PixelXpert-Next changes: fix profile-switch broadcast targeting, capture the edge gesture handler on newer builds, and never rewrite ACTION_OUTSIDE in the one-finger pull-up gesture
- Shuffle PIN now leaves the device-credential pad untouched (only the keyguard bouncer pad is shuffled)
- Added an option to hide the keyboard space row (back chevron + switcher) under the keyboard in gesture navigation

**canary-537**

- Integrated a large batch of launcher features from Pixel Launcher Enhanced: hide/dark status bar, hide top shadow, dark/hide page indicator, wallpaper-dim restart prevention, opacity controls (search bar, drawer, recents, folder), home/drawer/folder grid rows & columns, icon/text size, free widget resizing, notification dot count & blocking, custom themed icon colors, disable dock, dock spacing, drawer scrollbar hiding, disable app drawer, home double-tap/pinch gestures, recents memory info, recents app lock, and freeform gesture

**canary-536**

- Fixed a preference type mismatch that crashed the taskbar modpack on load, disabling all taskbar customizations (regression since the taskbar integration in canary-534)

**canary-535**

- Added a batch of Pixel tweaks backported from the community (all with their own toggles): skip face-unlock confirmation, unlimited concurrent QS tiles, background clipboard allow-list, screenshot app-name pill (PillShot), hide launcher search bar, custom empty-shade message (Android 17), and three-finger swipe-down screenshot

**canary-534**

- Added taskbar enhancements from Pixel Taskbar Enabler: whole-taskbar scaling, dock icon count, mobile-style recents with bottom-aligned grid rows, and recents header icon scaling (Android 17 supported)
- Added bubble chat options: bottom bubble layout for one-handed use and a configurable dismiss target position

**canary-533**

- Fixed the app-profile switcher failing to initialize on Android 17 (UserManager.getProfiles signature change), which also disabled home/back/sleep broadcast actions in the framework

**canary-532**

- Added Caffeine Quick Settings tile to keep the screen awake for 5/10/30 minutes or indefinitely
- Added High Brightness Flashlight tile and gesture integration using the Pixel experimental torch API
- Added options to move the QS brightness slider below the tiles and to always show it in collapsed QS
- Added option to pin wireless ADB to a static port through an internal TCP forwarder
- Easy Unlock now uses the native auto-confirm PIN mechanism, with a safeguard for the first boot after a reboot
- Fixed shuffle PIN on the Compose-based lock screen bouncer so tapped digits submit what they display
- Added Android 17 Compose status bar clock support: repositioning, custom clock formats and text variables, show seconds, and 24-hour leading zeros
- Added an option to move the clock to the bottom row when multi-row notification icons are enabled
- Fixed duplicated carrier-text hooks and added fallbacks for renamed SystemUI fields
- Fixed Android 17 regressions: torch control from the framework, network traffic freezes and fake spikes, fast-charging detection, one-finger QS pulldown, status bar icon hiding, default notification expansion, and long-press power remapping
- Suppressed call recording and call notes announcements, including TTS, in the dialer
- Hardened module loading against concurrent preference updates and missing SystemUI classes
- The app now installs as a regular user app instead of mounting as a system app, so it survives OTAs and temporary root loss; existing installs migrate automatically on the next boot (preferences are kept, reboot twice once after migrating)

**canary-531**

- Fixed notification expand and collapse buttons crashing SystemUI on Android 17 Canary builds
- Made Canary prerelease notes match the corresponding version section in `CanaryChangelog.md`

**canary-530**

- Reorganized flashlight, notification, work-profile, and physical-button settings into their corresponding sections
- Fixed bottom navigation and navigation rail selection after opening nested settings pages
- Updated Quick Settings row and column overrides to avoid replacing SystemUI resource objects
- Replaced deprecated local broadcasts and Android APIs, and hardened reflected collection handling
- Vendored RangeSliderPreference so Canary builds no longer depend on its Git submodule

**canary-529**

- Fixed Gboard clipboard history hooks on current app versions
- Refreshed conditional preferences immediately after their controlling values change
- Fixed selected app preference icons after changing installer and uninstaller targets
- Fixed Canary workflow artifact uploads to publish a single ZIP file

**canary-528**

- Fixed installer and uninstaller target app icons disappearing after changing a selection

**canary-527**

- Made physical button remapping hooks independent so an Android framework API change cannot disable every key action
- Updated wake-state detection for Android 17 method overloads and added diagnostics for unavailable key hooks

**canary-526**

- Fixed the flashlight Quick Settings tile getting stuck on after the torch was turned off
- Stopped the lock-screen flashlight animation hook from intercepting all SystemUI torch requests

**canary-525**

- Reject downloaded update ZIPs whose module version does not match the advertised update
- Show the download-failed notification instead of offering installation while the new Canary binary is not yet available

**canary-524**

- Fixed in-app module updates to install the bundled APK as well as the Magisk or KernelSU module
- Fixed update status detection by using the TsinbeiPixelXpert module ID and pending-update path
- Aligned debug and release module packaging with the TsinbeiPixelXpert priv-app directory

**canary-523**

- Migrated Xposed hooks to libxposed API 102 while retaining API 101 compatibility
- Added API 102-only module hot reload controls to the hooked packages screen
- Fixed `system_server` static scope and hooked-package heartbeat reporting
- Fixed device-encrypted preference access before first unlock
- Fixed Compose lock-screen PIN scrambling during first-unlock recomposition
- Added static scope support for SukiSU, SukiSU Pro, and ReSukiSU
- Refreshed translations and removed obsolete Crowdin workflows

**canary-522**

- Added launcher enhancements and additional module improvements
- Added package manager controls
- Added support for additional KernelSU manager variants
- Added DocumentsUI sort persistence and Dialer call recording support
- Added Landscape Split Shade and further lock-screen, Gboard, and SystemUI enhancements

**canary-518**

- Established the Tsinbei PixelXpert Canary baseline for Android Canary ZP11.260717.006
- Added package manager, lock-screen security, and Gboard enhancements

**canary-516**

- Canary baseline checkpoint; no functional changes after canary-512

**canary-512**

- Canary baseline checkpoint; no functional changes after canary-510

**canary-510**

- Canary baseline checkpoint; no functional changes after canary-508

**canary-508**

- Canary baseline checkpoint; no functional changes after canary-504

**canary-504**

- Canary baseline checkpoint; no functional changes after canary-502

**canary-502**

- Canary baseline checkpoint; no functional changes after canary-500

**canary-500**

- Rebranded the module as Tsinbei PixelXpert and established the current Canary build and release pipeline
- Added package manager enhancements, lock-screen security controls, Gboard features, DocumentsUI support, and expanded SystemUI customizations
- Added KernelSU manager integration, launcher/taskbar enhancements, and updated module packaging

**canary-499**  
- Reverted some unintentional changes  
  
**canary-498**  
- fixed compatibility with official LSposed. (For reasons unknown to me, they prefer to block remote activation. So, from now on, no automated activation for you: do it yourself. Do let me know if you managed to understand their mindset)  
  
**canary-497**  
- Fixed PX boot-looping in certain conditions  
  
**canary-496**  
- A17qpr1b4: Fixed icon transparency (I couldn't make a fix, but Gemini could!)  
  
**canary-495**  
- A17QPR1b3: Fixed statusbar gestures  
- A17QPR1b3: Fixed Screen gestures and related system UI crash  
- Added option to hide navigation bar insets (Thanks to eXtreames@Github)  
  
**canary-494**  
- A17b4 - Fixed physical button remap when screen is off  
  
**canary-493**  
- Fixing kill forground app (by pushing nexus launcher to work the way it should)  
  
**canary-492**  
- Temporary workaround for hooks page not able to connect to Xposed service (until they fix it)  
  
**canary-491**  
- testing the new canary buildscript - no module changes  
  
**canary-490**  
- A17b3: fixed auto sleep on face-up mode  
  
**canary-489**  
- Fixed muting the screenshot sound  
- Statusbar long press to switch between app profiles no longer triggers QS  
  
**canary-488**  
- IMPORTANT NOTICE: This build will only run on the newest Lsposed API (Api 101). If you are not running the newest Lsposed module, this canary version will NOT work on your device  
- A17b3: Fixed taskbar  
- Migration to the new lsposed service for module activation  
- (initial) migration to the new LSposed api 100  
  
**canary-487**  
- A17b1: (emergency workaround) Fixed soft reboot when making calls  
  
**canary-486**  
- A16qpr3b2 - Fixed volume tile slider  
- A16qpr3b2 - Fixed quick qs pull-up  
- A16qpr3b1 - Fixed a bug in taskbar  
  
**canary-485**  
- A16qpr3b1 - Fixed taskbar in recents mode  
  
**canary-484**  
- Improved notification collapse/expand buttons + fixed colors  
  
**canary-483**  
- A16QPR3b1 - Adopted the new flashlight tile to PX  
  
**canary-482**  
- A16QPR3b1 - fixed volume tile long press  
  
**canary-481**  
- A16QPR3b1 - fixed easyUnlock  
- A16QPR3b1 - fixed module not recognizing qpr3  
  
**canary-480**  
- A16QPR3b1 - fixed network traffic on statusbar  
- A16QPR3b1 - fixed notification expand/collapse buttons  
- A16QPR3b1 - fixed sysui crash on flashlight change  
- A16QPR3b1 - fixed back gesture detection  
  
**canary-479**  
- A16QRP2: Fixed navigation pill mods  
  
**canary-478**  
- A16QPR2b3: Fixed System crash while long-pressing the qs clock  
  
**canary-477**  
- A16QPR2b3: Fixed muting the screenshot sound  
- A16QPR2b3: Fixed depth effect on wallpaper  
  
**canary-476**  
- A16QPR2b3: Fixed hiding the mobile roaming indicator  
- Portable hotspot: added option to bypass limitations in unsupported regions  
  
**canary-475**  
- A16QPR2b3: Fixed taskbar in recent mode  
  
**canary-474**  
- [Phone & Dialer] Added option to force-enable VoLTE/NR in unsupported regions  
  
**canary-473**  
- A16QPR2b3: fixed hiding the privacy chips  
- A16QPR2b3: fixed volume tile  
- A16QPR2b3: fixed leveled FlashlightTile and related system crashes  
  
**canary-472**  
- A16QPR2b3: fixed fingerprint icon colors on lockscreen  
  
**canary-471**  
- A16QPR2b2: fixed navigation gestures  
  
**canary-470**  
- A16qpr2b2: Fixed navigation gestures  
  
**canary-469**  
- FlashlightTile icon now shows the current level  
  
**canary-468**  
- VolumeTile: volume icon now shows the value  
  
**canary-467**  
- Volume tile now supports BT audio  
  
**canary-466**  
- A16QPR2b1: fixed screenshot from secure content  
  
**canary-465**  
- A16QPR2b1: fixed taskbar and removed deprecated features  
- A16QPR2b1: leaving themed icon generation to the built-in mechanism  
- A16QPR2b1: fixed notification icon logcat errors  
- Fixed a boot time error  
  
**canary-464**  
- A16qpr1b3: Fixed taskbar height option  
- A16qpr1b3: Fixed battery data provider  
  
**canary-463**  
- Fixed an internal error  
  
**canary-462**  
- Fixed framework modpacks not loading in 461  
  
**canary-461**  
- Show FAB for pending actions when necessary  
  
**canary-460**  
- Fixed hiding lockscreen customization pill  
  
**canary-459**  
- A16QPR1: fixed the broken custom navigation gestures  
  
**canary-458**  
- slider tiles: bugfix  
  
**canary-457**  
- updated volume/flash tiles to modern tiles  
  
**canary-456**  
- 16qpr1b2: Fixed statusbar notification icons  
- 16qpr1b2: fixed power longpress  
- Fixed ongoing activity chip's location  
  
**canary-455**  
- Themed icon generator is added back (Theming section)  
- Added auto optimization feature after system updates  
  
**canary-454**  
- Fixed flashlight fade effect when level customization is disabled  
  
**canary-453**  
- Fixed double tap to wake  
  
**canary-452**  
- A16QPR1b1: Incompatible options were removed  
- Media volume tile now is adjusted through longpress  
- Added option to adjust flashlight with longpress on the tile  
  
**canary-451**  
- A16qpr1b1: wallpaper depth effect now works with all clock styles  
  
**canary-450**  
- A16qpr1b1: Fixed wallpaper depth effect bugs  
  
**canary-449**  
- A16qpr1b1: Fixed depth effect on lockscreen wallpaper  
  
**canary-448**  
- Fixed Statusbar Mods, excluding battery icon  
- A16qpr1b1: Fixed heads-up notification timer  
- Fixed showing security input on device wake  
- Fixed notification expand/collapse button placement and color  
- Fixed systemui crash on certain preferences  
  
**canary-447**  
- CAUTION: STARING THIS CANARY RELEASE, ANDROID VERSIONS PRIOR TO 16-QPR1 ARE NOT SUPPORTED ANYMORE. IF YOU ARE ON OLDER ANDROID VERSIONS, USE OLDER CANARY VERSIONS OR APPROPRIATE STABLE VERSIONS  
- A16qpr1b1: Fixed keyguard text appearance  
- A16qpr1b1: 1. Fixed quick settings quick pull down/up 2. Fixed statusbar longpress profile switch  
- A16qpr1b1: Fixed double tap to sleep  
- Update minimum SDK to API 36 (Android 16)  
- A16qpr1b1: 1. dropped support for vertical tile layout 2. dropped support for QQS tile count 3. dropped support for QS haptic feedback mod 4. fixed tile column/row/label mods  
- A16qpr1b1: Fixed notification expand buttons  
  
**canary-446**  
- A15+: lockscreen flashlight shortcut now follows the global flashlight brightness value  
- Added option to enable flashlight on/off fade effect  
  
**canary-445**  
- A16b4: Fixed "kill foreground app" feature  
  
**canary-444**  
- A16b4: Fixed lockscreen text  
  
**canary-443**  
- A16b4: fixed taskbar mods  
  
**canary-442**  
- App menu now matches the upcoming Google style  
- A16b4: Fixed forced themed icons  
  
**canary-441**  
- Added option to show "All apps" button on the taskbar, show/hide taskbar on home page, and show recent icons on the default taskbar (Thanks to matejdro@Github)  
- Add support for KernelSU Next  
  
**canary-440**  
- A16b3: Fixed launcher mods  
  
**canary-439**  
- Fixed crash caused by range slider preference  
  
**canary-438**  
- App UI updated to match the upcoming Google style  
- A16b3: QS light theme: fixed footer  
- A16b3: fixed heads-up notifications  
  
**canary-437**  
- A15QPR2 + A16: Fixed re-ordering mod for 3-button navbar  
  
**canary-436**  
- Added option to choose which system icons to show on statusbar / QS / lockscreen  
- A15QPR2 + A16: Fixed swipe up to FC  
  
**canary-435**  
- Fixed app crash in certain situations  
  
**canary-434**  
- A16: Fixed taskbar in recents mode  
  
**canary-433**  
- A16: Fixed launcher themed icons getting re-themed  
  
**canary-432**  
- A16: Fixed auto-generated themed icons  
  
**canary-431**  
- Themed icons toggle doesn't require manual reset anymore (Thanks to DrDisagree)  
- advanced power menu improved  
  
**canary-430**  
- advanced power menu  
  
**canary-429**  
- A16b1: Fixed keyguard mods  
  
**canary-428**  
- A15QPR2 + A16b1: Fixed taskbar in recents mode  
  
**canary-427**  
- A15QPR2b3: compatible  
  
**canary-426**  
- QS sliding tiles internal redesign  
  
**canary-425**  
- Fixed a flashlight tile appearance bug  
  
**canary-424**  
- improved dashed circle battery drawable colors  
- Fixed in-call vibration mods  
  
**canary-423**  
- QS Tile vertical layout: fixed the scroll bug  
  
**canary-422**  
- Fixed systemUI crash with certain battery icon setups  
  
**canary-421**  
- improved hiding the privacy icons  
  
**canary-420**  
- Battery icons: bugfix  
  
**canary-419**  
- Battery Icons now support charging limits of A15 and later  
  
**canary-418**  
- Fixed fingerprint icon transparency, broken since canary 41x  
  
**canary-417**  
- A15QPR1 stable: fixed disabling screenshot sound  
  
**canary-416**  
- Taskbar in normal mode now shows all apps button  
  
**canary-415**  
- QS Light theme: fixed icon colors during/after longpress  
  
**canary-414**  
- A15QPR2 & A16: Fixed hiding privacy indicators  
  
**canary-413**  
- A15QPR2 & A16: Fixed hiding privacy indicators  
- Fixed random preferences shown on the app  
  
**canary-412**  
- A15QPR2B2: Fixed recents taskbar  
- Fixed light theme since canary 411  
  
**canary-411**  
- UI updates  
  
**canary-410**  
- Fixed 'sleep on flat surface' unintentional sleeps  
  
**canary-409**  
- Improved the 'sleep on flat surface' feature  
  
**canary-408**  
- Added option to sleep when put on flat surface (Misc)  
  
**canary-407**  
- Added option to show volume level percentage while adjusting them  
- A15: Fixed taskbar in landscape mode  
  
**canary-406**  
- Added search to icons page  
- Improved the iconpack apply logic  
  
**canary-405**  
- Added option (theming section) to modify system icons via "Icon Pack"s. Most of the credit goes to @DHD2280 and @Mahmud0808.  
  
**canary-404**  
- A15QPR2b1: Fixed navigation bar mods  
  
**canary-403**  
- A15QPR2b1: Fixed screenshot mods  
  
**canary-402**  
- A15QPR2b1: Fixed systemUI crash  
  
**canary-401**  
- Fixed taskbar not getting disabled on tablets  
- Improved installation process on KSU  
  
**canary-400**  
- A15QPR1B3: fixed taskbar  
  
**canary-399**  
- A15QPR1B3: basic compatibility  
  
**canary-398**  
- Pytorch AI model: fixed model not working on canary releases  
  
**canary-397**  
- Pytorch AI model: bugfix  
  
**canary-396**  
- Improved the AI model download process  
  
**canary-395**  
- Added a second AI model to wallpaper depth effect  
  
**canary-394**  
- Battery bar: fixed charging animation opacity  
- A15: Fixed increased brightness slider margins  
  
**canary-393**  
- Added charging animation option to the battery bar (Thanks to: OnePlus Customizer dev: @DHD2280)  
  
**canary-392**  
- PX App UI redesign - bugfix  
  
**canary-391**  
- PX App UI redesign (by DrDisagree)  
  
**canary-390**  
- Wallpaper depth effect: remade (no change in use experience in expected)  
  
**canary-389**  
- Fixed wallpaper depth effect - broken in last canary  
  
**canary-388**  
- Build optimization  
  
**canary-387**  
- Improved app startup duration  
  
**canary-386**  
- A15QPR1B2: Compatibility with new settings app  
  
**canary-385**  
- A15QPR1B2: Wallpaper depth effect bugfix  
  
**canary-384**  
- A15QPR1B2: Fixed wallpaper depth effect  
  
**canary-383**  
- Minor bugfix  
  
**canary-382**  
- A15QPR1B2: Fixed lockscreen shortcuts transparency  
  
**canary-381**  
- A15QPR1B2: Fixed Lockscreen mods - bottom shortcut transparency will probably be a "wont fix"  
- A15QPR1B2: Fixed screenshot mods  
- A15: fixed app profile switch tile  
  
**canary-380**  
- A15QPR1B1: Fixed taskbar in recents mode  
- A15QPR1B1: Fixed navigation bar mods  
  
**canary-379**  
- Added support for Hijri calendar (thanks to @forabi)  
  
**canary-378**  
- VoLTE - VoWifi: Fixed random icon showup when not even enabled  
  
**canary-377**  
- VoLTE - VoWiFi icon update (again)  
  
**canary-376**  
- VoLTE - VoWiFi icon update  
  
**canary-375**  
- A15b4: Fixed QS light theme  
- A15b4: Fixed QS column count not getting applied  
- A15b4: Fixed additional statusbar icons causing system crash  
  
**canary-374**  
- Added option to control torch level via volume keys  
  
**canary-373**  
- monochrome icon generator: bugfix  
- Keygyard wallpaper dim now respects bedtime mode  
  
**canary-372**  
- Wallpaper depth effect: fixed unwanted transparency on main subject  
- Fixed keyguard wallpaper dim  
  
**canary-371**  
- A15beta3: Fixed transparent fingerprint color  
  
**canary-370**  
- A15beta3: screenshot error when sound is disabled  
- A15beta3: fixed forced monochrome icons bug  
  
**canary-369**  
- A15beta3: fixed forced monochrome icons  
  
**canary-368**  
- A15beta3: fixed a bootloop caused by statusbar mods  
- A15beta3: fixed QS light theme  
- A15beta3: fixed multi row statusbar - system icons  
  
**canary-367**  
- physical buttons remap: bugfix  
  
**canary-366**  
- A14QPR2+: Fixed statusbar system icons multi row  
- physical button gestures improved  
- physical button gestures: bug fix  
  
**canary-365**  
- physical button gestures: improvement and bug fix  
  
**canary-364**  
- Fixed notification icon count limit. The setting might (... will) not work on older android versions anymore  
  
**canary-363**  
- Added option to remap physical buttons to custom actions  
  
**canary-362**  
- Adaptive brightness shortcut placement improved  
  
**canary-361**  
- Added option to add adaptive brightness shortcut to QS panel  
- Depth wallpaper effect: compatibility with custom lockscreen dim values  
  
**canary-360**  
- Double tap to sleep: fixed QS getting randomly stuck on the screen  
- Double tap to sleep: fixed QS getting stuck on the screen  
  
**canary-359**  
- A15B2: Fixed transparent fingerprint icon  
- Volume tile: fixed slide resulting in mute  
  
**canary-358**  
- A15B2: Fixed flashlight and volume sliding tiles  
  
**canary-357**  
- A15B2: Fixed various color issues  
- A15B2: Fixed battery icon styles  
- A15B2: Fixed notification icon container  
  
**canary-356**  
- Now supporting for KernelSU  
  
**canary-355**  
- Removed spam from Chinese Traditional translation  
  
**canary-354**  
- Added option to enable wallpaper depth effect on AOD  
  
**canary-353**  
- Depth wallpaper improvements  
- Added option to fix wifi hotspot in certain conditions  
  
**canary-352**  
- Depth wallpaper bug fixes  
  
**canary-351**  
- Added: option to remove PixelXpert shortcut from phone settings  
  
**canary-350**  
- Experimental: unlocked depth wallpaper for Android 13  
  
**canary-349**  
- A15ap31: Fixed forced themed icons on pixel launcher  
  
**canary-348**  
- Depth Wallpaper: bugfixes and performance improvement  
  
**canary-347**  
- Depth wallpaper: fixed screen obstruction during HUN  
  
**canary-346**  
- Depth wallpaper: fixed subject misalignment  
  
**canary-345**  
- Depth wallpaper: bug fixes  
  
**canary-344**  
- Added option to enable depth effect on lockscreen wallpaper  
  
**canary-343**  
- A14ap21: Fixed Easy Unlock  
- A14ap21: Fixed QS panel mods  
  
**canary-342**  
- This release is brought to you by: aaronjamt and DHD2280  
- Added option to indicate power saving on battery bar  
- Added option to completely hide the fingerprint icon from lockscreen  
  
**canary-341**  
- Happy Nowruz!  
- Network monitor: added bit/s to options  
- Refined leveled flashlight tile  
  
**canary-340**  
- A14a21b2 & A15: Fixed system crash when adjusting volume  
  
**canary-339**  
- A14ap21b2: Fixed QS Tile label sizes  
- A14ap21b2: Fixed NotificationExpander  
  
**canary-338**  
- Added March 2024's abnormal build number to support list  
- improved root service operations  
  
**canary-337**  
- Fixed power saving mode not reflecting immediately on battery icon  
  
**canary-336**  
- Fixed app FC when toggling NTP  
  
**canary-335**  
- Added option to enable periodical NTP time sync  
  
**canary-334**  
- Modified Volte/VoWifi icons and fixed padding  
- A14ap21: Improved screenshot sound mute  
  
**canary-333**  
- A14ap21: Fixed hide roaming indicator  
  
**canary-332**  
- Fixed compatibility issues with A14 Feb2024 - hopefully  
- Kill foreground app gesture now goes to home screen  
  
**canary-331**  
- A14ap21: SystemUI crashes  
- A14ap21: Fixed lockscreen mods  
  
**canary-330**  
- Fixed power long press torch not togging flashlight in some situations  
  
**canary-329**  
- Improved colored battery percentage  
  
**canary-328**  
- Added option to show change battery percentage text while charging  
  
**canary-327**  
- Don't scale battery icon if not required / a bit of compatibility with other battery icon mods  
  
**canary-326**  
- Fixed alternative themed icon  
  
**canary-325**  
- [Experiment] Fixed battery icon unwanted resize  
  
**canary-324**  
- Updated all sliders in the app  
  
**canary-323**  
- A14: Fixed lockscreen "toggle" shortcuts not changing colors  
- Behavior change: long-press on power button to toggle torch now turns off the flashlight even if the screen is on  
  
**canary-322**  
- A14 ap11b3: Fixed heads-up notification duration  
  
**canary-321**  
- fixed occasional statusbar layout glitches (agian!)  
  
**canary-320**  
- fixed occasional statusbar layout glitches  
  
**canary-319**  
- battery icon on QS: when charging, click will show charging info dialog  
- Relocated QS charging info to avoid touch conflicts  
  
**canary-318**  
- A14ap11: Fixed heads-up notification duration  
- A14ap11: Fixed keyguard wallpaper dim  
  
**canary-317**  
- Happy 2024 everyone!  
- Fixed heads-up notification icon not shown correctly  
  
**canary-316**  
- Fixed QS footer actions layout margins  
  
**canary-315**  
- A14ap11: Fixed hiding the mobile roaming indicator  
- A14: Improved QS pull up/down  
- Added option to show charging information on QS footer  
- BootLoopProtector: increased bootloop measurement from 40s to 60s  
- A14: Improved QS pull-up/down swipe gesture detection  
  
**canary-314**  
- A14: Added option to close QS with a single swipe  
  
**canary-313**  
- Added option to set notification's default expansion state  
  
**canary-312**  
- A14ap11b2: Fixed lockscreen dts  
  
**canary-311**  
- Added option to force AOD while charging  
- Added option to force AOD while charging  
  
**canary-310**  
- A14ap11b2: Fixed light QS theme  
- Return of Hide Navbar  
- Fixed network monitor opacity not applied correctly  
  
**canary-309**  
- Resolved app startup crashes on certain devices  
- Improved lockscreen carrier text mod  
  
**canary-307**  
- Long-press on settings icon to launch PixelXpert now replaced with an app shortcut in settings page  
- A14: Cloned apps page: added option to remove the clone profile  
- A14: Cloned apps: don't show cloned system apps in the app list  
- Improved transparent fingerprint indicator mod  
- Improved transparent fingerprint indicator mod  
  
**canary-306**  
- Added option to disable the display resolution mod  
- Reduced unnecessary logs  
- A14ap11: QS light theme: fixed white signal icons after airplane mode  
  
**canary-305**  
- A14: Fixed systemUI crash while changing battery styles  
  
**canary-304**  
- A14ap11: Long-press on QS settings icon will not open PX app anymore  
- A14ap11: QS light theme: supporting material3 UI  
- A14: improved transparent fingerprint icon  
  
**canary-303**  
- A14ap11: fixed white signal icons on QS light theme  
  
**canary-302**  
- A14ap11: Fixed statusbar multi-row system icons  
- A14ap11: QS light theme improvement  
  
**canary-301**  
- Fixed pref reset after reboot  
  
**canary-300**  
- A14ap11: Fixed easy unlock  
  
**canary-299**  
- A14ap11: Fixed mute screenshot sound  
- A14ap11: Fixed flashlight tile level indicator  
- A14ap11: Fixed QS settings longpress action  
- A14ap11: Fixed QS light theme  
  
**canary-298**  
- A14ap11: Fixed QS clock/calendar/battery click actions  
- A14ap11: Fixed notification Expand/Collapse buttons  
- A14ap11: Fixed BrightnessSlider causing systemUI crash  
- A14ap11: Fixed volume tile causing systemUI crash  
  
**canary-297**  
- app: fixed unrelated preferences change together
  
**canary-296**  
- fixed canary 295 build fail
  
**canary-295**  
- QS light theme footer shape size correction
  
**canary-294**  
- Recents taskbar now shows suggested apps if there's no recent app to show  
- New language: Arabic (translation contributions are welcome)  
  
**canary-293**  
- A14: Added option to disable lockscreen customization pill  
  
**canary-292**  
- UI Improvement  
- removed the remaining "reduce keyboard space" option from the app  
- A14QPR1: Fixed taskbar (Note: Activating the taskbar with this release will trigger "tablet mode" on pixel launcher)  
- New language: Hungarian! (translation contributions are welcome)  
  
**canary-291**  
- Added option to disable dismissing the ongoing notifications (A14+)  
- A14: Fixed lockscreen customization button showing up during lockscreen double-tap-torch  
- Moved translations to an external translation platform  
  
**canary-290**  
- Introducing Pixel Xpert! From the beginning, AOSPMods was designed using AOSP source code, with Pixel phones in mind. But the name was confusing to many people running AOSP based custom roms. So, in favor of more clarity, we've decided to rename to module to Pixel Xpert Also, since we are not maintaining the fonts and overlays which were part of "Full Package", they are now removed from the module permanently.  
  
**canary-289**  
- Fixed in-call vibration while a bluetooth device is connected  
- A14: Fixed QS flashing when switching dark theme while QS light theme is disabled  
  
**canary-288**  
- A14QPR1: Fixed double system icons  
  
**canary-287**  
- Fixed kill foreground app / recents taskbar  
  
**canary-286**  
- Fixed in-call vibration functions  
- Compatibility with Lsposed 1.9.2  
- A14QPR1: Fixed combined signal icons  
- Fixed update notifications not shown properly  
  
**canary-285**  
- Experimental - A14QPR1 compatibility  
- A14QPR1: Experimental - Fixed QS light theme  
- A14QPR1: fixed QQS BrightnessSlider  
- A14QPR1: Fixed Taskbar in recents mode  
- A14QPR1: Fixed kill foreground app  
  
**canary-284**  
- App: AOSPMods settings redesigned  
- Added option to automatically check for updates  
- Fixed wrong app name shown after update  
- App menu revised  
  
**canary-283**  
- Fixed wifi SSID not updating on wifi change  
- Fixed lockscreen clock area text random disappearance  
  
**canary-282**  
- Fixed app loading issues from canary 281  
  
**canary-281**  
- Connected packages: better diagnosis / added options to help with lsposed activation  
- root-required actions restructured: root requirement for AOSPMods app only - KernelSU support  
  
**canary-280**  
- Added menu item to diagnose correct setup  
- Tap to show ambient display improvement  
  
**canary-278**  
- Added options to show ambient display (on tap / pickup) when the screen is off  
  
**canary-277**  
- (Experimental) Compatibility with latest Lsposed canary versions  
  
**canary-276**  
- Changed power menu light theme method  
- A14 lockscreen clocks: improved custom text padding with clock  
- A14B5: Fixed combined signal icons not working on boot  
  
**canary-275**  
- Added search in the app. (Shout out to DrDisagree@Telegram / Mahmud0808@Github)  
  
**canary-274**  
- Fixed unrestricted screenshot for work profile  
  
**canary-273**  
- Fixed QQS BrightnessSlider not loading on some A13 devices  
  
**canary-272**  
- A14: Fixed kill foreground app function - Compatibility with A13 not tested yet  
  
**canary-271**  
- Fixed navigation gestures not working in recent canaries  
- Work/Clone apps: added options to quickly switch between the profiles  
- Performance improvement  
  
**canary-270**  
- Added option to screen-record from restricted content  
- performance improvement  
- now canary versions can also get updated through Magisk built-in updater  
  
**canary-269**  
- Fixed full version canary failing to install  
  
**canary-268**  
- Updated canary upload location to improve the download experience  
- improved module update script  
  
**canary-267**  
- edited string formatter instructions  
- Fixed lockscreen TV remote shortcut for the Google TV app 4.39  
- Fixed update fail notification not shown  
  
**canary-266**  
- Fixed Network statistics output error and code improvement  
  
**canary-265**  
- Network statistics refreshed (Misc->Network statistics options)  
- A14: Fixed app crash when update starts  
  
**canary-264**  
- Fixed taskbar in recents mode not launching certain icons  
- Performance improvement  
- fixed statusbar icons disappear randomly if temperature is shown on statusbar  
  
**canary-263**  
- Added option to auto-hide the taskbar (may not work on your device)  
- No taskbar mods if it's not turned on  
- Added option to separate Ringer/Notification volumes - Will not work on 13QPR2 and earlier  
- Combined unrestricted screenshot settings  
- A14: fixed battery bar / network monitor not hiding from lockscreen  
  
**canary-262**  
- Added temperature to customizable texts  
- Fixed combined signal icons causing system crash on some devices  
  
**canary-261**  
- A14: fixed charging chip background color when Light QS enabled  
- A14: fixed combined signal icons  
  
**canary-260**  
- Battery icons: added optional charging animation  
  
**canary-259**  
- Added option to mute the call recording announcement from Google phone  
- removed separate wifi/cell tile switch if device doesn't support it  
  
**canary-258**  
- Fixed call chip placement if multi-row statusbar enabled  
  
**canary-257**  
- [app] Removed incompatibility warning for A14  
- A14: Fixed show security input on device wake  
- [app] fixed QS section  
- A14 Beta 3+: removed lockscreen shortcuts - probably permanently  
  
**canary-256**  
- A14B3: Fixed forced themed icons behavior  
  
**canary-255**  
- A14B3: Fixed forced themed icons  
  
**canary-254**  
- A14B3: Fixed lockscreen mods - Part 1  
- A14B3: Fixed Statusbar mods  
- A14: Fixed screen-off button mods  
  
**canary-253**  
- lockscreen shortcuts: Added QR code scanner  
- fixed custom lockscreen shortcuts not hiding on AOD  
  
**canary-252**  
- A14 only: App cloning enabled (available under settings/apps/cloned apps) (shout out to Mishaal Rahman for sharing the details)  
  
**canary-251**  
- A14 only: Added option to auto-generate themed icons (shout out to Mishaal Rahman for sharing the details)  
  
**canary-250**  
- Fixed updater, broken since canary-248 (If you are on canary 248 or 249, you will have to update to canary-250+ manually)  
  
**canary-249**  
- Added option to disable the unlock hint animation (Lockscreen)  
- QS light theme optimizations  
  
**canary-248**  
- A14: Fixed QQS BrightnessSlider  
  
**canary-247**  
- A14: Fixed unrestricted screenshot  
- A14: fixed back gesture mods  
  
**canary-246**  
- Added VoWiFi icon to StatusbarMods. Thanks to @huajijam for code contribution  
  
**canary-245**  
- A14: Fixed camera lockscreen shortcut  
- A14: fixed hiding roaming indicators  
- A14: Fixed hiding the privacy indicators  
- A14: Fixed quick QS pulldown  
  
**canary-244**  
- Added portable hotspot mods  
- A14 beta 2: fixed battery icons  
  
**canary-243**  
- A14: Fixed battery icons  
- Added Hindi translation  
  
**canary-242**  
- 13QPR3: QS quick pulldown now responds to swipe down only  
- 13QPR3: Fixed showing security input on device wake  
  
**canary-241**  
- 13QPR3Beta3: Fixed hiding privacy chips  
- 13QPR3: Fixed taskbar size  
- Fixed VoLTE icon appearance glitches  
- Fixed VoLTE icon appearance glitches  
  
**canary-240**  
- 13QPR3: Fixed VoLTE icon appearance  
- Changed keyguard pin shuffle behavior  
- Fixed QS pulldown bug appeared a few canaries ago  
  
**canary-239**  
- Fixed lockscreen carrier text hiding when not supposed to  
- 13QPR3: Fixed hiding ongoing privacy chips  
  
**canary-238**  
- Refreshed UI based on material 3! Shout out to Iconify dev Mahmud0808@Github for "personally" applying iconify UI to AOSPMods  
  
**canary-237**  
- Added option to change app icon to "always themed"  
- 13QPR3: Fixed screenshot mods  
  
**canary-236**  
- 13QPR3: Fixed easy-unlock  
- Fixed QQS brightness slider, broken in canary 235  
- 13QPR1, 13QPR2: Fixed QS Quick pulldown, broken in canary 235  
  
**canary-235**  
- 13QPR3: Fixed QQS brightness slider  
  
**canary-234**  
- 13QPR3: Fixed taskbar  
- 13QPR3: Fixed QS quick pulldown  
- 13QPR3: Fixed statusbar double tap sleep  
- 13QPR3: Fixed double tap actions on lockscreen  
  
**canary-233**  
- 13QPR3: Fixed QS header shortcuts  
- 13QPR3: Fixed light QS theme  
  
**canary-232**  
- Fixed brightness slider's animation  
- Fixed custom battery icon randomly not appearing immediately after restart  
  
**canary-231**  
- Added QQS BrightnessSlider for A13-QPR2  
- Fixed wifi & mobile data tiles not appearing on QS  
  
**canary-230**  
- Vibrations don't rely on "media" vibration settings anymore: Shifted to notification, touch and accessibility vibration settings  
  
**canary-229**  
- gestural navigation: improved back gesture  
- Improved QS light theme tile color application  
  
**canary-228**  
- Screenshot delay reduced substantially  
- Fixed screenshot crash in canary 227  
  
**canary-227**  
- Taskbar no longer triggers tablet UI on pixel launcher (Idea from AndrewCPU@github)  
  
**canary-226**  
- Missing the old "combined signal icons"? don't!  
  
**canary-225**  
- Removed QQS Brightness option on QPR2 roms  
  
**canary-224**  
- Package Manager mods auto-disable after 5 minutes (and upon restart)  
  
**canary-223**  
- Fixed QS panel text color issues when switching dark theme  
  
**canary-222**  
- Fixed hold power flashlight  
  
**canary-221**  
- Fixed long press for torch  
  
**canary-220**  
- (Experimental) Fixed flashlight mods causing crash on some roms.  
  
**canary-219**  
- Added media volume QS tile  
  
**canary-218**  
- fixed possible app crash in certain conditions  
- PackageManager signature check: only for user apps  
  
**canary-217**  
- pixel launcher: dynamically themed AOSPMods icon  
  
**canary-216**  
- Fixed PackageManager mod soft-reboot for new app installs  
  
**canary-215**  
- Added PackageManager mods - options to allow package downgrade/signature bypass  
  
**canary-214**  
- Added Japanese translation  
- QPR2: Fixed click/longclick actions on QS clock/date/battery  
  
**canary-213**  
- Fixed double tap detection for 13 QPR1 that was broken since 212  
  
**canary-212**  
- Fixed fast 2-tap on quick settings while in lockscreen sending device to sleep  
- Fixed batterybar and network monitor still showing on lockscreen  
- QPR2 - Fixed lockscreen camera shortcut  
- QPR2 - Fixed QS light theme  
- QPR2 - Fixed QS settings longpress AOSPMods launcher  
  
**canary-211**  
- QPR2: fixed double statusbar (right side)  
- QPR2: QS quick pulldown  
- QPR2: fixed double tap to sleep  
- QPR2: Fixed double-tap torch compatibility  
  
**canary-210**  
- lockscreen shortcuts: Added Do not disturb  
  
**canary-209**  
- added incompatibility message  
  
**canary-208**  
- Double-tap torch: fixed flash not turning off in some situations  
  
**canary-207**  
- Added option to set longpress actions for lockscreen shortcuts  
  
**canary-206**  
- Added option to set different QS Tile numbers in portrait/landscape  
- Fixed statusbar size reverting to default in rare cases  
  
**canary-205**  
- Added TV remote to lockscreen shortcuts  
  
**canary-204**  
- Fixed(?) statusbar clock position after screen rotate  
  
**canary-203**  
- Add Hebrew translations by zz842  
- Fixed notification icons alignment on some devices  
  
**canary-202**  
- Preferences: migrated clock and network monitor DSB location to notification area multi row option  
  
**canary-201**  
- fixed brightness slider margins when located at bottom  
  
**canary-200**  
- Misc Fixes  
