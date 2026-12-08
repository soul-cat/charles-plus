# ===== 安装核心逻辑（被安装器和 build.sh --install 共用；需要 bash 3.2 兼容）=====
# 第一个匹配“Charles 原版 x.app”的备份路径放进 CP_FIRST_BACKUP
cp_find_backup() {
    CP_FIRST_BACKUP=""
    local candidate
    for candidate in "$1"/Charles\ 原版*.app; do
        if [[ -z "$CP_FIRST_BACKUP" && -d "$candidate" ]]; then
            CP_FIRST_BACKUP="$candidate"
        fi
    done
    return 0
}
CP_MODULE=com.charlesproxy
CP_REL_DIR=Contents/Library/CharlesPlus
CP_JAR_NAME=CharlesPlus.jar
# 已完整适配功能层的官方 charles.jar 指纹："<sha256> <版本>"
CP_KNOWN_JARS='1be49047182a3040447dccb6ff51e318cce7d8dc89fc010d63bdaa9abc06b276 5.2.3'

cp_log() { printf '%s\n' "$*"; }
cp_die() { printf '\n错误：%s\n' "$*" >&2; exit 1; }

cp_is_enhanced() { [[ -d "$1/$CP_REL_DIR" ]]; }

cp_version() {
    /usr/libexec/PlistBuddy -c "Print :CFBundleShortVersionString" "$1/Contents/Info.plist" 2>/dev/null || echo unknown
}

cp_jar_sha() { shasum -a 256 "$1" | awk '{print $1}'; }

cp_running() { pgrep -f 'Charles[^/]*/Contents/MacOS/Charles$|Charles\+\.app/Contents/MacOS/Charles$' 2>/dev/null; }

# 先请 Charles 正常退出（它会在退出时还原系统代理），退不掉再结束进程
cp_stop_charles() {
    [[ -n "$(cp_running)" ]] || return 0
    osascript -e 'tell application id "com.xk72.Charles" to quit' >/dev/null 2>&1 || true
    local i
    for i in $(seq 1 10); do
        [[ -z "$(cp_running)" ]] && return 0
        sleep 0.5
    done
    pkill -f 'Charles[^/]*/Contents/MacOS/Charles$|Charles\+\.app/Contents/MacOS/Charles$' 2>/dev/null || true
    for i in $(seq 1 10); do
        [[ -z "$(cp_running)" ]] && return 0
        sleep 0.5
    done
    cp_die "Charles 仍在运行，请先退出后重试"
}

cp_has_option() {
    local options
    options=$(/usr/libexec/PlistBuddy -c "Print :JVMOptions" "$1" 2>/dev/null || true)
    printf '%s\n' "$options" | awk -v line="    $2" '$0 == line { found = 1 } END { exit !found }'
}

# JVMOptions 里没有相同值就插到最前
cp_ensure_option() {
    cp_has_option "$1" "$2" && return 0
    /usr/libexec/PlistBuddy -c "Add :JVMOptions:0 string $2" "$1" >/dev/null || cp_die "写入启动参数失败：$2"
}

# 预检：只读，判断汉化层能否在该版本上工作，并决定功能层是否启用
# 预检：只读，判断汉化层能否在该版本上工作，并决定功能层是否启用
# 注意：脚本开了 pipefail，不能用 "cmd | grep -q"（grep 提前退出会让前者断管而判为失败），一律先取输出再匹配
cp_preflight() {
    local app="$1" jar="$1/Contents/Java/charles.jar" listing module_info
    [[ -d "$app" ]] || cp_die "找不到 $app"
    [[ -f "$jar" ]] || cp_die "找不到 $jar"
    /usr/libexec/PlistBuddy -c "Print :JVMOptions" "$app/Contents/Info.plist" >/dev/null 2>&1 || cp_die "这个版本的启动配置没有 JVMOptions，无法注入启动参数"
    module_info=$(unzip -p "$jar" module-info.class 2>/dev/null || true)
    [[ "$module_info" == *"$CP_MODULE"* ]] || cp_die "模块名不是 $CP_MODULE，注入方式不适用"
    listing=$(unzip -l "$jar" 2>/dev/null || true)
    [[ "$listing" == *"charles-logging.properties"* ]] || cp_die "包里没有 charles-logging.properties，入口不可用"
    [[ "$listing" == *"com/charlesproxy/strings.properties"* ]] || cp_die "包里没有语言包资源，汉化层不适用"
    CP_PF_VERSION=$(cp_version "$app")
    CP_PF_SHA=$(cp_jar_sha "$jar")
    CP_PF_FEATURES=no
    if printf '%s\n' "$CP_KNOWN_JARS" | awk -v sha="$CP_PF_SHA" '$1 == sha { found = 1 } END { exit !found }'; then
        CP_PF_FEATURES=yes
    fi
    return 0
}

cp_apply() {
    local app="$1" jar="$2" features="$3"
    local dir="$1/$CP_REL_DIR" plist="$1/Contents/Info.plist"
    rm -rf "$dir"
    mkdir -p "$dir"
    cp "$jar" "$dir/$CP_JAR_NAME"
    if [[ "$features" == yes ]]; then echo 1 > "$dir/features"; else echo 0 > "$dir/features"; fi
    cp_ensure_option "$plist" "-Duser.country=CN"
    cp_ensure_option "$plist" "-Duser.language=zh"
    cp_ensure_option "$plist" "--patch-module=$CP_MODULE=\$APP_ROOT/$CP_REL_DIR/$CP_JAR_NAME"
    # 成对插入：Charles 自己也有 --add-exports，所以不能按“已存在”判断，必须紧跟我们的目标写一个
    if ! cp_has_option "$plist" "$CP_MODULE/cplus=java.logging"; then
        cp_ensure_option "$plist" "$CP_MODULE/cplus=java.logging"
        /usr/libexec/PlistBuddy -c "Add :JVMOptions:0 string --add-exports" "$plist" >/dev/null || cp_die "写入启动参数失败：--add-exports"
    fi
    cp_ensure_option "$plist" "-Djava.util.logging.config.class=cplus.Boot"
    find "$app" -exec xattr -c {} + 2>/dev/null || true
    codesign --force -s - "$app" >/dev/null 2>&1 || cp_die "重新签名失败"
}

# 在临时目录里基于“干净的官方包”生成增强版，返回路径
cp_stage() {
    local base="$1" jar="$2" features="$3" name="$4"
    CP_STAGE_DIR=$(mktemp -d "${TMPDIR:-/tmp}/charles-plus.XXXXXX")
    ditto "$base" "$CP_STAGE_DIR/$name" || cp_die "复制 $base 失败"
    cp_apply "$CP_STAGE_DIR/$name" "$jar" "$features"
    CP_STAGED_APP="$CP_STAGE_DIR/$name"
}

cp_backup_path() { echo "$1/Charles 原版 $2.app"; }

# 替换模式：原版改名为备份，增强版放到 Charles.app
cp_install_replacing() {
    local apps="$1" target="$1/Charles.app" version="$2"
    if [[ -d "$target" ]]; then
        if cp_is_enhanced "$target"; then
            rm -rf "$target"
        else
            local backup
            backup=$(cp_backup_path "$apps" "$version")
            [[ -d "$backup" ]] && rm -rf "$backup"
            mv "$target" "$backup" || cp_die "备份原版失败"
            cp_log "原版已备份为：$backup"
        fi
    fi
    mv "$CP_STAGED_APP" "$target" || cp_die "安装到 $target 失败，请确认对该目录有写入权限"
    CP_INSTALLED="$target"
}

# 并存模式：原版不动，增强版装为 Charles+.app
cp_install_alongside() {
    local side="$1/Charles+.app"
    [[ -d "$side" ]] && rm -rf "$side"
    mv "$CP_STAGED_APP" "$side" || cp_die "安装到 $side 失败，请确认对该目录有写入权限"
    CP_INSTALLED="$side"
}

cp_uninstall() {
    local apps="$1" target="$1/Charles.app" side="$1/Charles+.app" backup=""
    for candidate in "$apps"/Charles\ 原版*.app; do
        if [[ -d "$candidate" ]]; then
            backup="$candidate"
        fi
    done
    if [[ -d "$target" ]] && cp_is_enhanced "$target"; then
        if [[ -n "$backup" ]]; then
            rm -rf "$target"
            mv "$backup" "$target" || cp_die "恢复原版失败"
            cp_log "已恢复原版 Charles：$target"
        else
            cp_die "$target 是增强版，但没有找到原版备份。请重新安装官方 Charles 后再运行 --uninstall"
        fi
    else
        cp_log "$target 不是增强版，无需还原"
    fi
    if [[ -d "$side" ]]; then
        rm -rf "$side"
        cp_log "已移除 $side"
    fi
}
