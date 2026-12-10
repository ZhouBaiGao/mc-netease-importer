# 网易版建筑导入器

把 `.schem` / `.schematic` / `.litematic` / `.nbt` / `.mcstructure` 建筑文件，转换成**我的世界（网易版）能直接导入**的结构包。

**在线直接用**：<https://zhoubaigao.github.io/mc-netease-importer/>

**下载安卓版**：[mcimport-1.0.0.apk](https://github.com/ZhouBaiGao/mc-netease-importer/releases/latest)（约 160 KB）

三种用法：

- **在线网页**：上面那个链接，打开就能转，纯前端、不上传、断网也能用（下下来双击 `docs/index.html` 同样）。
- **安卓版**：`com.lewan.mcimport`，全屏网页 + 悬浮窗，可以直接把转换结果丢进游戏目录。
- **自己编**：见文末。

![桌面版界面](screenshots/preview.png)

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
- **打包下载**：上面三种 + 一份中文使用说明，压成一个 zip。

默认把 Java 方块名映射成基岩/网易版兼容的旧版名（`planks`、`log`、`wool`、`stained_glass` 等）；取消勾选则输出 1.21+ 的新方块名（`oak_planks` 这种）。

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
