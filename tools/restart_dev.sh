#!/bin/bash
# 开发用：构建成功后重建开发副本并重启（全机同一时间只会有一个 Charles）
set -euo pipefail
root=$(cd -- "$(dirname -- "$0")/.." && pwd -P)
app="$root/dist/Charles+.app"
pattern='Charles[^/]*/Contents/MacOS/Charles$'

"$root/build.sh" >/tmp/charles-plus-build.log 2>&1 || { tail -20 /tmp/charles-plus-build.log; exit 1; }
"$root/tools/make_installer.sh" >/dev/null
bash "$root/tools/dev_clone.sh"
pkill -f "$pattern" 2>/dev/null || true
for _ in $(seq 1 20); do pgrep -f "$pattern" >/dev/null || break; sleep 0.5; done
rm -f /tmp/charles-plus.log /tmp/charles-plus.cmd /tmp/charles-plus.cmd.done
nohup "$app/Contents/MacOS/Charles" > /tmp/charles-plus-run.log 2>&1 &
sleep 14
echo "实例数=$(pgrep -f "$pattern" | wc -l | tr -d ' ')；错误 $(grep -c ERROR /tmp/charles-plus.log || true) 条"
