#!/bin/bash
# Charles+ 单文件安装器 —— 由 tools/make_installer.sh 生成，请勿手改。
# 项目主页：__URL__
#
# 用法：bash install.sh [--keep-original|--uninstall|--check|--force-features|--no-launch]
# 详看：bash install.sh --help
set -euo pipefail

# 用 "curl … | bash" 执行时，退出前把管道里剩下的脚本内容读掉，避免 curl 报写入失败
drain_stdin() {
    if [[ "$0" == bash && ! -t 0 ]]; then
        cat > /dev/null
    fi
}

# 从本脚本末尾取出内嵌的增强包（jar）。
# 脚本必须是磁盘上的普通文件：用 "curl … | bash" 或进程替换执行时无法再次读取自身内容。
cp_embedded_jar() {
    if [[ ! -f "$0" ]]; then
        printf '%s\n' '请先把安装脚本下载到本地再运行，例如：' >&2
        printf '%s\n' '  curl -fsSLO https://raw.githubusercontent.com/soul-cat/charles-plus/main/install.sh && bash install.sh' >&2
        drain_stdin
        return 1
    fi
    sed -n '/^__CHARLES_PLUS_PAYLOAD__$/,/^__CHARLES_PLUS_END__$/p' "$0" | sed '1d;$d' | base64 --decode > "$1" 2>/dev/null
    [[ -s "$1" ]]
}

