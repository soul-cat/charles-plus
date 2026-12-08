#!/bin/bash
# 生成单文件安装器 install.sh：安装脚本 + 内嵌 build/CharlesPlus.jar
set -euo pipefail

root=$(cd -- "$(dirname -- "$0")/.." && pwd -P)
jar="$root/build/CharlesPlus.jar"
out="$root/install.sh"
url=${1:-https://github.com/REPLACE/ME}

[[ -s "$jar" ]] || { echo "缺少 $jar，先运行 ./build.sh" >&2; exit 1; }

{
    sed "s|__URL__|$url|" "$root/tools/install_header.sh"
    tail -n +2 "$root/tools/install_core.sh"
    tail -n +2 "$root/tools/install_main.sh"
    echo '__CHARLES_PLUS_PAYLOAD__'
    base64 -i "$jar"
    echo '__CHARLES_PLUS_END__'
} > "$out"
chmod +x "$out"
bash -n "$out"
echo "已生成 ${out}（$(du -h "$out" | cut -f1)）"
