# TailControl Integrated

为 [Tailscale Integrated 完整模块](https://github.com/Sc-Eric-B/magisk-tailscale)适配的 Android 管理界面，基于 [ArchChen1/Magisk-Tailscaled-GUI](https://github.com/ArchChen1/Magisk-Tailscaled-GUI)（TailControl）。保留上游作者署名与 AGPL-3.0 许可证；上游说明见 [README.upstream.md](README.upstream.md)。

## 使用条件

- Android 10+；现有完整模块仅支持 arm64 手机。
- 安装 Tailscale Integrated **v3.1.1 或更新的兼容版本**，模块 ID 必须为 `magisk-tailscaled`，安装后重启。
- 在 Magisk / KernelSU / SuKiSU 中单独授予 **TailControl Integrated** root 权限。无需取消对 ADB 的 root 隐藏。
- 不兼容上游原版模块、独立 tailscale-hosts 桥接模块或官方 Tailscale Android VPN 应用的管理接口。
- GUI 不包含 Tailscale 二进制、不安装或删除模块，不迁移登录身份。已有模块的登录状态直接沿用。

## 安装与操作

本分支移除了 GUI 的 Drop 页面及导航栏自定义中的 Drop 入口。旧版本恢复到 Drop 页面时会自动返回首页。系统文件分享入口、现有 Drop 快捷磁贴和后台组件不在本次页面移除范围内。

优化构建继续开启 R8 与资源裁剪。从 **2.1.1-integrated.3** 起使用固定签名；私钥保存在仓库 Actions Secrets 和维护者本地备份中，不进入 Git。每次构建会校验 `signing-certificate.sha256`，缺失密钥或指纹不匹配时拒绝发布安装包。

应用包名为 `top.cenmin.tailcontrol.integrated`。固定证书 SHA-256：`8a744afdd95b46126e31d397b5f8a0b8c17d37887f14e4e3aeea4388bf306cf7`。

**首次从之前的临时调试签名版本升级：卸载旧 GUI，再安装本次 Release APK 并重新授予 root。不要卸载 Tailscale 模块。模块及登录状态保留；GUI 本地设置会重置。此后保留固定密钥，即可覆盖升级。**

从 [Releases](https://github.com/Sc-Eric-B/Magisk-Tailscaled-GUI/releases) 下载安装包。PR 构建和未配置密钥的本地构建只能生成标有 `-unsigned` 的验证 APK，不能直接安装。

1. 先安装并启用完整模块、重启，再安装 GUI 并授权 root。
2. 已登录设备打开 GUI 即可查看节点；新设备进入账号页登录并打开授权链接。
3. 首页连接/断开控制 Tailscale 连接；设置页启动/停止/重启通过模块管理器完成，停止服务保留登录。
4. 设置页的“完整模块状态”可刷新 hosts、CMFA、IPv4/IPv6 路由守护状态及近期日志。
5. 开机自动组网由模块承担，退出 GUI 无需停止模块，也不需要每次开机打开应用。

## 与完整模块的适配

| 项目 | 本分支行为 |
| --- | --- |
| CLI | 固定调用 `/data/adb/modules/magisk-tailscaled/cli.sh`，使用模块既有 socket |
| 服务管理 | 在 init 挂载命名空间调用 `manager.sh run / stop / status`；后台启动有就绪超时检查 |
| 兼容检查 | 检查 standalone 标记、管理脚本、CLI；模块停用或待移除时拒绝启动 |
| DNS | 强制 `--accept-dns=false`，名称解析继续由模块 hosts / CMFA 同步承担 |
| 路由 | 完整模块负责维护，禁用 GUI 旧 AltRepo 路由脚本修改 |
| 日志 | 读取 `/data/adb/tailscale-integrated/daemon.log` 和 `manager.log` |
| TailDrop | 运行时检测 CLI 的 file 子命令，不支持时不能启动接收；不再批量杀死 tailscale 进程 |
| 自定义参数 | 解析为参数并逐项 shell 转义，禁止替换 socket 或用 `--` 绕过 DNS 约束 |
| 更新检查 | 指向本 fork，不会提示安装上游未适配版本 |

本界面不会启用 SmartDNS、设置普通网络 DNS、启动 Clash 或创建 Android VPN。出口节点、子网路由、Tailscale SSH 等选项仍会改变 Tailscale 行为，应按需配置。GUI 并不修复模块所有网络问题；实际路由取决于模块版本和手机系统。

## 已知限制与验证

- 本次适配不代表已完成手机实测，尤其需要验证 SuKiSU 授权、首次登录、后台启动、Clash 开关、重启后的连通性。
- CMFA 同步的版本支持范围和 `reload=failed` / `reload=next_start` 语义沿用完整模块；GUI 只显示状态。必要时手动停止、启动 CMFA，使已保存的覆写生效。
- 历史微信公众号图片异常没有足够证据证明彻底修复，不把此次 GUI 适配当作该问题的修复。
- 仅对已有模块接口做适配，不额外支持任意子网、出口节点路由或所有 ROM 的网络策略。
- 首次没有已发布 APK Release 时，应用内检查更新可能提示失败；可先从 Actions 获取构建。

## 构建

使用 JDK 17+、Android SDK 36、项目 Gradle Wrapper：

```sh
./gradlew testDebugUnitTest assembleOptimized lintOptimized
```

自动构建会运行参数安全与模块启动命令的单元测试，并上传经过裁剪且通过固定签名校验的 APK；PR 构建不读取签名密钥，仅输出未签名验证包。构建不会使用上游签名密钥、Telegram 通知或发布到上游仓库。
