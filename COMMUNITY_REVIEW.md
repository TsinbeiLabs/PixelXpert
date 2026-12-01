# 社区模块跟进评估（2026-11-13）

## 状态栏收尾与交接（2026-11-30）

本节为最新代码状态；下方 11 月 28 日及 11 月 13 日表格保留当时评估，不作为当前欠账。

最终增量 `:app:assembleDebug :app:assembleRelease` 成功（2 分 51 秒），覆盖本节全部
运行代码，包含 Release R8、vital lint 和配置缓存复用。Debug APK 为 36,831,298 字节，
Release APK 为 10,899,764 字节；两者均核对包含 Duo、胶囊、圆底、拨号器来源 NOTICE
和 GPL 文本。两种变体生成模块清单的目标包注册正确，中英文 9 个 Duo 辅助说明资源
全部存在、XML 有效，`git diff --check` 通过。Release 使用临时验证签名；没有安装、
提交或发布，设备行为仍待清单验收。

- Duo 的 `List<View>`/启动可见性快照改成 `Map<View, Integer>`，记录启用期间系统
  每次 `setVisibility` 请求，实际展示保持 GONE。模块自身首次隐藏在加入记录前完成；
  关闭时先移出记录再恢复，避免把自己的 GONE 当作系统意图，也不会恢复过期快照。
- 胶囊改为横向 start-side 容器最后一个子项；原生时钟、ongoing chip、通知先测量，
  胶囊在传入剩余宽度内测量，整体上限 166dp。音乐项参与负剩余空间收缩并省略。
  未新增宽度设置，也没有主动重新测量/搬动系统图标。非横向宿主不安装。
  已对照 AOSP [status_bar.xml](https://github.com/aosp-mirror/platform_frameworks_base/blob/main/packages/SystemUI/res/layout/status_bar.xml)
  确认宿主为横向 LinearLayout，原生时钟、ongoing chip、notification_icon_area
  按此顺序位于胶囊之前；设备布局及多行改造后的实际空间分配仍需清单验收。
- heads-up 不再靠 `onEntryAdded/onEntryRemoved/showNotification/unpinAll` 方法列表
  猜测状态变化，改为注册原生 `OnHeadsUpChangedListener`。原生接口涵盖 pinned mode、
  pin、unpin 和 heads-up 状态；解绑/关闭时移除监听。无法订阅时胶囊保持隐藏。
  接口包名及 addListener/removeListener/hasPinnedHeadsUp 来自 AOSP 源码核对：
  [OnHeadsUpChangedListener.java](https://github.com/aosp-mirror/platform_frameworks_base/blob/main/packages/SystemUI/src/com/android/systemui/statusbar/notification/headsup/OnHeadsUpChangedListener.java)、
  [HeadsUpManager.kt](https://github.com/aosp-mirror/platform_frameworks_base/blob/main/packages/SystemUI/src/com/android/systemui/statusbar/notification/headsup/HeadsUpManager.kt)。
  这是源码证据，仍需核对设备构建。
- Duo 用 Android ValueAnimator 提供 220ms 数值过渡；只在同一数据源数值变化时启动，
  电量/下载切换直接更新，隐藏/解绑取消，系统关闭动画时直接更新。不引入 Rive 依赖、
  帧轮询线程或造型参数。新增中英文电量/充电/省电/SIM/Wi-Fi/下载辅助功能说明，
  说明相同时不重复设置。
- 原生颜色注册的同步初始回调失败时撤销已插入的 receiver；媒体/订阅释放中单个失败
  不阻断其他回调清理。没有重复引入另一套颜色源或通知解析器。
- 已检查默认日期排序与 RememberDocumentsUISort：前者只修改 setDefaultDimension，
  后者在 sortCursor 读取用户选择和保存的全局/目录偏好，不是重复执行同一个 hook。
  组合预期为保存偏好优先，否则使用日期默认；设备清单列出两开关同时启用的验证。

本轮 structural-fix 扫描：
```
rg -n 'originalVisibility|replaced|setVisibility|onEntryAdded|onEntryRemoved|OnHeadsUpChangedListener|onMeasure' app/src/main/java/com/tsinbei/pixelxpert/xposed/modpacks/systemui/DuoStatusBar.java app/src/main/java/com/tsinbei/pixelxpert/xposed/modpacks/systemui/StatusbarChips.java
rg -n 'new Thread|new Timer|registerReceiver\(|register.*Callback\(|add.*Listener\(' app/src/main/java/com/tsinbei/pixelxpert/xposed/modpacks
```
旧 originalVisibility 已消失，Duo 唯一一份恢复记录同时接收运行期间请求；胶囊中原生
setVisibility 命中均用于本模块子视图，未保存或覆盖其系统状态。全 SystemUI 的其余
setVisibility 调用没有被本轮改写，未宣称全部完成恢复机制审查。

热重载扫描在 96 个模块文件中得到 77 处匹配，分布于 30 个文件；这是语法入口计数，
不是资源实例或缺陷计数。XposedModPack 尚无退出/恢复协议，XPLauncher、AdbWifiPortPin、
DepthWallpaper、IconPacks、PhoneWindowManager 等持有长寿命线程/回调。完整热重载
仍未实现，本轮不把返回 false 改成 true，不添加只有新模块实现的空生命周期接口。
它需要独立迁移及跨 classloader 的运行验证，不能靠本次构建交付宣称可用。

可独立交付的本轮源码修正已落实；完整热重载、上游 Duo 全部造型，以及防摇一摇/
弹幕/来电规则/边缘禁触仍未实现。后四项缺少本地运行目标和影响范围证据，不在没有
设备验证的前提下新增 framework 输入/传感器/通话拦截。源码与实机任务的分界及逐项
验收见 [COMMUNITY_DEVICE_CHECKLIST.md](COMMUNITY_DEVICE_CHECKLIST.md)。

## 2026-11-30 继续落实

锁屏手势和音乐/通知进度胶囊已加入代码，尚未实机验收。正式 Release 签名配置
缺失，R8 验证采用临时测试签名，不发布也不安装到连接设备。

本日上一轮 `:app:assembleDebug :app:assembleRelease` 已成功，包含 R8、Release lint
及配置缓存写入；修正了签名检查任务闭包捕获 Gradle 脚本对象的问题。生成的 Debug/
Release 模块清单含 Duo、StatusbarChips、DocumentsSort，Release APK 内含社区来源
NOTICE 与 GPL 文本。
圆底与拨号器最终代码的 `:app:assembleDebug :app:assembleRelease` 已成功（3 分 2 秒），
包含 R8、Release vital lint，配置缓存复用成功；`git diff --check` 通过。生成模块
清单中 KeyguardShortcutBackground 对应 SystemUI，DialerFeedback 对应 Google 电话。
Debug APK 为 36,826,218 字节，Release APK 为 10,894,692 字节；两者均包含新增圆底/
拨号器来源 NOTICE 及 GPL 文本。Release 使用临时验证签名，未安装、未发布，正式
签名和实机交互验收仍未完成。

### 快捷按钮圆底与电话反馈

问题类别：展示层直接覆盖系统状态数据，且以整个组合函数作为绘制范围，丢失了
激活、选择和颜色恢复信息。规则：保留系统的 Drawable/tint 状态，只根据实际按钮
模型决定本次展示；范围必须绑定到目标绘制内容，不能由外围组合函数推测。

最小方案是把旧透明实现整体替换为独立 `KeyguardShortcutBackground` 模块：View
路径保留完整 DrawableWrapper 转发，只在未激活且未选中时跳过圆底；图标使用可恢复
ColorFilter。Compose 只定位携带 Painter 的 Function3 lambda，从其 State 中识别
KeyguardQuickAffordanceViewModel，未知或不唯一的目标保留原生显示。ThreadLocal
在 finally 恢复，避免异常或嵌套组合污染后续绘制。偏好变化通过主线程更新 View 和
Compose State，不新增开关。系统能读取的状态由系统判定；全局清透明色无法保留
交互状态，因此不能用更短的无状态拦截替代。未引入上游热重载及 Samsung 绘制适配。

拨号器反馈采用已有 DexKit 依赖扫描 `exception thrown when producing chip`，只删
除枚举 `TRANSCRIPT_AUDIO_FEEDBACK` 对应项目，只拦截 `phone_feedback` 频道。
默认关闭，启用时才扫描；未知列表类型保留原模型。新增一个用户偏好用于选择隐藏
反馈，不增加扫描参数、缓存体系或应用版本配置。通话控件不按文字或列表位置猜测。

可复现扫描：
```
rg -n 'KeyguardBottomButtonsTransparent|isRenderingShortcut|background.getCurrent\(\).mutate|mDrawable.setTint\(TRANSPARENT\)' app/src/main
rg -n 'TRANSCRIPT_AUDIO_FEEDBACK|phone_feedback|DialerHideFeedback' app/src/main
```
圆底旧命中均位于 KeyguardMods，已整体替换；原偏好入口保留，新模块读取同一键。
拨号器新键的 XML、资源和运行时读取完整，未与通话录音开关合并。逐行审查范围为
新圆底模块、原圆底实现、拨号器模块和解析器；其他 KeyguardMods 功能未完整重审。
圆底部分删除旧实现 261 行、新增模块 219 行，净减 42 行；拨号器运行代码新增 106 行，
用于目标解析、反馈类型过滤和开关链，复用已有 DexKit，不新增依赖。新增反射字段/方法
辅助函数只处理该模块内部目标，不扩展为通用解析框架。颜色记录用于恢复本模块持有的
过滤色，弱引用注册表还负责在背景替换时释放旧颜色，避免将派生色当作系统原色。
本轮重读了 DuoStatusBar、StatusbarChips、StatusbarTint 和 ScreenGestures；没有新增
实机证据。按 e2e-first-testing，把真正的 SystemUI/电话入口验证留在上述设备清单，
不把伪造模型或构建成功计作端到端验收。

设备验收补充：快捷按钮闲置/激活/选中/长按、动态壁纸、开关恢复、View/Compose
路径、旋转与 SystemUI 重启；电话反馈有/无时的列表、多个列表/不可变列表、来电/
通话中/挂断控件和通知不受影响，关闭恢复，应用更新后重新解析。尚无这些实机证据。

### 手势与生命周期

旧实现的问题类别是同一触摸会话有多套识别器和缓存状态；规则是一个实际事件序列
只能由一个处理入口拥有，状态从当前系统对象读取，结束事件统一释放其副作用。
最小改动为复用 Android GestureDetector/Handler，在实际活动视图树最外层根处理：
Scene 和传统根类可能同时存在，不能以“类存在”推断当前管线。

- 结构：去掉延迟 5 秒安装子级 hook、最近单击时间冒充双击及手电轮询线程。
- 使用负担：手势复用现有开关；音乐和通知进度各一个可选开关，不新增位置/字体/颜色参数。
- 可推导信息：根视图归属、锁屏/dozing 状态、曲目与任务进度均从系统读取。
- 复杂度：标准 GestureDetector 和主线程回调代替自制定时器/后台线程；StatusbarTint
  由 Duo 与两种胶囊共用，用原生 DarkReceiver 处理实际视图区域和释放。
- 泛化：判定真实双击及会话事件，不按点击间隔之外的“最近单击”缓存猜动作。

双击第二次按住 500ms 开手电；移动越界、多指、抬手、取消、解锁、进入 bouncer、
窗口解绑或偏好变化均取消保持并释放本会话开启的手电。已有手电不由本会话关闭。
熄屏与手电会话接管时将副本 ACTION_CANCEL 送入原生管线，不修改调用方 MotionEvent。
AOD 单击/拾起与双击唤醒保留原生 requestPulse 距离检查和双击误触检查；单击延迟
使用主线程 Handler，避免 MotionEvent/x-y 重载重复排队。

### 胶囊

`StatusbarChips.java` 将音乐和进度放在同一个有最大宽度的左侧容器，不替换原生
ongoing chip 或通知图标。音乐监听 active sessions、metadata、playback state 和销毁；
暂停或缺少标题时隐藏。进度从 SystemUI NotificationListener 当前快照读取，保持当前
任务身份；任务完成/取消后选择另一个未完成任务。仅显示有确定百分比的通知，下载、
上传、安装均可能命中，因此命名为“通知进度”，不是下载速度。两者只显示、不接管点击。
锁屏或置顶 heads-up 时隐藏。开关关闭和窗口解绑会释放 MediaController 回调和颜色监听；
通知 hook 保留，但关闭时不读取通知快照。没有复制应用版本扫描、原图标隐藏或动画线程。

Duo 补充真实 SIM 槽位辅助说明、订阅列表副本排序、最多两卡监听、PHDP 开关重新查询，
并修正旧窗口解绑回调可能清理新窗口的问题。颜色独立订阅原生区域分发，不再借其他图标。

### 扫描和审查范围

可复现扫描：
```
rg -n 'PulsingWakeupGestureHandler|mLastKGSingleTap|new Timer|turnedByTTT' app/src/main/java
rg -n 'PinOngoingNotifications|pin_ongoing_notifications|DisableOngoingNotifDismiss' app/src/main
```
手势旧字段/线程入口已移除；剩下 Timer 命中为 StringFormatter 文本更新与 StatusbarMods
配置变化后的电池条刷新，不是触摸会话，未在本轮扩大改动。重复 ongoing 开关及其 hook/
文案均移除，只保留既有 `DisableOngoingNotifDismiss`。11 月 28 日关于新增该能力的记录
由本节更正，它本来就已经存在。

本轮逐行审查 ScreenGestures、StatusbarChips、StatusbarTint、DuoStatusBar 与通知开关链。
上一轮其他 Next 移植不在本轮完整重审范围，不能由本轮编译结果推断运行验证。

新增设备验收：
1. 单击不熄屏；真实双击熄屏；双击第二次保持开手电，移动/多指/取消/抬手/解锁/开 bouncer
   及时关闭；手电本来开启时不会被接管关闭。Scene、传统和嵌套视图路径都不能重复识别。
2. AOD 开/关下的单击显示、双击唤醒、拾起显示及距离/误触检查，偏好切换不遗留待执行 pulse。
3. 播放、暂停、切歌、媒体应用退出；多个进度任务、完成/取消/替换、无确定百分比任务，
   以及胶囊开关切换、SystemUI 重启和锁屏/heads-up 隐藏恢复。
4. 左/中/右时钟、多行通知、Duo 同开、深浅区域壁纸、旋转及窄屏布局；不遮挡原生图标，
   回调不重复、关闭后视图与监听退出。

剩余：完整热重载状态交接、Duo 完整动画/可选造型、正式签名及实机验收。拨号器反馈
与快捷圆底已有源码适配，版本目标仍需设备确认。Discover/XMorph 仍建议独立安装，
不列为移植欠账。

## 2026-11-28 跟进（本轮尚需实机验收）

本轮 `:app:assembleDebug` 和 `git diff --check` 已通过；仅有换行转换提示。
当时未运行实机验收或 release/R8 构建；11 月 30 日已完成后者（测试签名），仍不能
以编译证明 hook 目标在设备上存在。

Next 基准更新至 `2065303b`，稳定版 `v6.1.6`。本轮代码加入截图 capture
模型、Framework 来电振动注册、Scene 下拉事件交接、电源键多击、平放熄屏、
AOD 通知数量、Compose 时钟/ongoing chip 分离、音量磁贴长按和任务栏适配。
这些是代码移植状态，不代表已在设备上验证。热重载改为拒绝；完整状态交接仍未实现。

| 候选 | 本轮处理 |
| --- | --- |
| Duo Status Bar | 实现简化 Java Canvas 圆环、最多两卡状态、Wi-Fi、电池及监听释放；仅支持可识别图标簇，替换时也隐藏簇内其他系统图标。没有移植 Rive、完整动画或 iOS 模式 |
| PHDP | 接入同 SystemUI 包内的进度广播，需单独安装上游；仅使用 active/progress，不复制下载跟踪、渐变与速度显示；整机流量不能称为单任务下载速度 |
| PixelInjector ongoing 固定、文件默认日期排序 | 已加入默认关闭的开关；Google DocumentsUI 需启用作用域 |
| PixelInjector 拨号器 chip、锁屏快捷圆底 | 已读实现，未移植；前者需应用版本解析，后者必须保留激活/选择反馈，不可全局隐藏背景 |
| 音乐/下载/状态栏 chip | 已初审，尚未实施；须进一步确定状态源、点击行为及与原生 ongoing chip 的布局关系 |
| Discover Feed Filter、XMorph Clock | 本轮建议独立安装，不将应用扫描及完整编辑器并入 |
| Next 锁屏/AOD 手势统一 | 仍未迁移，保留原有入口；需统一 Scene 与传统触摸状态源后验收 |

固定来源与改动见 `app/src/main/resources/META-INF/licenses/Community-NOTICE.txt`。

本轮设备验收：
1. Duo 启停、重启 SystemUI、屏幕旋转、单双卡/eSIM 切换、无服务、飞行模式、Wi-Fi 无互联网、充电与省电模式；检查原图标恢复和监听不重复。
2. 左/中/右时钟及多行通知分别与 Duo、原生 ongoing chip 共存；检查深浅壁纸图标颜色、刘海裁剪与辅助功能。
3. PHDP 在相同 SystemUI 作用域启用 Duo 集成，验证下载开始/完成/失败/取消及关闭集成后的电池恢复。
4. AOD 图标数量设为零和正数；检查 overflow 与普通通知栏互不影响。
5. 平放等待、拿起/触摸重新计时、唤醒锁阻止熄屏；电源单击/双击/长按与相机手势。
6. 音量磁贴单击/长按/次级点击，任务栏强制开/关/默认，ongoing 通知保护关闭恢复，以及文件选择器默认日期排序。

以下是 11 月 13 日的历史评估，其构建结论不覆盖本轮改动。

本次基于源码审查；`:app:assembleDebug` 和 `git diff --check` 已通过，设备运行效果需实机验证。

## PixelXpert-Next

审查基准：[main / 58bc420f](https://github.com/anirudhgupta109/PixelXpert-Next/commit/58bc420f)。本地之前跟进到的远端 main 为 `0b35d731`，两者之间有三项实质更新，另有合并、版本和发布流水线提交。

| 更新 | 本地情况 | 结论 |
| --- | --- | --- |
| [`e1c9a403`](https://github.com/anirudhgupta109/PixelXpert-Next/commit/e1c9a403)：Compose 右侧时钟 | `StatusbarMods.placeClock()` 仍将时钟放进旧 `system_icons`；Compose 管线可将该容器设为 GONE | 本次跟进：按当前视图树选择右侧容器，设置右侧时钟尺寸及垂直居中；网速视图也直接解析右侧容器 |
| [`12e48893`](https://github.com/anirudhgupta109/PixelXpert-Next/commit/12e48893)：锁屏手势与 ambient tap | `ScreenGestures` 仍依赖延迟 5 秒解析 `mPulsingWakeupGestureHandler`，Scene 分支也读取缓存的 `isDozing` | 高优先级后续迁移；统一传统/Scene 触摸入口、直接监听 PulsingGestureListener、动态读取 dozing 状态，需要验证 AOD 开关、单双击、长按手电与 QS/bouncer 阻断 |
| [`2b68367a`](https://github.com/anirudhgupta109/PixelXpert-Next/commit/2b68367a)：热重载与设置实时应用 | `XPLauncher` 接受热重载，但只释放旧 hook；未提供 Next 的 modpack 状态保存/恢复与后台线程退休机制 | 高优先级架构工作；不能只复制单个 modpack 的恢复函数。需要先处理 hook、线程、监听器与既有 framework view 的归属，再迁移各功能 |

Next 的时钟使用组合容器，本地移动原生 ComposeView；本次保留本地的左侧/居中尺寸规则及原生时钟可见性控制，没有直接套用 Next 的全部时钟实现。Next 的版本号与发布元数据不适合覆盖本地发行渠道。

## NativeComplements

审查基准：[main / 9e8f16e3](https://github.com/AIXINJUELUOAI/NativeComplements/commit/9e8f16e3)，源码版本 `0.9.19-signal-test1`。许可证为 Apache-2.0，可与本项目 GPLv3 组合；实际复制代码或资源时仍须保留源版权、许可证及相关 NOTICE，README 致谢不能替代这些义务。

以下推荐建立在 README、NOTICE 与指定实现审查上，不是对整个小窗引擎的运行验收。

| 内容 | 价值与建议 |
| --- | --- |
| 状态栏内容垂直偏移 | **优先候选**。`StatusBarOffset` 平移 `status_bar_contents` / 锁屏状态栏，与我们调整状态栏高度、左右 padding 的能力互补。可并入现有状态栏设置，复用本地偏好系统；需验证裁剪、刘海与点击坐标，避免再引入其 Provider/广播配置栈 |
| 原生旋转建议呈现 | **值得借鉴**。`RotationSuggestion` / Launcher 桥接保留系统建议方向和原生点击动作，自定义显示。与我们强制旋转的 `ScreenRotation` 是不同能力。其当前方向校验还应结合 proposal 过期/撤销身份检查，不能只凭方向相等接受旧点击 |
| 小窗任务判定与交互 | **研究价值高，整体移植成本高**。本地已有 AOSP freeform 启动手势；它额外提供 mini、贴边、IME 避让与任务切换。`c8eec766` 的“跳过当前小窗任务寻找真正全屏前台”值得在增加通知小窗时采用。完整引擎涉及 framework/SystemUI/Launcher 的 task、SurfaceControl 和 Binder 协作，需要单独设计及实机验收 |
| 按应用防摇一摇 | **功能候选，但不直接复制当前后端**。已读 `MotionPolicy`、`MotionAccess`、`SensorCommand`：以 UID 为隔离单位，经 SensorService `set-uid-state ... idle --user 0` 限制，然后 `reset-uid-state` 恢复。这是 UID 传感器策略，不是仅阻止加速度传感器；共享 UID 会合并规则，且写死 user 0。若引入必须明确实际影响范围，支持用户/工作资料及限制恢复 |
| Stacked Compose 双卡信号模型 | **兼容性研究可取**。`StackedSignalDisplay` 按真实 subscription ID 关联两卡，复制呈现模型而不修改共享原模型，保留感叹号和 carrier-change 状态。这种方法适合未来组合信号图标适配；固定阈值重映射格数不改善射频，不推荐默认采用 |
| 图标适配 | 本地已有算法单色图标和自定义 themed icon 颜色；逐应用资源覆盖、导入包和缓存刷新有增量价值，但须另审查导入/缓存完整实现。Perfect Icons 等外部素材不随其仓库提供，不应假设素材授权随 Apache-2.0 一并获得 |
| 横屏双栏 | 本地已有 `LandscapeSplitShade`；若特定 Compose 构建上现有资源 hook 不生效，再针对 `ComposeShadeLayout` 做适配，没有必要增加重复开关 |
| 弹幕通知、来电规则、固定边缘禁触 | 属于新增产品能力，优先级低于现有 A17 稳定性修复。弹幕成功显示后才取消原通知的设计可借鉴；来电拦截需单独验证双卡/重复来电与 Telecom；固定边缘禁触应与返回手势、多指输入一起验收 |

## 后续移植落实

按用户选择，小窗采用“增强现有 AOSP 小窗”范围。本次接入状态栏垂直偏移、原生旋转图标与缩放、通知 freeform 开窗及前台过滤、Stacked Compose 组合/隐藏信号适配，以及分层图标 ZIP/MTZ 导入与逐应用排除。运行代码和资源来源见 APK 随附的 `NativeComplements-NOTICE.txt`；README 已更新为实际移植致谢。

双卡适配保留原始 DualSim 与 subscription ID；旋转保留系统原生按钮生命周期。图标导入支持包名目录下的 `0.png` 背景和 `1.png` 前景（含 MTZ 内层 `icons` ZIP），选择一个主题源进行替换；普通单层图标、目录直接导入和通知小图标不在本次格式内。

### 实机验收

1. 状态栏偏移设为正/负/零；检查锁屏、旋转、刘海区域和点击命中，零值恢复原位。
2. SystemUI 与 Launcher 中分别触发旋转建议；检查简洁图标、缩放、点击、原生超时与撤销，关闭后恢复原生图标。
3. 从后台应用通知打开小窗；当前全屏应用的通知仍保持全屏，已有小窗/PiP 不应被当作全屏前台；验证闹钟、来电、工作资料与全屏通知仍走原生路径。
4. 以桌面手势和通知分别开窗；检查竖屏/横屏边界、系统栏/刘海避让、键盘输入、任务切换和关闭后恢复。
5. 在支持 Stacked Compose 的双卡构建上开启组合信号图标、连接/断开 Wi-Fi、隐藏/恢复 mobile slot；检查原生双卡信号、感叹号与网络切换状态恢复。
6. 导入含多个主题的 ZIP、MTZ 内层包；验证目录选择、彩色/主题图标、逐应用排除、工作资料原生图标、关闭及清空后恢复（含重启桌面），退出导入页及异常包不会发布半成品。

Next 锁屏手势与热重载生命周期仍为独立后续项。
