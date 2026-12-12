#!/bin/bash
# Disposable GitHub-hosted Android 15 emulator. Never target an attached phone.
set -euo pipefail
test "$GITHUB_ACTIONS" = true
test "$RUNNER_ENVIRONMENT" = github-hosted
sudo chgrp "$(id -gn)" /dev/kvm
sudo chmod g+rw /dev/kvm
export ANDROID_HOME="$HOST_ANDROID_SDK" ANDROID_SDK_ROOT="$HOST_ANDROID_SDK"
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"
image='system-images;android-35;google_apis;x86_64'
sdkmanager --sdk_root="$ANDROID_HOME" --install platform-tools emulator "$image" > "$RUNNER_TEMP/emulator-sdk.log"
export ANDROID_AVD_HOME="$RUNNER_TEMP/avd"
mkdir -p "$ANDROID_AVD_HOME"
avd="$ANDROID_AVD_HOME/BananaTest.avd"
echo no | avdmanager create avd --force -n BananaTest -k "$image" --device pixel_6 --path "$avd"
sed -i '/^disk.dataPartition.size[ ]*=/d' "$avd/config.ini"
echo 'disk.dataPartition.size=24G' >> "$avd/config.ini"
emulator -avd BananaTest -no-window -no-boot-anim -noaudio -no-snapshot -gpu swiftshader_indirect \
  -memory 4096 -cores 2 > "$RUNNER_TEMP/emulator.log" 2>&1 &
pid=$!
trap 'adb emu kill || true' EXIT
sleep 6
kill -0 "$pid" || { tail -45 "$RUNNER_TEMP/emulator.log"; exit 1; }
timeout 240 adb wait-for-device || { tail -45 "$RUNNER_TEMP/emulator.log"; exit 1; }
timeout 240 bash -c 'until [ "$(adb shell getprop sys.boot_completed | tr -d "\r")" = 1 ]; do sleep 3; done'
python3 -u tests/DirectInstallCheck.py "$1" || {
  adb logcat -d -b crash | tail -50
  adb logcat -d -s PackageInstaller PackageInstallerSession PackageManager ActivityTaskManager AndroidRuntime | tail -50
  exit 1
}
