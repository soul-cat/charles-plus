#!/bin/bash
# 调试用：构建成功后重启唯一的 Charles+ 实例（带调试通道）。任何一步失败都不启动。
set -euo pipefail
root=$(cd -- "$(dirname -- "$0")/.." && pwd -P)
app="$root/dist/Charles+.app"
pattern='Charles\+\.app/Contents/MacOS/Charles'

"$root/build.sh" >/tmp/charles-plus-build.log 2>&1 || { tail -20 /tmp/charles-plus-build.log; exit 1; }
grep -E "词典|构建完成" /tmp/charles-plus-build.log
pkill -f "$pattern" 2>/dev/null || true
for _ in $(seq 1 20); do pgrep -f "$pattern" >/dev/null || break; sleep 0.5; done
pgrep -f "$pattern" >/dev/null && { echo "旧实例未退出，放弃启动" >&2; exit 1; }
codesign --force -s - "$app" >/dev/null 2>&1
rm -f /tmp/charles-plus.log /tmp/charles-plus.cmd /tmp/charles-plus.cmd.done /tmp/charles-plus-shot.png
JAVA_TOOL_OPTIONS=-Dcharlesplus.debug=1 nohup "$app/Contents/MacOS/Charles" > /tmp/charles-plus-run.log 2>&1 &
sleep 14
echo "实例数=$(pgrep -f "$pattern" | wc -l | tr -d ' ')"
cut -c1-600 /tmp/charles-plus.log
