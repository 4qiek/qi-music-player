# QI · 本地与在线音乐播放器

「沏」的简洁动态重构版。界面基底只使用黑、白、灰，强调色完全由用户自定义；支持本地音乐，以及通过你自己的流媒体服务器账号在线听歌。

- 包名：`com.qi.player`
- Android 8.0+（minSdk 26），targetSdk 34
- Kotlin + Jetpack Compose + Media3（ExoPlayer）
- 不依赖 Google Play 服务、Firebase 或第三方统计 SDK

## 下载与构建

前往 [Releases](https://github.com/4qiek/qi-music-player/releases) 获取安装包。源码构建：

```bash
git clone https://github.com/4qiek/qi-music-player.git
cd qi-music-player
# 新建 local.properties：sdk.dir=<你的 Android SDK 路径>
# 使用 JDK 17
./gradlew assembleRelease
# 产物：app/build/outputs/apk/release/app-release.apk
```

release 默认使用 debug 签名，覆盖安装后续同签名版本不会丢设置与歌单；正式发布到应用商店前请换成自己的签名。

## 前端结构

| 页面 | 功能 |
| --- | --- |
| 播放 | 大封面、轻量呼吸光与律动条、封面/歌词 3D 翻转、点击歌词跳转、收藏、循环/随机/倍速、定时停止 |
| 音乐 | 系统曲库与 SAF 文件夹双通道、搜索、歌曲/专辑/歌手、播放全部与随机播放 |
| 在线 | 流媒体服务器账号登录、曲库与服务器歌单同步、搜索、在线串流 |
| 歌单 | 收藏、最近播放、自建歌单创建/重命名/删除、从歌单移除 |
| 全局 | 底部四入口、迷你播放条、可展开播放队列（插下一首、追加、跳转、上下移动、移除、清空待播） |
| 设置 | 浅色/深色黑白灰外观、完整 HSV 自由选色与色板、歌词来源、淡入淡出、曲间间隙、文件夹导入 |

所有可见按钮均直接调用对应功能，不再依赖隐藏手势寻找曲库、均衡器或队列。

## 播放与音频后端

- 播放实例运行在 `MediaSessionService` 中：Activity 旋转或销毁不打断音乐。
- Media3 提供通知栏、锁屏、蓝牙耳机按键和系统媒体面板控制。
- 音频焦点由 ExoPlayer 处理；拔出耳机（becoming noisy）自动暂停。
- 支持顺序、列表循环、单曲循环、随机、倍速（0.75×–2×）和定时停止。
- 队列会话持久化，冷启动恢复曲目与进度但不自动外放。
- 支持从文件管理器「打开方式」打开外部音频。
- 十段均衡器是自研 PCM DSP（10 个 RBJ peaking biquad，31 Hz–16 kHz，±12 dB），支持开关和预设，不是装饰滑块。
- Hi-Res 只在采样率 >48 kHz、位深 ≥24 bit 或码率达标时显示，未知参数不虚标。

## 在线流媒体账号

本版接入 **Subsonic REST API（含 Navidrome 兼容服务）**：

1. 底部进入「在线」。
2. 填写服务器根地址，例如 `https://music.example.com`、用户名和密码。
3. 登录后自动同步歌曲与服务器歌单；点任意歌曲即可用 Media3 在线播放。

支持：token 认证、在线串流（默认原始音频流）、封面、服务器歌单、在线歌词读取、搜索、队列、收藏历史、均衡器和后台通知播放。

安全与边界：

- 密码只用于登录时计算 Subsonic `token = md5(password + salt)`；本地仅保存 token 与 salt，不保存密码。
- 私有服务器可运行在 HTTP 内网，因此 manifest 允许明文流量；公网强烈建议使用 HTTPS。
- 歌单页面编辑的是 QI 本地歌单；服务器歌单在「在线」页为只读同步，不回写删除服务器内容。
- 没有把歌曲下载到本机，也不绕过平台会员或 DRM。

### 为什么没有直接做 QQ 音乐 / 网易云 Cookie 登录

商业音乐平台的账号、曲库与会员播放权益受官方授权约束。网易云音乐有官方开放平台，移动应用或 IOT 能力需按开发者资质申请；QQ 音乐等也不能靠通用公开密码接口合法取得全曲流。抓 Cookie、模拟客户端或第三方「音源接口」容易失效，也有账号与版权问题，所以本版没有伪装成支持。若后续获得商业平台官方应用与播放 SDK 权限，可在现有播放器之上新增官方 SDK 音源适配层。

## 测试

```bash
./gradlew testReleaseUnitTest assembleRelease
```

测试覆盖 LRC 多时间标签/偏移/二分定位、时长与 Hi-Res 判定、均衡器开关旁通和 PCM 实际处理。
