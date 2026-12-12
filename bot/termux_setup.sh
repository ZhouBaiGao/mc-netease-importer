#!/data/data/com.termux/files/usr/bin/bash
# 手机单机跑自动建造（Termux），不需要电脑
# 用法：把本文件和 auto_import.py、xxx-setblock.txt 放到手机同一目录，在 Termux 里执行 bash termux_setup.sh
set -e

echo "== 1/3 安装依赖（python + adb） =="
pkg update -y >/dev/null 2>&1 || true
pkg install -y python android-tools || {
  echo "安装失败，试试先换源：termux-change-repo"; exit 1;
}

echo
echo "== 2/3 连接本机 adb（无线调试） =="
echo "请按下面步骤手动做一次："
echo "  设置 → 开发者选项 → 无线调试 → 打开"
echo "  → 点「使用配对码配对设备」，记下 IP:端口 和 6 位配对码"
echo "  → 在 Termux 里另开一个会话，执行： adb pair 127.0.0.1:配对端口"
echo "  → 输入配对码"
echo "  配对完成后回到这里按回车继续"
read -r -p "配对好了吗？（回车继续）" _

echo "开始连接..."
adb connect 127.0.0.1:5555 || true
adb devices

echo
echo "== 3/3 用法 =="
cat <<'TIP'
1) 先在手机上打开网易版，登录、进世界、站到目标位置（创造/管理员模式）
2) 切回 Termux，执行：
     python auto_import.py 你的文件-setblock.txt --mode phone --chat-x 300 --chat-y 1500
   --chat-x/--chat-y 换成你屏幕里聊天输入框的坐标
3) 想更快就调 --delay 0.05；老是发半截就调到 0.3
注意：Android 11 以下没有「无线调试配对」，需要 root 才能本机 adb；这种情况下只能用电脑连。
TIP
