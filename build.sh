#!/bin/sh
set -e
cd "$(dirname "$0")/rust"
cargo ndk -t arm64-v8a -t x86_64 --platform 26 -o ../android/app/build/rustJniLibs build
cargo run --bin uniffi-bindgen -- generate target/aarch64-linux-android/debug/libevomart.so --language kotlin --no-format --out-dir ../android/app/build/generated/uniffi
cd ../android
gradle assembleDebug
