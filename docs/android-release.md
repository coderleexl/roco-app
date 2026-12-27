# 时光匣 Android 正式版

从 0.2.0（versionCode 37）起，GitHub Actions 统一使用一张长期证书签名。安装包支持 Android 8.0 及以上的 64 位 ARM 设备。应用 ID 保持 `io.github.coderleexl.rocoapp`。

正式签名证书 SHA-256

`8fd116fcc9ac99ad4a5c53e3126e11332c8ef8be2672c7b2b8f1e912c0fd00e4`

同一证书签名的更高版本可以覆盖升级。旧版 Debug、本地测试签名和 2026 年 11 月未公开发行的候选签名均不同。遇到签名不匹配请保留原安装，切勿卸载或清数据。APK 的 SHA-256 每版都会变化，签名证书指纹保持不变。

## 换电脑如何构建

1. 在任意电脑提交代码到 main。正式发布前递增 `app/build.gradle.kts` 的 versionCode，设置未发布的 versionName，并准备 `docs/releases/<versionName>.md`。
2. 在 [Actions → Android build and smoke test](https://github.com/coderleexl/roco-app/actions/workflows/android.yml) 点 Run workflow，选择 main。默认不勾选 publish，生成可下载的 `time-casket-android-release` 构建。提交信息含 `[android-release]` 的 main 推送也可请求该构建。
3. 需要正式公开发布时，在同一入口勾选 publish。成功后在 [Releases](https://github.com/coderleexl/roco-app/releases) 下载 `time-casket-<版本>-release.apk`。旧的 `[release]` 标记只用于 Debug 预发布。
4. 用同页的 `SHA256SUMS.txt` 核对文件。可用 Android Build Tools 的 `apksigner verify --verbose --print-certs 文件名.apk` 核对上方证书指纹。

## 构建检查和密钥维护

同一次运行需先通过引擎回归、Debug 单元测试、lint、构建和 GeckoView 样例。随后使用该运行的引擎编译 Release，执行 lintRelease、签名、证书指纹、包名、版本号、ABI、非调试标记、16 KiB 对齐和完整 Ruffle 资源校验。公开前再次核对 APK 摘要。不会覆盖已有标签或同名版本。

正式签名仅由 Actions 使用仓库 Secret `ANDROID_RELEASE_SIGNING_JSON`。日常开发无需在电脑间复制密钥。缺少配置时只保留带 unsigned 标记的不可安装产物，证书不符时签名检查失败。不要把本地调试签名作为正式签名。

如需恢复配置，由管理员使用原始受保护备份，在可信本机将 `keystore_base64`、`alias`、`store_password`、`key_password` 四个字段组成 JSON，经标准输入写入同名 Secret。先核对证书指纹，再运行一次未勾选 publish 的构建。私钥、密码和 JSON 不进入仓库、日志、工单或发行附件。请保留独立的加密离线备份。
