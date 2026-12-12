# 网易版建筑导入器

把 `.schem` / `.schematic` / `.litematic` / `.nbt` / `.mcstructure` 建筑文件，转换成**我的世界（网易版）能直接导入**的结构包。

**在线直接用**：<https://zhoubaigao.github.io/mc-netease-importer/>

**下载安卓版**：[mcimport-1.0.0.apk](https://github.com/ZhouBaiGao/mc-netease-importer/releases/latest)（约 160 KB）

三种用法：

- **在线网页**：上面那个链接，打开就能转，纯前端、不上传、断网也能用（下下来双击 `docs/index.html` 同样）。
- **安卓版**：`com.lewan.mcimport`，全屏网页 + 悬浮窗。**APP 内多一个「写进网易存档」按钮**：授权「所有文件访问」后，直接列出你手机上的网易版存档，选中一个，结构就写进它的 `behavior_packs`，进游戏一句 `/structure load 名字 ~ ~ ~` 就出现，不用再拉文件。
- **自己编**：见文末。

![桌面版界面](screenshots/preview.png)

## 多文件拼合

一次选多个建筑文件（或用多选拖入），会自动沿 X 轴排开、间隔 4 格拼成一片再导出。

## 支持格式

| 格式 | 来源 | 说明 |
| --- | --- | --- |
| `.schem` | WorldEdit / Sponge（v1–v3） | varint 调色板，支持 gzip |
| `.schematic` | MCEdit / WorldEdit 旧版 | 数字方块 ID + data |
| `.litematic` | Litematica（投影模组） | 多区域、负尺寸翻转、跨 long 位打包 |
| `.nbt` | Java 结构方块 | 保存出来的 `.nbt` 结构 |
| `.mcstructure` | 基岩版结构方块 | 小端 NBT |
| `.mcpack` / `.zip` | 组件包 | 自动取出包里的建筑文件 |

## 导出

- **`.mcpack`**：手机点开，选「我的世界（网易版）」打开 → 装进「组件 / 我的组件」→ 游戏里放一个结构方块，改成「加载」模式，填名字点加载。
- **`.mcstructure`**：解压后放进 `Android/data/com.netease.x19/files/minecraftWorlds/<存档>/behavior_packs/<包>/structures/`，游戏里 `/structure load 名字 ~ ~ ~`。
- **`.schem`**：Java 版用，放进 `.minecraft/config/worldedit/schematics/`，`//schem load 名字` 后 `//paste -a`。
- **`.txt` 指令流**：每行一条 `/setblock`，起点坐标自己填（默认 0 0 0）。给房间机器人（InfiniteBot / IBI 这类）批量灌建筑用，也可以手动塞命令方块。
- **打包下载**：上面四种 + 一份中文使用说明，压成一个 zip。

默认把 Java 方块名映射成基岩/网易版兼容的旧版名（`planks`、`log`、`wool`、`stained_glass` 等）；取消勾选则输出 1.21+ 的新方块名（`oak_planks` 这种）。

## APK 内置机器人

APK 里有一块「内置机器人（自动建造）」，用来在**手机上直接**把建筑刷进游戏，不用电脑：

1. 点「开启无障碍」——系统设置里给「建筑导入器」打开开关；
2. 点「选取聊天按钮位置」——游戏开着，点一下聊天按钮；
3. 点「选取发送位置（可选）」——点一下键盘上的发送键（没有就靠回车）；
4. 回 APP 点「开始自动建造」，切回游戏别动屏幕。

文字优先用**无障碍直接写进输入框**，不需要输入法；只有写不进去时才会退到内置输入法（这时去点「切换输入法」选它）。

它不登录、不要密码、不改客户端：只模拟点击和输入，跟人手动敲命令是一回事。

## 自带的小机器人（bot/）

`bot/auto_import.py` 是我自己写的自助方案：读 `-setblock.txt`，在**你已经打开的游戏**里模拟键盘/adb 输入，一条条发命令。不登录、不要密码、不改客户端。

```bash
python bot/auto_import.py 城堡-setblock.txt --pre-delay 8
```

详见 [bot/README.md](bot/README.md)。速度大约 5～8 条/秒，2000 方块 5 分钟。想要秒级刷完整片建筑，只能上第三方协议客户端，那属于违规且有封号风险，本仓库不提供。

## 关于「机器人导入」

网易版没法让第三方程序直接连进去放方块，市面上那些「导入器 + 机器人」，走的是：**网易账号 Cookie 登录 → 第三方基岩协议客户端以玩家身份进你的房间 → 高速灌 setblock 指令**。所以它缺的从来是「指令流」这一环，本工具现在能把建筑直接吐成这份指令流，交给现成机器人执行即可。

提醒：第三方客户端属于违规操作，有封号风险，账号风险请自负。

## 已知限制

- 结构方块单次加载上限 64×64×64，更大的建筑请按区域拆分。
- 方块朝向、半砖上下这类**方块状态属性**没有完整迁移，进游戏可能要手动补。
- APK 用 WebView 承载全部逻辑，只要求 Android 5.0+，不需要联网。

## 安卓工程怎么编

没有 Gradle，用 aapt2 + javac + d8 + apksigner 手工构建：

```bash
cd android
KEYSTORE=/path/to/release.jks KS_PASS=你的密码 KS_ALIAS=别名 ./build.sh
```

需要的环境变量：`ANDROID_SDK`（默认 `~/android-sdk`）、`JAVA_HOME`（默认 `~/jdk17`）。构建脚本会先把 `../docs/index.html` 拷进 `assets/www/`，保证网页和 APK 用的是同一份代码。

产物：`android/建筑导入器-1.0.0.apk`

## 技术说明

网页端是**单文件、零依赖**：

- 自带一份纯 JS 的 DEFLATE 实现（stored / fixed / dynamic 三种块都支持，含 gzip 与 zlib 头），所以老安卓 WebView 上也能解压 `.schem`，不依赖 `DecompressionStream`。
- NBT 读写自实现，大小端各一套。
- `.mcpack` 用 store 模式打包，写好 UTF-8 通用标志位，中文文件名不乱码。
- 预览是画家算法 + 隐藏面剔除的等距立体渲染，可旋转、缩放。

## License

MIT

## 故障排查：内置输入法用不了

内置输入法只是退路，正常情况用不到它。现在流程是：

1. 点聊天按钮；
2. 无障碍直接给焦点输入框设文字（`ACTION_SET_TEXT`）；
3. 发送：优先输入法回车，其次点你标记的「发送位置」。

如果文字进不去（提示「文字进不去聊天框」），说明游戏聊天框不是原生输入框、无障碍也拿不到——这时只能靠输入法：

- 打开「开启内置输入法」勾选它；
- 再点「切换输入法」，在系统弹窗里选「建筑导入器输入法」（勾选 ≠ 启用，必须切换过去）；
- 还不行就说明网易版的聊天框对输入法也不友好，改用「写进网易存档」。

## 连点器（多点循环）

面板在「内置机器人」下面：

1. 点「添加连点位置」，切到游戏，点你要点的按钮——可以连着点好几个，系统按顺序记下来；按返回键结束。
2. 回来设置间隔（毫秒）和轮数（0 = 一直点）。
3. 点「开始连点」，切回游戏。停止就回来点「停止」。

依赖同一个无障碍服务，所以无障碍必须开着。
