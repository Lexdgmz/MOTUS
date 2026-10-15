# MOTUS 6.0.0 Alpha 6.8.3 · Classic UI + SmartGlass

## Scope: 6.8.1 fully rejected
This revision intentionally restores the **entire tracked source tree** from 6.8.0 (commit `9e601a7c2fa971dd2111a79e0e2793a403981de9`) before adding a single palette and a one-time default selection. The rejected 6.8.1 tinted glass controls, selectors, home cards, performance overlay modifications and helper files are **not** part of the new tree. No music, active sessions, rest alerts, gallery, routine logic, weather integration, photo store, or Health Connect changes.

## New default palette
User image `3552.jpg` contains deep nighttime navy, steely blue fields, pale porcelain, and a warm amber/orange highlight. New theme `smartglass` is accessible in Settings > Appearance with the label "MOTUS SmartGlass". Key ARGB: #1D2D4E navy, #3D6094 steel blue, #1B3356 lower navy, #D1D2CD porcelain, #FDA311 amber, #F4F5F4 light text. Theme is the default for clean installs, and selected once for existing users upgrading via `motus_smartglass_classic_v683_default`. All other themes remain available and unchanged, including Viola.

## Verification
1. Validate `app/src/main/java` source paths against 6.8.0 tree. Beyond Theme and MainActivity migration, all files must match 6.8.0.
2. Confirm no 6.8.1-only `MotusTintedGlassControls.kt` file or calls remain.
3. Launch upgraded installed debug app; verify dark navy + amber SmartGlass. Switch to Viola, then OLED and back, and confirm theme selection persists.
4. Check Home cards, sport wheel, duration wheel, active workout and bottom navigation retain pre-6.8.1 appearance.
5. Verify ClimaHoy and existing data persist; APK install should upgrade without clearing app data.
6. Confirm GitHub Actions Android/Wear success and artifact creation.

The photo reference defines colors only and is not bundled as a literal background.
