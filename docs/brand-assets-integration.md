# 7xTune brand asset integration

Source of truth: [7x Brand Studio](https://github.com/RahulExe69/7x), product pack `products/7xtune/assets/`.

## Approved asset placement
- `assets/brand/7xtune-app-icon.png` is the source of truth for the Android launcher/install icon.
- Every release and debug adaptive launcher variant references `drawable-nodpi/ic_launcher_brand.png`, whose Git blob is identical to `assets/brand/7xtune-app-icon.png`.
- `assets/brand/7xtune-wordmark.png` is the complete transparent horizontal logo, including “Feel More Music”. The Home header displays this wordmark alone; it does not display a second square icon beside it or add a duplicate tagline.
- The debug variant uses the same icon artwork without a red “D” overlay.
- The Android 13+ monochrome resource is separate and is used only for themed monochrome icons.

## Cleanup decisions
- The obsolete `assets/7xtune-logo.svg` and unreferenced old density-specific launcher images were removed.
- `ic_launcher_foreground.xml` remains because shared UI/widget artwork still references it.
- Store metadata icons remain unchanged until a correctly sized 512×512 export is available.
- Splash screen remains on hold.

## Validation
- GMS and FOSS debug builds run in CI.
- Source references are audited to confirm app icon/wordmark placement and no duplicated Home-header branding.
- Visual verification still requires installing the resulting APK on a device.
