#!/usr/bin/env bash
# Builds the release APK and the Google Play bundle (AAB) inside gradle:8.14.3-jdk17,
# no Android Studio needed.
#
#   docker run --rm \
#     -v "<repo>:/src:ro" -v "<repo>/keystore:/keys" -v "<repo>/dist:/out" \
#     -v foxses-android-sdk:/sdk -v foxses-gradle-cache:/home/gradle/.gradle \
#     gradle:8.14.3-jdk17 bash /src/docker-build.sh
#
# The first run installs the Android SDK from Google into the /sdk volume and
# creates the signing key in keystore/ (kept out of git — back it up). On Google
# Play this key is the *upload key*.
set -euo pipefail
export ANDROID_HOME=/sdk ANDROID_SDK_ROOT=/sdk

if [ ! -x /sdk/cmdline-tools/latest/bin/sdkmanager ]; then
  apt-get -qq update >/dev/null && apt-get -qq install -y unzip >/dev/null
  mkdir -p /sdk/cmdline-tools
  curl -fsSL -o /tmp/tools.zip https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
  unzip -q /tmp/tools.zip -d /tmp/tools
  mv /tmp/tools/cmdline-tools /sdk/cmdline-tools/latest
fi
(yes || true) | /sdk/cmdline-tools/latest/bin/sdkmanager --licenses >/dev/null || true
/sdk/cmdline-tools/latest/bin/sdkmanager "platforms;android-36" "build-tools;36.0.0" >/dev/null

# One signing key for every version, so updates install over the old app.
if [ ! -f /keys/keystore.properties ]; then
  pass=$(head -c 24 /dev/urandom | base64 | tr -dc 'A-Za-z0-9' | head -c 24)
  keytool -genkeypair -keystore /keys/foxses-quran.jks -storepass "$pass" -keypass "$pass" -alias foxses-quran \
    -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Foxses Quran, O=Foxses Studio, C=BD" >/dev/null 2>&1
  printf 'storeFile=foxses-quran.jks\nstorePassword=%s\nkeyAlias=foxses-quran\nkeyPassword=%s\n' "$pass" "$pass" > /keys/keystore.properties
  echo "Created a new signing key in keystore/ — back it up."
fi

# Only what Gradle needs — tools/.cache holds the downloaded source data.
rm -rf /work && mkdir /work
cp -r /src/app /src/build.gradle.kts /src/settings.gradle.kts /src/gradle.properties /work/
rm -rf /work/app/build
cp -r /keys /work/keystore
cd /work
echo "sdk.dir=/sdk" > local.properties
gradle --no-daemon -q assembleRelease bundleRelease
version=$(grep -oP 'versionName = "\K[^"]+' app/build.gradle.kts)
mkdir -p /out
cp app/build/outputs/apk/release/app-release.apk "/out/al-quran-$version.apk"
cp app/build/outputs/bundle/release/app-release.aab "/out/al-quran-$version.aab"  # upload this to Google Play
ls -la /out
