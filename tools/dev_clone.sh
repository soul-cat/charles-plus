#!/bin/bash
# 开发用：在 dist/ 下生成一份带调试通道的增强版副本（不动 /Applications）
set -euo pipefail
root=$(cd -- "$(dirname -- "$0")/.." && pwd -P)
mkdir -p "$root/dist"
CHARLES_PLUS_PLUS_JAR=1 bash "$root/install.sh" --keep-original --no-launch --apps-dir "$root/dist" >/dev/null
app="$root/dist/Charles+.app"
plist="$app/Contents/Info.plist"
/usr/libexec/PlistBuddy -c "Print :JVMOptions" "$plist" | grep -q "charlesplus.debug" || /usr/libexec/PlistBuddy -c "Add :JVMOptions:0 string -Dcharlesplus.debug=1" "$plist"
codesign --force -s - "$app" >/dev/null 2>&1
echo "开发副本：$app"
