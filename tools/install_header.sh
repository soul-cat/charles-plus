#!/bin/bash
# Charles+ 单文件安装器 —— 由 tools/make_installer.sh 生成，请勿手改。
# 项目主页：__URL__
#
# 用法：bash install.sh [--keep-original|--uninstall|--check|--force-features|--no-launch]
# 详看：bash install.sh --help
set -euo pipefail

# 从本脚本末尾取出内嵌的增强包（jar）
cp_embedded_jar() {
    sed -n '/^__CHARLES_PLUS_PAYLOAD__$/,/^__CHARLES_PLUS_END__$/p' "$0" | sed '1d;$d' | base64 --decode > "$1" 2>/dev/null
    [[ -s "$1" ]]
}

