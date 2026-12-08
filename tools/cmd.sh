#!/bin/bash
# 调试用：向运行中的 Charles+ 发一条文件命令并等待结果。
cmd_file=/tmp/charles-plus.cmd
done_file=/tmp/charles-plus.cmd.done
rm -f "$done_file"
printf '%s\n' "$*" > "$cmd_file"
for _ in $(seq 1 25); do
  if [[ -f "$done_file" ]]; then cat "$done_file"; rm -f "$done_file"; exit 0; fi
  sleep 0.2
done
echo "(超时：实例未响应，是否未以 -Dcharlesplus.debug=1 启动？)" >&2
exit 1
