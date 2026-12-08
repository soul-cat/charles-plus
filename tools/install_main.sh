# ===== 命令行入口 =====
CP_APPS_DIR=${CHARLES_PLUS_APPS_DIR:-/Applications}
CP_SOURCE_APP=${CHARLES_PLUS_SOURCE_APP:-}
CP_FORCE_FEATURES=no
CP_MODE=replace
CP_ACTION=install
CP_LAUNCH=yes

cp_usage() {
    cat <<'USAGE'
Charles+ 安装器（Charles 5.x 汉化 + 右键菜单 + 请求标记色）

用法：bash install.sh [选项]

  （无参数）           把 /Applications/Charles.app 替换为增强版，原版备份为“Charles 原版 x.y.z.app”
  --keep-original      不替换原版，另装为 /Applications/Charles+.app
  --uninstall          还原原版 Charles，并移除 Charles+.app
  --check              只检查本机 Charles 能否安装，不做任何改动
  --force-features     未适配的 Charles 版本上也强行启用右键菜单与标记色
  --no-launch          安装后不启动 Charles
  --apps-dir <目录>    指定安装目录（默认 /Applications）
  -h, --help           显示本说明

不需要 JDK，不联网，不修改原版备份；包内不含任何 Charles 的代码。
USAGE
}

while [[ $# -gt 0 ]]; do
    case "$1" in
        --keep-original) CP_MODE=alongside ;;
        --uninstall) CP_ACTION=uninstall ;;
        --check) CP_ACTION=check ;;
        --force-features) CP_FORCE_FEATURES=yes ;;
        --no-launch) CP_LAUNCH=no ;;
        --apps-dir) CP_APPS_DIR=${2:?--apps-dir 需要目录}; shift ;;
        -h|--help) cp_usage; exit 0 ;;
        *) cp_usage; exit 1 ;;
    esac
    shift
done

[[ $(uname -s) == Darwin ]] || cp_die "只支持 macOS"

if [[ "$CP_ACTION" == uninstall ]]; then
    cp_stop_charles
    cp_uninstall "$CP_APPS_DIR"
    exit 0
fi

# 1. 找一份干净的官方包作为底稿
CP_BASE=""
if [[ -n "$CP_SOURCE_APP" ]]; then
    CP_BASE="$CP_SOURCE_APP"
elif [[ -d "$CP_APPS_DIR/Charles.app" ]] && ! cp_is_enhanced "$CP_APPS_DIR/Charles.app"; then
    CP_BASE="$CP_APPS_DIR/Charles.app"
else
    cp_find_backup "$CP_APPS_DIR"
    CP_BASE="$CP_FIRST_BACKUP"
    if [[ -z "$CP_BASE" && -d "$CP_APPS_DIR/Charles.app" ]]; then CP_BASE="$CP_APPS_DIR/Charles.app"; fi
fi
[[ -n "$CP_BASE" && -d "$CP_BASE" ]] || cp_die "没有找到 Charles。请先从 charlesproxy.com 安装官方版本"

# 2. 预检
cp_preflight "$CP_BASE"
cp_log "Charles 版本：$CP_PF_VERSION"
cp_log "官方包指纹：$CP_PF_SHA"
if [[ "$CP_PF_FEATURES" == yes ]]; then
    cp_log "功能层：这个版本已完整适配，右键菜单与标记色可用"
else
    CP_PF_FEATURES=$CP_FORCE_FEATURES
    cp_log "功能层：这个版本尚未适配。汉化可以正常使用；右键菜单与标记色默认关闭（加 --force-features 可尝试）"
fi
if [[ "$CP_ACTION" == check ]]; then
    cp_log "检查通过，可以安装。"
    exit 0
fi

# 3. 取增强包
if [[ -z "${CP_PLUS_JAR:-}" ]]; then
    CP_PLUS_JAR="${TMPDIR:-/tmp}/charles-plus.$$.jar"
    cp_embedded_jar "$CP_PLUS_JAR" || cp_die "安装包里的增强数据缺失或已损坏，请重新下载"
fi
[[ -s "$CP_PLUS_JAR" ]] || cp_die "找不到增强包 $CP_PLUS_JAR"

# 4. 生成并安装
cp_stage "$CP_BASE" "$CP_PLUS_JAR" "$CP_PF_FEATURES" "$([[ "$CP_MODE" == replace ]] && echo Charles || echo Charles+).app"
cp_stop_charles
if [[ "$CP_MODE" == replace ]]; then
    cp_install_replacing "$CP_APPS_DIR" "$CP_PF_VERSION"
else
    cp_install_alongside "$CP_APPS_DIR"
fi
rm -rf "$CP_STAGE_DIR"

cp_log "已安装：$CP_INSTALLED"
if [[ "$CP_LAUNCH" == yes ]]; then
    open "$CP_INSTALLED"
    cp_log "已启动 Charles。"
else
    cp_log "未自动启动（--no-launch）。"
fi
if [[ "$CP_PF_FEATURES" == yes ]]; then
    cp_log "快捷键：⌥⌘1–⌥⌘7 给选中请求上色，⌥⌘0 清除。"
fi
cp_log "还原原版：重新运行本脚本并加 --uninstall"
exit 0
