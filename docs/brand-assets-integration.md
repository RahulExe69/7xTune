# 7xTune brand asset integration

Source of truth: [7x Brand Studio](https://github.com/RahulExe69/7x), product pack `products/7xtune/assets/`.

## Integrated
- `assets/brand/7xtune-app-icon.png` and `assets/brand/7xtune-wordmark.png` preserve the approved source artwork in the repository.
- The Home header uses `drawable-nodpi/ic_launcher_brand.png` beside the complete transparent wordmark. The wordmark itself includes “Feel More Music,” so there is no extra “Music, your way” subtitle.
- Release launcher aliases for API 26–30 and API 31+ use the original product icon from one Android drawable resource. Android 13+ still has a monochrome themed-icon layer.
- The debug variant intentionally keeps its red “D” badge, so debug builds remain distinguishable from release builds.

## Cleanup decisions
- Removed the obsolete `assets/7xtune-logo.svg` branding, which is no longer referenced.
- Removed the old density-specific launcher bitmaps and pre-API-26 launcher aliases. The app's `minSdk` is 26, so the adaptive aliases cover all supported Android versions.
- Removed launcher-only vector/bitmap resources that became unreferenced when release launchers switched to the approved product icon.
- Kept `ic_launcher_foreground.xml`: it is still used by the wrapped-results UI, turntable widget artwork, and debug icon overlay. It is not a dead asset.
- Kept store metadata icons unchanged until a correctly sized export is available. The Brand Studio product image is 1254×1254, while the existing store metadata icons are 512×512 targets.

## Deliberately not changed
- Splash screen: remains on hold.
- Package IDs, app features, navigation, signing, and release configuration.

## Validation checklist
- Build GMS and FOSS debug variants in CI.
- Verify launcher masks and the themed monochrome icon on Android 13+.
- Verify the debug “D” badge remains visible on debug builds.
- Review the Home header on a device to confirm that “Feel More Music” comes from the wordmark and no duplicate tagline appears.
- Check references before any future deletion of shared UI artwork.
