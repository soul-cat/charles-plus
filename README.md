# Charles+ for macOS

[Charles Proxy](https://www.charlesproxy.com/) 的 macOS 增强包：**界面汉化、右键菜单、请求标记色**。

不改 Charles 的任何代码，不需要 JDK，单文件安装，可一键还原。

![请求标记色与汉化效果](assets/screenshot.png)

## 功能

| 功能 | 说明 |
| --- | --- |
| 界面汉化 | 菜单栏、右键菜单、表头、概览 / 计时 / 大小面板、状态列、筛选器占位文字 |
| 右键菜单 | 右键、触控板双指点按、Control-点击都能直接弹出（原版只响应 ⌘+左键），原生条目全部保留 |
| 请求标记色 | 逐条标记 7 种颜色，序列表与结构树同步显示，多选可一次上色，随会话文件保存 |
| 快捷键 | `⌥⌘1` – `⌥⌘7` 给选中请求上色，`⌥⌘0` 清除 |

用 ⌥⌘ 而不是 ⌘，是因为 Charles 已经占用了 `⌘1`–`⌘9` 和 `⌘0`。

## 安装

前提：macOS 13 及以上；已安装官方 Charles 5.x（Charles 是商业软件，请自行持有许可）。

```bash
curl -fsSLO https://raw.githubusercontent.com/soul-cat/charles-plus/main/install.sh && bash install.sh
```

不放心直接执行远程脚本的话，把上面的命令拆成两步，先看一眼 `install.sh` 再运行。脚本需要是磁盘上的文件，所以不能用 `curl … | bash` 的方式执行。

想先确认本机能不能装：

```bash
curl -fsSLO https://raw.githubusercontent.com/soul-cat/charles-plus/main/install.sh && bash install.sh --check
```

默认行为是把 `/Applications/Charles.app` 替换为增强版，原版自动备份为 `Charles 原版 x.y.z.app`。

| 选项 | 作用 |
| --- | --- |
| （无参数） | 替换 `/Applications/Charles.app`，原版备份 |
| `--keep-original` | 不替换原版，另装为 `/Applications/Charles+.app`（两者不要同时运行） |
| `--uninstall` | 还原原版 Charles，并移除 `Charles+.app` |
| `--check` | 只检查本机 Charles 能否安装，不做改动 |
| `--force-features` | 在尚未适配的版本上也启用右键菜单与标记色 |
| `--no-launch` | 安装后不自动启动 |

卸载：

```bash
curl -fsSLO https://raw.githubusercontent.com/soul-cat/charles-plus/main/install.sh && bash install.sh --uninstall
```

安装器不需要 JDK，除了下载它自己之外不联网，只读取 Charles 的应用包，包内不含任何 Charles 的代码。Charles 升级后重新运行一次安装器即可。它检测到已经是增强版时，会基于原版备份重新生成，不会产生第二个备份。

## 版本适配

| Charles 版本 | 汉化 | 右键菜单 / 标记色 |
| --- | --- | --- |
| 5.2.3（macOS） | 可用 | 可用 |
| 其他 5.x | 自动安装，新版本新增或改过措辞的文案可能漏翻 | 默认关闭，可用 `--force-features` 尝试 |

安装器会先做只读预检（模块名、启动配置、入口资源、语言包资源）。预检不通过就说明原因并退出，不会改动任何文件。

## 工作原理

增强包由互相独立的两层组成：

- **汉化层**：一份中文语言包，由 Charles 自己的加载器按系统区域读取；再加一份约 940 条的词典，在界面组件出现时替换掉代码里写死的英文。只依赖标准 Swing 接口。
- **功能层**：右键菜单、标记色、快捷键。Charles 的内部类名是混淆的，每个版本都会变，所以这一层在运行时按方法的参数和返回类型查找所需结构；对不上就自动停用，只影响它自己。

入口不靠改写字节码：通过一条启动参数，让 JVM 在初始化日志系统时构造增强包里的一个类。Charles 的 `charles.jar` 保持与官方完全一致，安装器也不会写入任何 Charles 的类。

增强后的应用是 ad-hoc 签名（修改应用包后原开发者签名无法保留），仅在本机使用。排查问题的日志在 `/tmp/charles-plus.log`。

## 已知限制

- 运行时拼接的句子不翻译，例如 `Sent request. Waiting for response…`。
- 下拉框选项仍是英文。
- 应用菜单最左侧的 `Help` 由 macOS 提供，无法翻译。

## 开发

需要 JDK 17 及以上。

```bash
./build.sh                       # 编译并打包 build/CharlesPlus.jar
./tools/make_installer.sh        # 生成单文件安装器 install.sh
./tools/dev_clone.sh             # 在 dist/ 下生成带调试通道的开发副本
./tools/restart_dev.sh           # 构建、重建开发副本并重启
```

| 路径 | 内容 |
| --- | --- |
| `src/cplus/` | 汉化层：入口 `Boot`、扫描器、词典翻译 |
| `src/cplus/feat/` | 功能层：特征发现、右键菜单、标记色、快捷键 |
| `res/` | 语言包与词典（`ui_zh_manual.tsv` 为人工覆盖，优先级最高） |
| `tools/` | 安装器各部分、打包脚本、文案抽取与合并脚本 |
| `install.sh` | 生成物：安装脚本 + 内嵌的 `CharlesPlus.jar` |

改个别译法：写进 `res/ui_zh_manual.tsv` 后重新 `./build.sh`。

调试不需要点界面：开发副本启动后往 `/tmp/charles-plus.cmd` 写一行命令，结果写到 `.done`（`tools/cmd.sh`）。可用命令：`dump`、`mark <行> <颜色>`、`tree <行> <颜色>`、`menu`、`keys`、`key <n>`、`shot`。

## 声明

非官方项目，与 XK72 Ltd 无关。
