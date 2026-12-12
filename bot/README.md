# 自动建造脚本（自助机器人）

读导入器导出的 `xxx-setblock.txt`，在**你自己已经打开的**网易版游戏里，一条条把命令发出去。

它不登录、不联网、不需要账号密码——游戏是你自己开的，脚本只模拟键盘或点击。所以没有封号风险，也不会被判定为改客户端。

## 前提

1. 先用 [导入器](../docs/index.html) 或 APK 把建筑转成 `-setblock.txt`；
2. 游戏里你是**管理员/创造模式**，能发 `/setblock`；
3. 角色站在建筑的原点位置（或者你在导入器里填过起点坐标）。

## 电脑端（网易版 PC）

```bash
pip install pyautogui pyperclip
python auto_import.py 城堡-setblock.txt --pre-delay 8 --delay 0.15
```

运行后 8 秒倒计时，你把游戏窗口切到前台。脚本会：按 `T` 打开聊天 → 粘贴 → 回车，循环。

- 急停：鼠标甩到屏幕左上角（pyautogui 的失灵保护）。
- 卡顿：把 `--delay` 加到 0.25～0.4。
- 速度：大约每秒 5～8 条，2000 个方块 5 分钟左右。

## 手机端（网易版手机）

需要电脑 + 数据线 + `adb`，手机打开「开发者选项 → USB 调试」。

```bash
python auto_import.py 城堡-setblock.txt --mode phone --chat-x 300 --chat-y 1500
```

**想在电脑上挂模拟器跑（推荐，能无人值守）**：先用模拟器（MuMu / 雷电 / 夜神）装网易版、登录你的账号、进世界，然后：

```bash
python auto_import.py 城堡-setblock.txt --mode phone --emulator mumu --chat-x 540 --chat-y 900
```

`--emulator mumu|ld|nightgod` 会自动 `adb connect` 到模拟器的端口（7555 / 5555 / 62001）。这条路的原理就是「你登录一次，程序接管这个已登录的窗口」，不需要任何人拿你的密码重新登录——注意同一个账号不能再被第二个客户端登录，会互相顶号。

`--chat-x/--chat-y` 是聊天输入框的屏幕坐标（先用开发者选项里的「指针位置」量一下）。

限制：`adb input text` 对引号和方括号不友好，带方块状态的命令（比如 `["color"="red"]`）可能发不出去。可以加 `--strip-states` 去掉状态，方块会变成默认颜色，或者干脆用手机版 APK 里的「写进网易存档」。

## 手机单机（不用电脑，Termux）

Android 11 及以上可以用无线调试在自己手机上跑 adb：

```bash
pkg install python android-tools
adb pair 127.0.0.1:配对端口     # 设置 → 开发者选项 → 无线调试 → 使用配对码
adb connect 127.0.0.1:5555
python auto_import.py 城堡-setblock.txt --mode phone --chat-x 300 --chat-y 1500
```

一键脚本：`bash termux_setup.sh`（会装依赖并引导你配对）。Android 10 及以下没有无线调试配对，得 root 或借电脑。

## 参数

| 参数 | 说明 |
| --- | --- |
| `--mode pc\|phone` | 电脑键盘 / adb 手机 |
| `--delay` | 每条之间等待秒数，默认 0.12 |
| `--pre-delay` | 开始前倒数秒数，默认 5 |
| `--chat-x/--chat-y` | 手机模式聊天框坐标 |
| `--strip-states` | 去掉方块状态，规避 adb 输入问题 |
| `--dry-run` | 只解析打印，不真的发 |
