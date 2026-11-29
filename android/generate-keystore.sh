#!/bin/bash
echo "Generating debug keystore..."
keytool -genkey -v \
    -keystore debug.keystore \
    -alias androiddebugkey \
    -keyalg RSA \
    -keysize 2048 \
    -validity 10000 \
    -storepass android \
    -keypass android \
    -dname "CN=Android Debug,O=Android,C=US" 2>/dev/null || echo "Keystore already exists or generation skipped"
ls -lh debug.keystore
