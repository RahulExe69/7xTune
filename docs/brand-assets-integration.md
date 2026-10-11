# 7xTune brand asset integration

Source of truth: [7x Brand Studio](https://github.com/RahulExe69/7x), product pack `products/7xtune/assets/`.

## Integrated in this change
- `assets/brand/7xtune-app-icon.png`: original square product icon source.
- `assets/brand/7xtune-wordmark.png`: transparent wordmark source; used in the README.
- `app/src/main/res/drawable-nodpi/ic_launcher_brand.png`: same product icon for legacy launcher resource aliasing.
- Adaptive launcher foreground and Android 13+ monochrome silhouette use the 7x mark, music-note accent, and dark 7xTune palette.
- API 25 and below use an any-density bitmap alias to the single source icon rather than shipping resized duplicate launcher bitmaps.

## Deliberately not changed
- Splash screen: still on hold; no splash asset was selected for production use.
- Store metadata icon files: left unchanged because the source Brand Studio icon is 1254×1254 and those metadata assets require a separately sized export. Do not copy it over the existing 512×512 store icon without resizing and validating it.
- Package IDs, app features, navigation, signing, and release configuration.

## Validation still required
- Build the GMS and FOSS debug variants.
- Verify adaptive-icon mask previews (circle, squircle, rounded square) and themed monochrome icon on Android 13+.
- Confirm the legacy any-density bitmap alias on an API 25 or lower emulator if such devices remain in the supported test matrix.
- Review at launcher size. The adaptive foreground is a simplified vector interpretation of the detailed raster artwork, not a pixel-identical crop.
