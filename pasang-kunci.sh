#!/bin/sh
# Mengirim kunci tanda tangan ke GitHub Secrets. Jalankan dari dalam repo.
set -e
cd "$(dirname "$0")"
git check-ignore -q signing/evomart.p12 || { echo "Berhenti: signing/ belum diabaikan Git"; exit 1; }
base64 < signing/evomart.p12 | tr -d '\n' | gh secret set KEYSTORE_BASE64
tr -d '\n' < signing/evomart-password.txt | gh secret set KEYSTORE_PASSWORD
gh secret list
