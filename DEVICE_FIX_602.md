# Canary 602 device fixes

Device: BP4A.251205.006.E1; installed module canary-601. ADB root provided read access. No private preferences were changed during diagnosis.

The defect class is identifying owned UI by incidental implementation details, followed by laying it out outside its real bounds. The rule is to identify a host through its retained runtime contract and keep text within the host's layout bounds.

## Evidence

- Screenshot confirmed two clocks. The cloned Compose content renders both time and ongoing activity when host lookup fails.
- Shipped SystemUI SHA-256: `7be14f69507d856b8b1d12c4c1c7a27443e81da8e88da97c898861092e979244`.
- REA `ev_fa3f9963083f873ad5b05c3161a80847e846ab88a3a84b401314b3eef42cac2a`: AndroidCompositionLocals_androidKt has the LocalView field and no getLocalView method.
- REA `ev_1aee8c369204a593f16656c06dd4a863f03393668d915c44120042806beaefba`: Composer retains consume(CompositionLocal).
- LSPosed logs at 03:19:27 and 03:19:50 report Duo's unsupported host. The saved preference was subsequently off.
- REA `ev_a352964d5de4bf66ec02fda4de0d78381de3a0b631a527f6ff288ed0f3e8895d`: PhoneStatusBarViewController.onViewAttached identifies the end icon container by R.id.system_icons. aapt2 confirms this container in status_bar.xml/system_icons.xml; the latter has statusIcons but no legacy battery view.
- KeyguardMods translated custom carrier text 8dp toward the clipping edge on every update/attach. Removing that translation preserves the complete text at its native position.

## Scope review

Searches: `rg -n 'applyCarrierTextOffset|trimInvisibleEdges|getName\(\).contains\("Composer"\)' app/src/main/java` and `rg -n 'Compose|Clock|SingleBindable' app/src/main/java/com/tsinbei/pixelxpert/xposed/modpacks/systemui/StatusbarMods.java`.

Both offset call sites and their helper were removed. The one Composer name match now checks the target runtime type. trimInvisibleEdges only removes whitespace/format code points and remains unchanged. Duo resolves system_icons before its existing typed/legacy host paths. No new configuration, dependency or retry mechanism was added.

Review covered the changed hunks and surrounding host lookup, attachment, visibility restore, and carrier callbacks. Runtime acceptance still requires the workflow-signed build: one clock at left/center/right, ongoing chip preserved, Duo enable/disable and stock visibility restoration, and complete custom carrier text after locking and unlocking.

Minimal design review: host ownership is derived from existing runtime types/resource IDs; there are no new caller choices or derived state fields. The fixes apply to the full icon cluster, both Compose hosts, and every carrier offset call site. Production Java changes total -7 lines (Duo +2, clock +3, carrier -12); workflow changes are line-neutral. Release notes and this evidence record account for documentation growth. The retained typed/legacy icon paths cover the previously supported layouts.
