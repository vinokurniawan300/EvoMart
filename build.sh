#!/bin/sh
set -e
cd "$(dirname "$0")/rust"
cargo test
cargo clippy --all-targets -- -D warnings
cargo ndk -t arm64-v8a -t x86_64 --platform 26 -o ../android/app/build/rustJniLibs build
cargo run --bin uniffi-bindgen -- generate target/aarch64-linux-android/debug/libevomart.so --language kotlin --no-format --out-dir ../android/app/src/main/java
grep -q "^package com.evo.mart.core" ../android/app/src/main/java/com/evo/mart/core/*.kt || { echo "Binding Kotlin tidak ditemukan"; exit 1; }
cd ../android
gradle assembleDebug lintDebug
