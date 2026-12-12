#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
网易版建筑导入 · 自动建造小工具

读导入器导出的 xxx-setblock.txt，在**已经打开的游戏**里一条条把命令发出去。
不登录、不联网、不需要账号密码——游戏是你自己起的，这个工具只负责模拟按键。

两种模式：
  pc     网易版电脑端：模拟键盘 + 剪贴板粘贴（需 pip install pyautogui pyperclip）
  phone  网易版手机端：走 adb 模拟点击与输入（需装 adb、手机开 USB 调试）

示例：
  python auto_import.py 城堡-setblock.txt
  python auto_import.py 城堡-setblock.txt --delay 0.2 --pre-delay 8
  python auto_import.py 城堡-setblock.txt --mode phone --chat-x 300 --chat-y 1500
  python auto_import.py 城堡-setblock.txt --mode phone --emulator mumu --chat-x 540 --chat-y 900
  python auto_import.py 城堡-setblock.txt --dry-run
"""

import argparse
import os
import subprocess
import sys
import time


def load_commands(path, strip_states=False):
    cmds, skipped = [], 0
    with open(path, 'r', encoding='utf-8', errors='ignore') as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith('#'):
                continue
            if not line.startswith('/'):
                line = '/' + line
            if strip_states and '[' in line:
                line = line[:line.index('[')].strip()
                skipped += 1
            cmds.append(line)
    return cmds, skipped


def run_pc(cmds, delay, pre_delay):
    try:
        import pyautogui
        import pyperclip
    except ImportError:
        print('缺少依赖，先运行：pip install pyautogui pyperclip')
        sys.exit(1)

    pyautogui.PAUSE = 0.02
    print(f'共 {len(cmds)} 条，{pre_delay} 秒后开始。')
    print('请把游戏切到前台、角色站在目标位置，期间别动鼠标键盘（鼠标移到屏幕左上角可急停）。')
    for i in range(pre_delay, 0, -1):
        print(f'  {i} ...', end='\r')
        time.sleep(1)

    total = len(cmds)
    for i, cmd in enumerate(cmds, 1):
        pyperclip.copy(cmd)
        pyautogui.press('t')
        time.sleep(0.05)
        pyautogui.hotkey('ctrl', 'v')
        time.sleep(0.05)
        pyautogui.press('enter')
        time.sleep(delay)
        if i % 50 == 0 or i == total:
            print(f'  进度 {i}/{total}  ({i * 100 // total}%)')

    print('完成。')


def run_phone(cmds, delay, pre_delay, adb_path, chat_x, chat_y, serial):
    base = [adb_path] + (['-s', serial] if serial else [])
    try:
        probe = subprocess.run(base + ['devices'], capture_output=True, text=True, timeout=15)
    except FileNotFoundError:
        print(f'找不到 adb：{adb_path}。装好 platform-tools 后把路径传给 --adb。')
        sys.exit(1)
    if 'device' not in probe.stdout:
        print('没检测到设备。请确认手机已开「USB 调试」，数据线连上，adb devices 能看到设备。')
        print(probe.stdout)
        sys.exit(1)

    def sh(*args):
        subprocess.run(base + list(args), capture_output=True, text=True, timeout=25)

    print(f'共 {len(cmds)} 条，{pre_delay} 秒后开始。游戏需在前台，角色站好。')
    for i in range(pre_delay, 0, -1):
        print(f'  {i} ...', end='\r')
        time.sleep(1)

    total = len(cmds)
    for i, cmd in enumerate(cmds, 1):
        sh('shell', 'input', 'tap', str(chat_x), str(chat_y))
        time.sleep(0.15)
        sh('shell', 'input', 'text', cmd.replace(' ', '%s'))
        time.sleep(0.12)
        sh('shell', 'input', 'keyevent', '66')
        time.sleep(delay)
        if i % 20 == 0 or i == total:
            print(f'  进度 {i}/{total}  ({i * 100 // total}%)')

    print('完成。若游戏只收到半截命令，把 --delay 调到 0.35 或更大。')


def main():
    ap = argparse.ArgumentParser(description='网易版建筑自动建造（读 setblock.txt，模拟输入）')
    ap.add_argument('file', help='导入器导出的 xxx-setblock.txt')
    ap.add_argument('--mode', choices=['pc', 'phone'], default='pc')
    ap.add_argument('--delay', type=float, default=0.12, help='每条之间等待秒数，游戏卡就调大')
    ap.add_argument('--pre-delay', type=int, default=5, help='开始前倒数秒数，留时间切窗口')
    ap.add_argument('--adb', default='adb', help='adb 可执行文件路径')
    ap.add_argument('--emulator', choices=['mumu', 'ld', 'nightgod'], help='安卓模拟器：自动连它的 adb 端口（mumu 7555 / 雷电 5555 / 夜神 62001）')
    ap.add_argument('--serial', default='', help='多设备时填 adb devices 里的序列号')
    ap.add_argument('--chat-x', type=int, default=300, help='手机模式：聊天输入框 x 坐标')
    ap.add_argument('--chat-y', type=int, default=1500, help='手机模式：聊天输入框 y 坐标')
    ap.add_argument('--strip-states', action='store_true', help='手机模式遇到引号问题时可去掉方块状态')
    ap.add_argument('--dry-run', action='store_true', help='只解析不执行，检查指令是否正确')
    args = ap.parse_args()

    if not os.path.exists(args.file):
        print('找不到文件：' + args.file)
        sys.exit(1)

    cmds, skipped = load_commands(args.file, args.strip_states)
    if not cmds:
        print('文件里没有可执行的指令。')
        sys.exit(1)

    print(f'读取到 {len(cmds)} 条指令，模式：{args.mode}' + (f'，去掉状态 {skipped} 条' if skipped else ''))
    if args.dry_run:
        for c in cmds[:5]:
            print('  ' + c)
        print('  ...')
        print('  末尾：' + cmds[-1])
        return

    if args.mode == 'pc':
        run_pc(cmds, args.delay, args.pre_delay)
    else:
        serial = args.serial
        if args.emulator and not serial:
            port = {'mumu': '7555', 'ld': '5555', 'nightgod': '62001'}[args.emulator]
            serial = '127.0.0.1:' + port
            subprocess.run([args.adb, 'connect', serial], capture_output=True, text=True)
            print('已连接模拟器：' + serial)
        run_phone(cmds, args.delay, args.pre_delay, args.adb, args.chat_x, args.chat_y, serial)


if __name__ == '__main__':
    main()
