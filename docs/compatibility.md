# Compatibility gates

## 0.2.0（code 37）战斗性能和签名边界

魅族 21 在 code 36 已能进城堡、战斗并显示中文技能。用户报告登录礼包曾报错，随后已领取。是否由活动资源、脚本或 HTTP 桥触发仍未知，本轮没有调整领取请求。用户确认战斗动画严重卡顿且音乐断续，旧演示图只能证明画面能显示。

code 37 修复热重载沿用旧画质、切后台后内存告警持续、QQ 快捷授权脚本重复注册等问题。无偏好时改用流畅和 1.0x。Ruffle 的实际 JS 配置合并已离线复现并通过修复对照，未测新版真机帧率和音频连续性。请在相同场景和设置下对照，应用外壳绘制帧数和主进程 PSS 均不能替代游戏视图与全部相关进程数据。

本地原测试证书覆盖安装 code 37 成功。[正式发布运行](https://github.com/coderleexl/roco-app/actions/runs/52125312390) 同一提交的 8 项模拟器样例、签名和发布通过。独立 push 检查首次活动 HTTP 样例超时，重跑后通过，详见[交接](handoff.md)。首次正式签名仅用于正式版系列，不能直接覆盖旧测试签名。

## 0.2.0（code 30）待真机验收：沉浸交互壳、虚拟手柄/鼠标、手机 QQ 快捷授权、Flash 降载优化与 98MB Release 瘦身

2026-12-27（续）：新增手机 QQ 快捷授权（仅对 `graph.qq.com`/`*.ptlogin2.qq.com`/`openmobile.qq.com` 分域切换 Android 移动 UA，`<queries>` + `QqAuthPolicy` 可信来源与 QQ/TIM 包名白名单受限放行 `wtloginmqq://`/`mqqapi://`/`tim://` 深链，设置页可随时开关切换回扫码/账密，不记录原始授权链接）。实际唤起手 Q 及确认后回调是否回写至时光匣待真机实测。

2026-12-27：新增 Jetpack Compose（Flyme/iOS 风格）沉浸外壳、解耦的 `GameHost`/`GeckoGameHost`、黑边 8 向虚拟手柄与拖拽布局编辑、虚拟鼠标触控板（`SOURCE_MOUSE` 悬停/点击/拖拽/滚轮）、悬浮中文输入条与画面缩放；同时为 Flash 补齐默认均衡画质与 1.5x DPR 上限、全屏视口样式缓存去重、外围装饰 Flash 挂起、Release 默认关闭高开销诊断抓包以及内存健康度监测。Release 包切换为单 `arm64-v8a` + `.so` 压缩 + R8 裁剪，体积从 388.15 MB 降至 98.17 MB（Debug 保留 `x86_64` 供模拟器回归，体积 200.69 MB）。本地 Node 76 / Python 6 / iOS bridge 7 / JVM 18 / `lintDebug` / `lintRelease` / 双包 `verify_ruffle_apk.py` / `zipalign -c -P 16 4` 全部通过；**真机交互、帧率、内存改善、战斗文字/音乐/活动兼容与云端 8 项 Gecko smoke 仍待验收**。

## 0.1.27待验证：PP战斗图标

用户最新确认战斗栏有PP药，但**图标变成生命药水**；旧“战斗无药/翻页”只是中途假设，不能再当结论。生命药恢复及背包打开已获确认，用户现评价“差不多能玩了”，不等于PP恢复、所有活动或长期稳定性通过。

原创Loader红蓝样例在完整原版0.7.1复现取消后交回旧图：正常红→蓝正确，取消红改载蓝却收到红。0.1.27准备图片延迟回调补丁、源码重建核心，保留原版扩展集成文件。原版准确错误序列与补丁红→蓝→蓝/COMPLETE1正向回归在云端通过，本地补丁回归再次通过；Node72/Python边界6/JVM15/lint/两APK/签名和完整扩展字节校验通过。0.1.27/code28已install -r覆盖成功并查询确认，保留数据。真实Gecko八项云端样例仍运行，官网图标/PP恢复未验收。未改图标资源、物品协议、库存或PP值。最终云端证据和失败项见handoff。

用户已确认0.1.25人物背包可打开，仍有新弹窗；缓存出现angel_info_tools同类来源限制。0.1.26/code27、兼容1.5.0由逐接口名单转为“保留12项已验路径＋新游戏GET匿名HEAD核对服务器XML/CORS声明”，不是所有CGI直接放行。每页128路径、4s超时/并发缓存，匿名核对不带查询/Cookie/Referer/原headers；敏感流程保持原路径，原GET不重发/状态不伪造。Node72/JVM15/lint/两APK/签名资源校验通过；真实Gecko两realm样例验证匿名HEAD、带测试Cookie/查询/header的后续GET、本realm原流及403，5.376s通过。已覆盖安装并确认版本，官网新弹窗效果待用户验收。PP药缺失、404、脚本/渲染错误和高内存不因此判定解决。

0.1.24用户明确报告非战斗点击背包无响应、战斗找不到PP药水，但生命药水可正常恢复；没有证实库存丢失或整个用药链路损坏。公开人物背包源码显示开窗前等待flaunt_suit_rank引导状态，真机缓存该接口CORS且匿名HEAD策略与web2来源不匹配。0.1.25/code26、兼容1.4.6只追加该精确游戏GET（总12项），Node65/JVM15/lint/两APK及签名/原版资源校验通过，已覆盖安装并确认版本；真实背包恢复待用户验收。战斗PP列表走Socket，仍单独排查。用户已纠正棕色满屏后“刷新游戏有用”，内存问题未修复。

0.1.23真机验收FAILED：选服后一直加载，实际webgl、区服endpoint7双向连接成功，但AVM2报固定RustError“Render backend does not support BitmapData.draw”。0.1.24/code25、兼容1.4.5撤回默认传统WebGL试验，恢复自动/显式后端选择，保留字体/活动/退出日志；新增仅数字位图绘制能力错误计数。用户已确认恢复并正在战斗；真机wgpu-webgl、bitmapDrawErrors0。完整战斗/技能文字仍待反馈，战斗PSS约4.76～5.30GiB且GPU有回落，退出战斗后的内存对照尚未取得。卡住阶段更低GPU PSS不算性能通过，不能把64项模型/文字样例代替完整游戏图形能力；内存/文字/活动/声音/QQ需求仍有待办。

0.1.22安装后用户报告卡顿/闪退。只读本包进程PSS合计约2.21GiB、GPU约1.34GiB；有后台LOW_MEMORY及较早Adreno驱动SIGSEGV，最近退出为覆盖更新，未确认本次前台退出唯一原因。0.1.23/code24、兼容1.4.4对默认/自动配置试用传统webgl，保留显式后端；Debug/API30+补本包退出原因元数据。真实内存、速度、图形兼容与稳定性均待验收，不把“选了较简单后端”当性能修复完成。QQ授权/活动/文字/声音剩余项继续保留。

0.1.21用户再次报告2032 Stream Error和打开活动后的ioerror，技能文字本轮未反馈；只读确认系统字体canvas实际已加载。0.1.22/code23、兼容1.4.3为新观测且公开响应同类的discovery/mend_shape/dawn_hymn三个游戏GET补转发（总11项），并在原生网页alert补固定错误类别数字日志。实际活动/2032/技能名/音乐仍待验证，QQ免扫码授权只有可行性排查，尚未实现；不得把外部QQ启动等同于游戏登录。

0.1.20用户报告首次进入仍IOError，随后其他操作较好，但战斗技能按钮可点、文字空白且仍多次error；不算完整战斗通过。文件桥完成12次、无失败计数，IO到4、traceErrors到6。两条脱敏公开类栈均指向活动1989的setBossPage，另有已知静态404；不能一概归因跨域。0.1.21/code22、兼容1.4.2针对未嵌入字形的设备字体启用受限系统canvas字体渲染，并补Error#1009/#1010/#2032及字体的固定数字分类。真实技能显示、初始IOError和音乐仍待验证。

0.1.19 physical logs now show repeated IO failures, with directory/zone6 connected and first transfer in both directions. The previous res-only diagnostic extractor missed14 game-CGI CORS failures. Public activity CGI HEADs return200/XML but allow onlyhttps://res.17roco.qq.com; the running page isweb2.0.1.20/code21 delegates8 verified activity GETs through the existing official home fetch, preserving its same-origin context and the server's CORS headers. A local Response wraps the original stream for the game's wasm-bindgen realm check; native Request getters also accept genuine foreign Requests while rejecting shadowed URLs. Node61/JVM14/lint/APKs pass; real two-realm Gecko fixture validates foreign Request input, bytes and403 preservation. Actual activity acceptance remains pending, and the three static404 resources still exist as failures.0.1.19 read-only fullscreen geometry is now inside the viewport; touch/music acceptance is still separate.

0.1.18 physical acceptance FAILED: game-only mode shows black, and gifts/activities still trigger IOError. Read-only geometry shows a running main movie but its outer frame starts near y885, entirely below the662-high visual viewport; a presentation acknowledgement did not establish visibility.0.1.19/code20 uses visualViewport size/offsets/events plus same-target periodic refitting. The exact stale-position regression is reproduced then fixed; a real Gecko local DOM/CSS fixture validates bounds across rotation and restoration. Official crop/touch still needs physical acceptance. Three previously adapted exbn resources now report200; two numbered activity script SWFs remain public404 despite their UI movies returning200. IOError remains unresolved; numeric IO/HTTP error counters were added without retaining raw traces.

0.1.18/code19 corrects the0.1.17 user-reported presentation failure: the current homepage was still at login, with a visible960×560 mainiframe but no ready game main; its ready preloader is only1×1. The top official page now presents the existing game/login surface immediately, then focuses the ready main movie when its official ancestry is accessible. A single top-frame owner prevents competing CSS adapters; homepage presentation grants no movie reload or phase telemetry. Node53 tests pass, including login-first presentation and movie/reload fallback. Physical crop/touch/authentication transition remains pending; sound and gifts remain unresolved.

0.1.17/code18 adds an in-app landscape/game-only mode and a dynamic launcher shortcut. Native orientation/chrome changes wait for a ready official movie's presentation acknowledgement; Back restores browsing. The page adapter fits the existing player/frame chain with reversible CSS, without navigation/reload or movie parameter export. Node presentation/lifecycle tests pass; physical crop/touch/rotation and launcher behavior still require acceptance. Existing0.1.16 activity-exbn gift retest remains unanswered; do not mark gifts or official music fixed.


User0.1.15 confirms selectable servers AND entry into the game interface. Native zone6 endpoint7 connected and recorded first send/receive; no player panic/AVM2 error classification observed. Movement, battles and all map interactions are not accepted yet. User reports IOError and gifts not clickable. Three activity/script/*.exbn resources are public200/application/octet-stream without ACAO; two numbered activity SWFs are public404.0.1.16 adds the typed activity-exbn adapter only. Gift functionality, missing404 assets and official audio remain pending.


0.1.14 physical user confirms selectable servers. Native directory endpoint0 connected, first-send and first-receive recorded; final sent139/received216 bytes. No packet bodies were saved. Entering a selected server still fails: missing exact mappings for zone5/zone7:443 were observed.0.1.15 adds a unified numeric zone rule plus lazy exact mappings required by unmodified Ruffle, bounded tozone1..65535. This is a resource limit, not the uint32 protocol's full theoretical range. Actual zone login/map/music remain pending.


0.1.14/code15 replaces the failed0.1.13 iframe delegation with a scoped socket owner: only the two exact configured local capability URLs can use an accessible official homepage WebSocket constructor. Other URLs keep native frame behavior. A capture listener copies foreign ArrayBuffer bytes into the game realm for gloo-net. Physical isolated local echo probe confirms foreign-before/local-after/identical-bytes; its USB reverse and debug forward were removed, and it sent no game/auth data. Actual directory/list/map remain pending.0.1.13 did NOT pass physical selection: allow attributes were present, but child permission stayed denied and WS failed before native socket-open; that script is removed.


Historical0.1.13/code14 attempted to fix the cross-origin-frame loopback permission gap (physical retest failed): exact official recipient origins in iframe allow, existing explicit site policy preserved, and native LOCAL_DEVICE_ACCESS only for official homepage/game scopes. LOCAL_NETWORK_ACCESS remains ungranted.0.1.12 physical file logs show dir WS attempt1/error1/close2 and no native socket-open; game loopback permission denied versus top-page prompt. The configured port is current/listening and responds to a deliberately invalid-capability local handshake. Directory TCP/list/map outcomes after the permission fix remain pending.

0.1.12/code13 adds bounded app-private Debug JSONL logs, enum/number-only native and game-phase telemetry, exact local bridge WebSocket lifecycle counts, and TCP connect/error/first-transfer/close totals. No permission, proxy or destination scope was widened. Audio fixture now waits for cold player readiness and verifies a nonzero local mixer buffer (not just metadata), retaining only a numeric flag. Node35/JVM11/lint/both APK build and package checks pass; physical delivery/retest status is recorded in handoff.md.

User0.1.11 retest: browser tone audible; an initial Flash-not-loaded report was followed by successful Flash audibility after another click. Read-only fixture confirms readyState2/metadata/playing/no panic. Official game main traceAttached1/traceMessages16/configsLoaded1/loginInitialized1/directoryRequests3/traceErrors0; native dialog shows bridge-ready and game-frame-ready, without a TCP success/failure event in the retained log. No server list yet; requests counted in ActionScript are not proof of bytes sent. Physical website music, list/map and refresh behavior remain unverified.

0.1.11/code12 replaces toolbar page reload with a scoped native→isolated-content port calling the ready official main movie's public Ruffle reload() API. No top-document reload fallback or authentication URL replay. A separate local audio window tests WebAudio and an original half-second Flash PCM tone; requesting playback does not prove audibility. Fixed bootstrap trace milestone counters supplement warn-level diagnostics without storing raw movie traces. Physical refresh/session/server/audio acceptance remains pending. Final APK installed in place on Meizu21 (Success, version0.1.11/code12 confirmed); application/browser data retained.

0.1.10 latest user retest: connection dialog no longer appears, but no selectable server list; silence remains uncertain (user cannot distinguish homepage silence). Read-only snapshot shows all four tracked AudioContexts running, player volume1, no visible unmute overlay, Android media stream unmuted/speaker route. AutoExec/Login plugin HTTP200 now observed. The sole missing Socket mapping is a private IPv4:9000; public main SWF analysis associates this with SocketLogger, so it is not evidence that dir:443 failed. No private target was allowed. Actual audio samples, directory request/reply and map entry remain unverified.

0.1.10/code11 adds scoped, gesture-driven AudioContext recovery and an app-local binary WebSocket→TCP bridge for the two public Global.xml directory/stat endpoints only. Node25/JVM8/lint/app+test APK builds and signature/full-upstream asset verification pass. Local API37.0/x86_64 fixture tests all pass (Flash callback/popup/shared cookie, seed, process-restart cookie), including native/extension initialization. Initial initialization failures were fixed with JSON-text replies and bounded retry. Actual audible output and official directory/server selection remain pending; unknown numbered zones are not mapped, so map entry is not established. See handoff.md for delivery evidence and networking.md for scope.

0.1.10 is installed in place on Meizu21: adb returnedSuccess and package query confirmsversion0.1.10/code11. Existing app/browser data retained; no developer-operated phone page navigation/login/touch or screenshots. User retest remains pending.

0.1.9 physical retest (2026-10-18): user confirms silence/unmute-overlay failure and reports a server connection failure dialog. Homepage preloadlist.xml/ver.config now both return200; game bootstrap/config/base libraries/Effect remain200. Audio-policy warnings still occur. Main player's logLevel=error and socketProxy=[] expose a diagnostic blind spot: pinned Ruffle0.7.1 reports a missing Socket bridge at warn level, so zero collected Socket signals do not exclude this failure. Actual attempted Socket target and the effect of the user's network proxy remain unknown. No new APK or network/settings changes; see handoff.md and networking.md.

0.1.9 work: actual0.1.8 confirms autoplay option and Effect/bootstrap HTTP200, but user still reports silence and no server selection. Browser audio-policy warnings and separate outer-homepage bootstrap CORS failures are observed. Scoped native autoplay permission handling, homepage config pairs and bounded child-frame engine diagnostics added; audio/permission-callback/Socket outcomes await user validation. Never classify Python's protocol implementation as proof of our runtime failure. Details innetworking.md and handoff.md.

0.1.9/code10 delivery: Node18/JVM6 tests, lint, app/test APK builds pass locally. Final APK signature and complete upstream Ruffle assets verified, installed in place on Meizu21 (Success/version confirmed). No phone webpage operation performed; real audible output, server list and game gates remain pending. Cloud checks were not used as an installation prerequisite.

Latest0.1.8/code9: scoped Ruffle autoplay preference added; Node15/JVM4/lint/bothAPK builds and package signature/Ruffle checks passed locally, installed in place on Meizu21/version confirmed. Startup overlay removal and real plugin/server/map outcomes await user testing. Full-refresh login behavior is explained by observed official entry/logout code but remains unmodified; no persistent-login guarantee. Future auxiliary reference is recorded only in references.md.

Latest0.1.7/code8: public version inventory extends typed directory rules for plugins/activity/apps/video. Node12/JVM4/lint/bothAPK builds and APK signature/Ruffle checks passed locally; installed in place on Meizu21 and version confirmed. Effect plugin/selection/map retest pending.0.1.6 real-browser evidence now verifies Global.xml/config/base libraries200, followed by Effect CORS failure. User also reports full refresh returns login and confirms a Ruffle startup overlay; official session validity and overlay removal remain under investigation.

Latest0.1.6/code7: shared static-resource wrapper replaces per-file rules, bounded by public Global.xml roots and typed responses. Local Node11/JVM4/lint/bothAPK builds, signature and full Ruffle asset checks passed. In-place Meizu install returnedSuccess and version confirmed; new real-browser bootstrap/resource outcomes await user operation.0.1.5 ver.config HTTP200 is verified; valid login recovery, server/map/battle gates remain unknown. User requests avoiding repeated QR attempts; normal profile retained without exporting auth secrets.

Application brand is now 时光匣 (0.1.5/code6), with original vector/adaptive/themed launcher artwork. Package ID and browser/session/game behavior remain unchanged. Branding changes do not pass any game compatibility gate; see branding.md for source assets and remaining name/license review.

0.1.5 local lint/APK build, signature and full Ruffle asset checks passed. aapt confirms label/icon resources and version; Meizu in-place installation returnedSuccess and version was confirmed. User visual check remains pending, no phone screenshots or automated game interaction performed.

Build and fixture results must come from the matching GitHub commit/run, not from the existence of this source code. Current live results: [Actions](https://github.com/coderleexl/roco-app/actions/workflows/android.yml).

| Gate | Status / evidence needed |
|---|---|
| GitHub APK build / lint / unit tests | Passed: commit ba84be2, run39091368510; complete packaged extension verified byte-for-byte |
| Ruffle installed and original fixture executes ActionScript | Passed: run39091368510, fixed local fixture requests legacy webgl; default wgpu remains unsupported on this emulator |
| Associated popup opener, shared cookie and close callback | Passed: run39091368510, includes opener focus selecting main while child remains alive |
| Fixture cookie survives process restart | Passed: run39091368510, separate seed/check instrumentation processes without reseeding |
| Complete official game page | Partial: user enters game; activities and battle labels still fail |
| User authenticates and game receives valid login | Observed session reaches game through user-operated official login; recovery remains unknown |
| Server list and selection | Passed user selection in0.1.14 and entry in0.1.15; directory/zone bidirectional transfer recorded |
| Map, character, resources | Partial: game entry confirmed; some static files404 and activities still fail |
| Movement, interface and one basic battle | Failed battle acceptance: user reaches skills and can click, but text is blank; movement/full battle not accepted |
| 15-minute stability | Not verified |
| Official session recovery / re-login after restart | Not verified; fixture cookies do not prove game authentication |

Version0.1.1 introduces compatibility/public-swf.js, restricted to the evidenced public root SWF response. Local build/tests and package checks passed; authorized in-place installation on Meizu21 returned Success and package inspection confirmed version0.1.1/code2. Website retest awaits user opening/refreshing the app. Per user instruction, cloud checks are no longer an installation prerequisite during local debugging. Ruffle's complete upstream Firefox extension is used; packaged APIs and runtime behavior are validated by installation and Flash smoke tests, not assumed from Firefox support.

## Emulator default-renderer failure

Run39090025900 / commit9aeb81d: original one-frame FSCommand SWF on API35 x86_64 SwiftShader reaches Ruffle/wgpu30.0.1 pipeline creation and panics: `Vertex shader active uniforms exceed GL_MAX_VERTEX_UNIFORM_VECTORS (256)`. Wasm stack reaches `wgpu::Device::create_render_pipeline` and `ruffle_render_wgpu::pipelines::create_shape_pipeline`, before game/login logic. Reproduce with Debug self-test at commit9aeb81d, original extension0.7.1 and default renderer.

Bounded workaround: only the fixed local self-test sets `preferredRenderer: webgl`, using the upstream supported legacy WebGL backend. No renderer is forced on official game or authentication pages. This tests Flash execution and browser/window/session plumbing; it does not prove default wgpu compatibility on emulator or Meizu hardware. Legacy WebGL supports fewer rendering features. See [upstream rendering options](https://ruffle.rs/js-docs/master/enums/Config.RenderBackend.html). Upstream engine/shader repair and physical-device confirmation remain separate decisions; no engine binary was patched.

Verified run: [Actions39090465122](https://github.com/coderleexl/roco-app/actions/runs/39090465122), source ec114ef. These results do not pass any official-game acceptance gate.

2026-10-18 latest verification: ba84be2 / run39091368510 build and all three smoke methods passed; local Windows build and signature/asset checks passed. Main APK installed successfully on Meizu21 with user approval. Actual website, renderer, authentication and game gates on that phone remain unverified pending user operation. See handoff.md.

Real Meizu0.1.0 error is now reproduced and classified as the public root movie CORS failure (HTTP200 missing ACAO), with flashready0 and no game metadata. See reproduction.md and architecture.md for evidence and the exact0.1.1 exception boundary. Node adapter/privacy tests5 pass; local JVM/lint/APK build passes; CI and physical-device retest pending.

0.1.1 actual follow-up: QR interaction is possible, but user reports incomplete homepage animation and the same Flash error after scanning. Read-only evidence confirms `/preloader.swf` on the homepage and `/main.swf` in the official web2 frame are independently CORS-blocked. This is not proof of successful game login.0.1.2 adds those exact public assets with separate source-origin constraints; no game acceptance gate is passed by this source change alone.

0.1.2/code3 is now installed in place on Meizu21: adb returnedSuccess and package inspection confirmed the version. User will verify homepage and post-scan behavior; those gates remain pending. Future project APK upgrades are authorized without repeated permission prompts; device settings/root/data clearing remain outside that authorization.

Latest0.1.3/code4: Node7 tests, JVM4, lint and both APK builds passed locally; signature and official Ruffle assets verified. Installed on Meizu21 in place, Success/version confirmed. Previous0.1.2 now demonstrably executes preloader/main; ver.config adaptation and official session restoration still require user testing. No server/map/battle gate has passed.

0.1.3 homepage visual failure: user sees black background and Start button. Root player executes, but dynamic animation fragment ROCO-Z8_Ceil_3.swf has explicit missingACAO/HTTP200 PageError.0.1.4 adds only that exact homepage dependency. This snapshot contains no game main frame, so ver.config fix remains unverified; no renderer or game login success is inferred.

0.1.4/code5 local Node8/JVM4/lint/bothAPK builds passed; signature and upstream Ruffle assets verified. Meizu in-place installation returnedSuccess, version confirmed; homepage visual recovery awaits user refresh. No new game acceptance gate passed.
