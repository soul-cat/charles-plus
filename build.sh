#!/bin/bash
# 开发用：编译增强代码并打包为 build/CharlesPlus.jar（需要 JDK 17 及以上）。
# 产物只包含本项目自己的类和翻译资源，不包含 Charles 的任何类。
set -euo pipefail

root=$(cd -- "$(dirname -- "$0")" && pwd -P)
work="$root/build/work"
output="$root/build/CharlesPlus.jar"

jdk=${JAVA_HOME:-}
if [[ -z "$jdk" ]]; then
    while IFS= read -r home; do
        if "$home/bin/javac" -version 2>/dev/null | awk '{split($2,v,"."); exit !(v[1]+0 >= 17)}'; then
            jdk="$home"
            break
        fi
    done < <(/usr/libexec/java_home -V 2>&1 | grep -oE '/.*(/Contents/Home)$' | sort -u)
fi
[[ -n "$jdk" ]] || { echo "未找到 17 及以上的 JDK，可用 JAVA_HOME 指定" >&2; exit 1; }

rm -rf "$work"
mkdir -p "$work/classes/com/charlesproxy"
"$jdk/bin/javac" --release 17 -encoding UTF-8 -Xlint:-options -d "$work/classes" $(find "$root/src" -name '*.java')
cp "$root/res/strings_zh_CN.properties" "$work/classes/com/charlesproxy/"
python3 "$root/tools/merge_dictionary.py" "$root/res" "$work/classes/cplus/ui_zh_CN.properties"
"$jdk/bin/jar" --create --file "$output" -C "$work/classes" .
rm -rf "$work"

echo "已生成 ${output}（$(unzip -l "$output" | tail -1 | awk '{print $2}') 个文件）"
if [[ "${1:-}" == "--install" ]]; then
    CP_PLUS_JAR="$output" bash "$root/tools/install_core.sh" --bundle "${2:?用法: build.sh --install <app 路径>}"
fi
