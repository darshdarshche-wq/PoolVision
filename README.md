# PoolVision — Android training project
A fresh, original Android application, not a modification of any third-party pool game.
It provides an interactive training table, live geometric aim, up to three rail reflections,
first-ball collision and outgoing lines, an automatic direct/bank shot suggestion list,
movable practice balls, and approximate equal-mass physics for testing shots.
No Internet, screen-capture, Accessibility or overlay permissions are requested.

## Build
Use Android Studio with Android SDK 35 and JDK 17, open this folder and choose Build > Build APK(s).
Alternatively install Gradle 8.9 and run `gradle :app:assembleDebug`.
The output is app/build/outputs/apk/debug/app-debug.apk.
A GitHub Actions workflow is included; upload the project (including .github) to a NEW repository
you control to generate the debug APK without a local Android SDK. Run the Build Android APK workflow,
then download PoolVision-APK from the completed run's artifacts.

## Tested
The independent Java engine was compiled and tested: ball intersection, reflection, pocket ray,
moving-ball collision and shot selection. The Android activity has not been compiled or run
because Android SDK is absent in the creation environment. No compiled APK is included.
The trajectory model is approximate and does not predict spin, cloth friction, throw, or online game physics.

## Version 2: visible manual overlay
The LIVE button opens a user-authorized system overlay with two-corner calibration, manual ball placement, aim, suggested direct or bank shot, lock/unlock, and close controls. It does not read or automatically recognize another app, inject inputs, conceal itself, or circumvent restrictions. Use only where external aids are permitted. This version uses a distinct package id so it installs alongside version 1.
