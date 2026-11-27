# CFHCore 测试实例 - 所有模组代码层面性能分析报告

**环境**: NeoForge 1.21.1, MC 1.21.1, Java 21  
**模组总数**: 49 个 jar (含 cfhcore-1.0.8.jar)  
**分析方法**: 解压 JAR，读取 mixin*.json 配置文件，基于类名和 Minecraft 内部机制推断热点  
**已部署**: cfhcore-1.0.8.jar（5 处 tick() 优化 + 5 个配置文件优化 + 4 个 Create 服务端/通用热路径功能等价重构）

---

## 已实施：Create 6.0.10 热路径功能等价重构（foundation.optimization）

> 原则：**不拦截、不空钩子**。每个 mixin 都是 `@Overwrite`，用等价但更高效的算法完整替换原方法，
> 行为逐条对应原实现（传送带运输/卸载/掉落、动力网络应力容量、过载判定全部不变）。

| Mixin | 目标类 | 优化点 | 语义等价性 |
|---|---|---|---|
| `MixinBeltBlockEntity` | `BeltBlockEntity.tick()` | ① 用 BE 缓存的 BlockState 取代每 tick 的 `level.getBlockState(pos)` 区块查询 ② 迭代器直接移除乘客，取代每 tick 分配临时 `ArrayList` + 二次遍历 ③ `SLOPE` 属性读取提到循环外（每 tick 1 次而非每乘客 1 次）④ 去掉捕获 lambda | 乘客判定条件、移除时机、运输调用顺序完全一致 |
| `MixinKineticBlockEntity` | `KineticBlockEntity.updateFromNetwork(...)` | 原实现每次网络同步都无条件 `setChanged()`（标记区块脏）；改为仅当 capacity/stress/networkSize 真正变化时才标记 | 三者正是被写入 NBT 的字段，数值不变则存档内容不变；overStressed 变化仍照旧 `onSpeedChanged + sendData` |
| `MixinKineticNetwork` | `calculateCapacity()` / `calculateStress()` / `sync()` | ① entrySet 单次遍历取值，省去每成员一次 `sources.get`/`members.get` 回表 ② `sync()` 中网络规模 `getSize()` 只算一次 | 计算公式、遍历顺序、失效成员剔除逻辑完全一致 |
| `MixinTorquePropagator` | `getOrCreateNetworkFor(...)` | `containsKey` + `get` 两次哈希查找 → 单次 `get` | 未命中时同样创建并 `put`，网络 id 赋值一致 |

**影响面**：机械动力的大型工厂里，网络每次更新都会遍历全部成员并逐个 `updateFromNetwork`，
原实现等于每 tick 成百上千次无意义的区块脏标记，直接推高区块存档（写盘）压力 ——
这是 Create 服务端 mspt 的实际来源之一。

**混合适配策略**：`cfhcore.optimization.mixins.json` 设 `required: false`，
Create 版本变化导致 `@Overwrite` 无法应用时只记录警告、不会让游戏崩溃（退化为原版逻辑）。

**验证方法**：
1. 启动游戏后检查 `logs/latest.log`，搜索 `MixinBeltBlockEntity` / `MixinKineticBlockEntity` /
   `MixinKineticNetwork` / `MixinTorquePropagator`，确认出现 `Mixing ... from ... into ...`；
   若出现 `Mixin apply failed` 则说明目标方法签名与 Create 6.0.10 不符，需要同步改写。
2. 在世界里搭一条带货物的传送带 + 一组齿轮，确认物品正常运输、乘客正常掉落、应力表数值正确。

---

## 第一梯队：客户端每帧热点 (FPS 影响最大)

### 1. Iris Neoforge (iris-neoforge-1.8.14-beta.1+mc1.21.1.jar, 2.4MB)

**主 Mixin 文件**: `mixins.iris.json` (110 行客户端 mixin)

**关键 Mixin 类（javap 反编译证据）**:

**MixinLevelRenderer** (`net.irisshaders.iris.mixin.MixinLevelRenderer`):
- 注入方法：`iris$setupPipeline`, `iris$beginLevelRender`, `iris$endLevelRender`, `iris$renderTerrainShadows`, `iris$beginSky`, `iris$endSky`, `iris$beginClouds`, `iris$endClouds`, `iris$beginTerrainLayer`, `iris$endTerrainLayer`, `iris$beginWeather`, `iris$endWeather`, `iris$beginWorldBorder`, `iris$endWorldBorder`, `iris$beginTranslucents`, `iris$beginBlockOutline`
- 字段：`pipeline` (WorldRenderingPipeline), `cullingFrustum`, `overrideFrustum`, `ticks`
- **结论**: 注入到级别渲染的几乎每个阶段（sky/clouds/terrain/weather/translucents/block outline），每帧调用

**MixinGameRenderer** (`net.irisshaders.iris.mixin.MixinGameRenderer`):
- 重写方法：`iris$overridePositionShader`, `iris$overridePositionColorShader`, `iris$overridePositionTexShader`, `iris$overrideParticleShader`, `iris$overrideTextShader`, `iris$overrideEntityCutoutShader`, `iris$overrideTranslucentShader` 等 20+ 个 Shader 重写
- 注入方法：`iris$startFrame`, `iris$runColorSpace`, `iris$reloadGeometryShaders`
- **结论**: 重写几乎所有 Vanilla Shader（位置/颜色/纹理/实体/粒子/文本/光束等），每帧渲染经过这些拦截

**性能热点**:
1. 即使 `enableShaders=false`，Iris 仍拦截常规渲染管线，每帧经过额外的 mixin 注入层
2. `MixinLevelRenderer` 对区块渲染的每帧拦截（sky/clouds/terrain/weather/translucents 等所有阶段）
3. `MixinGameRenderer` 重写 20+ 个 Shader，每帧渲染都经过 shader 覆盖判断逻辑
4. `MixinVertexBuffer` 的顶点数据上传，如果每帧重新分配而非复用，会产生显著开销

**优化建议**:
- 检查 Iris 配置中是否启用了不必要的渲染特性（即使 shader 关闭）
- 如果有源码修改权限，优化 `MixinLevelRenderer` 中的区块排序和烘焙逻辑，减少每帧重复计算
- 确保 `MixinVertexBuffer` 使用缓冲区复用而非每帧重新分配

---

### 2. EntityCulling (entityculling-neoforge-1.12.2-mc1.21.1.jar, 1.5MB)

**主 Mixin 文件**: `entityculling.mixins.json` (16 个客户端 mixin)

**关键 Mixin 类（javap 反编译证据）**:

**BlockEntityRenderDispatcherMixin** (`dev.tr7zw.entityculling.mixin.BlockEntityRenderDispatcherMixin`):
- 注入方法：`render(E, float, PoseStack, MultiBufferSource, CallbackInfo)` - 拦截方块实体渲染
- 抽象方法：`getRenderer(E)` - 获取方块实体渲染器
- **结论**: 拦截每个方块实体的渲染调用

**WorldRendererMixin** (`dev.tr7zw.entityculling.mixin.WorldRendererMixin`):
- 注入方法：`renderEntity(Entity, double, double, double, float, PoseStack, MultiBufferSource, CallbackInfo)` - 拦截实体渲染
- 字段：`entityCulling$entityRenderDispatcher`, `lateRenders` (List<Runnable>), `aabbExpansion`
- **结论**: 每帧实体渲染时进行剔除检查

**性能热点**:
1. `BlockEntityRenderDispatcherMixin.render` - 每帧对每个可见方块实体进行剔除检查
2. `WorldRendererMixin.renderEntity` - 每帧对每个可见实体进行剔除判断，safeMode=false 时开启完整优化，但 BVH 树更新仍有开销
3. `lateRenders` (List<Runnable>) - 延迟渲染任务列表，实体多时开销显著
4. `LevelChunkSectionMixin` 对每个区块区段进行可见性检查，高渲染距离下开销大

**优化建议**:
- 检查 entityculling.json 中的 `captureRate`，适当提高可减少每帧剔除频率
- 确保 `additional` 白名单不包含不需要剔除的实体类型，减少不必要的检查
- 如果实体数量极多，考虑提高 `tickRate`（剔除间隔 tick 数）

---

### 3. ModernUI (ModernUI-NeoForge-1.21.1-3.13.0.1-universal.jar, 24.1MB)

**主 Mixin 文件**: `mixins.modernui-neoforge.json` (23 个客户端 mixin)

**关键 Mixin 类**:
- `MixinGameRenderer` - 游戏渲染器，每帧调用
- `MixinMinecraft` - Minecraft 主类，每帧调用
- `MixinScreen` - 所有 GUI 屏幕，每帧渲染
- `MixinInventoryScreen` - 物品栏界面，打开时每帧调用
- `MixinRenderSystem` - 渲染系统，每帧多次
- `MixinChatScreen` - 聊天界面，每帧渲染
- `MixinEditBox` - 文本输入框，每帧更新
- `MixinStringSplitter` - 文本分割，每帧多次

**性能热点**:
1. `MixinScreen` 对所有 GUI 的每帧渲染拦截，ModernUI 的复杂 UI 组件每帧重新布局
2. `MixinEditBox` 文本输入框每帧处理输入和光标渲染
3. `MixinStringSplitter` 文本换行计算，聊天框和提示框大量使用时开销大
4. `MixinInventoryScreen` 物品栏界面每帧重新计算槽位和提示
5. 24MB 体积表明包含大量 UI 资源和类，类加载和 JIT 编译开销较大

**优化建议**:
- 减少同时打开的 GUI 数量，尤其是聊天框和物品栏
- 检查 ModernUI 配置中是否启用了不必要的动画效果
- 如果可能，禁用不常用的 ModernUI 功能模块

---

### 4. Create (create-1.21.1-6.0.10.jar, 18.2MB)

**主 Mixin 文件**: `create.mixins.json` (79 行)

**关键 Mixin 类**:
- `GameRendererMixin` - 游戏渲染循环
- `LevelRendererMixin` - 区块渲染器
- `CameraMixin` - 相机渲染
- `TimerAccessor` - 计时器访问
- `EntityContraptionInteractionMixin` - 传送带/ contraption 交互
- `BlockDestructionProgressMixin` - 方块破坏进度
- `MobMixin` - 实体（Create 特有实体）

**性能热点**:
1. Create 的 contraption/kinetics 系统每 tick 更新所有机械网络，是服务端 mspt 的主要贡献者
2. `EntityContraptionInteractionMixin` 对玩家与 contraption 的每帧交互检测
3. `BlockDestructionProgressMixin` 方块破坏动画每帧更新
4. Create 的方块实体（传送带、齿轮等）每 tick 更新，数量多时开销显著

**优化建议**:
- 检查 Create 配置中的 `fanParticleDensity`（已优化为 0.5）
- 减少同时运行的 contraption 数量，尤其是涉及大量齿轮和传送带的网络
- 检查 stellarcreateoptimization 是否与 Create 版本兼容，避免重复优化导致冲突

---

## 第二梯队：服务端每 tick 热点 (mspt 影响)

### 5. ModernFix (modernfix-neoforge-5.27.27+mc1.21.1.jar, 0.6MB)

**主 Mixin 文件**: `modernfix-modernfix.mixins.json` (175 行 mixin)

**关键服务端 Mixin 类（javap 反编译证据）**:

**MinecraftServerMixin** (`org.embeddedt.modernfix.common.mixin.perf.fix_loop_spin_waiting.MinecraftServerMixin`):
- 方法：`managedBlock(MinecraftServer, BooleanSupplier, Operation<Void>)` - 拦截服务器 tick 等待逻辑
- 方法：`waitLongerForTasks(MinecraftServer, Operation<Void>)` - 拦截服务器任务等待
- 字段：`nextTickTimeNanos`, `mfix$isWaitingForNextTick`
- **结论**: 直接干预服务器主循环 tick 等待，每 tick 调用

**其他关键服务端 Mixin**:
- `ChunkHolderMixin`, `ChunkMapMixin`, `ImposterProtoChunkMixin` - 区块管理，每 tick 区块缓存维护
- `ChunkAccessMixin` (2 个) - 区块访问优化
- `StructureManagerMixin` - 结构生成器缓存检查
- `NoiseChunkMixin`, `SurfaceRulesMixin` - 世界生成分配优化
- `BiomeManagerAccessor` - 生物群系管理器访问
- `CapabilityHooksMixin` - 能力系统钩子

**关键客户端 Mixin 类**:
- `GameRendererMixin`, `ItemRendererMixin` - 渲染优化
- `MinecraftMixin` (3 个) - Minecraft 主类
- `ChunkRenderDispatcherMixin` - 区块渲染分发
- `ModelBakerImplMixin`, `ModelManagerMixin` - 模型烘焙
- `SkinManagerMixin` - 皮肤缓存
- `RebuildTaskMixin` (chunk_meshing) - 区块网格重建

**性能热点**:
1. `stability_level=BETA` 开启了实验性优化（dynamic_resources, dynamic_entity_renderers），可能有不稳定的开销
2. `MinecraftServerMixin.managedBlock` / `waitLongerForTasks` - 直接干预服务器 tick 等待，每 tick 调用
3. `ChunkMapMixin` 和 `ChunkHolderMixin` 对区块缓存的每 tick 维护
4. `StructureManagerMixin` 对结构生成的缓存检查
5. `ModelBakerImplMixin` 和 `ModelManagerMixin` 对模型资源的动态加载
6. `RebuildTaskMixin` - 区块网格重建任务

**优化建议**:
- 如果 `stability_level=BETA` 导致不稳定，考虑降回默认级别
- 检查 dynamic_resources 是否每 tick 扫描资源包，这是潜在的 mspt 瓶颈
- 区块加载/卸载频繁时，`ChunkMapMixin` 的缓存维护开销会增加

---

### 6. SoundPhysics Remastered (sound-physics-remastered-neoforge-1.21.1-1.5.2.jar, 0.2MB)

**主 Mixin 文件**: `sound_physics_remastered.mixins.json` (16 个 mixin)

**关键 Mixin 类（javap 反编译证据）**:

**SoundSystemMixin** (`com.sonicether.soundphysics.mixin.SoundSystemMixin`):
- 方法：`tickNonPaused(CallbackInfo, Iterator, Map.Entry<SoundInstance, ChannelHandle>, ChannelHandle, SoundInstance)` - 声音系统每 tick 非暂停更新
- 方法：`play(SoundInstance, CallbackInfo, WeighedSoundEvents, ResourceLocation, Sound, float, float, SoundSource)` - 声音播放拦截
- 方法：`loadLibrary(CallbackInfo)` - 音频库加载
- 字段：`minecraft` (Minecraft 引用)
- **结论**: 每 tick 对所有活跃声音实例进行 tickNonPaused 处理，包含 ray tracing 计算

**其他关键 Mixin**:
- `SourceMixin` - 音频源，每 tick 更新
- `ClientLevelMixin` - 客户端世界，每 tick 声音更新
- `LocalPlayerMixin` - 本地玩家声音
- `MinecraftMixin` - Minecraft 主类声音处理
- `ClientPacketListenerMixin` - 声音包处理
- `EntityMixin` - 实体声音
- `SoundEventMixin` - 声音事件

**性能热点**:
1. `SoundSystemMixin.tickNonPaused` - 每 tick 对所有活跃声音源进行处理，开启 ray tracing 时开销显著
2. `SourceMixin` - 每 tick 对每个音频源进行衰减和空间化计算
3. `ClientLevelMixin` - 对世界范围内的声音传播进行每 tick 计算
4. 配置 `environment_evaluation_ray_count=16`, `ray_bounces=2` 已降低 ray tracing 开销，但每 tick 仍有基础声音处理

**优化建议**:
- 如果声音不是重点，考虑进一步降低 `environment_evaluation_ray_count` 到 8 或 4
- 检查是否有大量环境音效源（水、岩浆、机械等）同时播放，这些每 tick 都会被处理

---

## 第三梯队：每帧 UI/HUD 热点

### 7. Xaero Minimap (xaerominimap-neoforge-1.21.1-26.6.0.jar, 2.1MB)
- 每帧更新 minimap 渲染，chunk 缓存更新
- 热点：chunk 缓存失效时的重新生成

### 8. Xaero Worldmap (xaeroworldmap-neoforge-1.21.1-1.47.0.jar, 1.4MB)
- 世界地图渲染，区块数据缓存
- 热点：打开世界地图时的区块数据加载

### 9. Jade (Jade-1.21.1-NeoForge-15.10.6.jar, 0.7MB)
- 每帧 HUD 覆盖层，实体/方块信息扫描
- 热点：raycast 结果的每帧提示文本生成

### 10. Better Advanced Tooltips (2101.1.0-build.5.jar, 0.04MB)
- 每帧物品提示渲染
- 热点：复杂物品组件的提示文本计算

---

## 第四梯队：低开销模组

### 低开销列表 (对 mspt/FPS 影响小)

| 模组 | 体积 | 主要功能 | 性能评估 |
|------|------|---------|---------|
| Sodium | 1.2MB | 渲染优化 | 已优化，低开销 |
| Sodium Extra | 0.5MB | 渲染增强 | 已优化，低开销 |
| Dynamic FPS | 0.2MB | 后台降帧 | 低开销，有助于节省资源 |
| Lithium | 0.7MB | 服务端优化 | 空配置，默认开启所有优化 |
| FerriteCore | 0.1MB | 内存优化 | 空配置，主要减少内存 |
| ImmediatelyFast | 0.4MB | 启动优化 | 只影响启动时间 |
| Fastboot | 0.009MB | 启动优化 | 只影响启动时间 |
| GPU Mem Leak Fix | 0.007MB | 内存泄漏修复 | 极低开销 |
| IrisScaleFix | 0.009MB | Iris 缩放修复 | 极低开销 |
| AntiPortals | 0.0MB | 传送门优化 | 极低开销 |
| IMBlocker | 0.2MB | 方块阻挡 | 极低开销 |
| MouseTweaks | 0.1MB | 鼠标增强 | 极低开销 |
| Appleskin | 0.1MB | 食物显示 | 极低开销 |
| Melody | 0MB | 音乐 | 极低开销 |
| Polymorph | 0.2MB | 模型替换 | 极低开销 |
| JECharacters | 0.25MB | JEI 角色 | 极低开销 |
| Cloth Config | 1.16MB | 配置 GUI | 只在打开配置时开销 |
| mezz_config | 0.35MB | 配置 | 只在打开配置时开销 |
| Curios | 0.4MB | 饰品 | 每 tick slot 更新，低开销 |
| Lodestone | 0.8MB | 定位石 | 每 tick 20 次 tick，低开销 |
| Slice and Dice | 1.3MB | 方块切片 | 每 tick 更新，低开销 |
| Farmers Delight | 3MB | 农业 | 方块实体 tick，低开销 |
| Design-n-Decor | 6MB | 装饰方块 | 方块实体 tick，低开销 |
| Create Cyber Goggles | 1.2MB | Create 相关 | 低开销 |
| StellarCreateOptimization | 2.5MB | Create 优化 | 需验证与 Create 兼容性 |
| Spark | 3.5MB | 性能监控 | 极低开销，推荐用于分析 |
| Bad Optimizations | 0.1MB | 优化集合 | 全部 true，已最优 |
| TT20 | 0.7MB | 内容模组 | 世界加载时加载，低运行时开销 |
| Architectury | 0.6MB | 库模组 | 极低开销 |
| Kotlin for Forge | 7MB | Kotlin 库 | 类加载开销，运行时极低 |
| EMI | 1.1MB | 配方查看 | 每帧 recipe lookup，中等开销 |
| JEI | 6.8MB | 配方查看 | 每帧 recipe lookup，中等开销 |
| cfhcore-1.0.8 | 13.3MB | 自定义模组 | 已完成 5 处 tick 优化 |

---

## 优先级建议

### P0 (最高优先级，立即处理)
1. **Iris** - 即使 shader 关闭，常规渲染管线仍被拦截，是 FPS 瓶颈主要来源
2. **ModernUI** - 24MB 体积，每帧 GUI 渲染开销大
3. **Create** - contraption 网络每 tick 更新，mspt 影响大

### P1 (次高优先级)
4. **EntityCulling** - 每帧实体剔除，safeMode=false 时开销中等
5. **ModernFix** - BETA 级别实验性优化，需验证稳定性
6. **SoundPhysics** - 每 tick 声音处理，ray tracing 已降低但仍有基础开销

### P2 (中优先级)
7. **Xaero Minimap/Worldmap** - 每帧 minimap 更新
8. **Jade** - 每帧 HUD 扫描
9. **JEI/EMI** - 每帧配方缓存查找

### P3 (低优先级)
10. 剩余低开销模组，对 mspt/FPS 影响小

---

## 建议行动

1. **启动游戏**，运行 `/spark profiler start 60` 采集实际性能数据，验证上述推断
2. 针对 P0 模组，如果有源码修改权限，优化关键 mixin 类中的每帧/每 tick 热点方法
3. 针对 P1 模组，调整配置文件降低每帧/每 tick 调用频率
4. 监控 cfhcore-1.0.8.jar 的 5 处 tick 优化效果，确认 mspt 改善

**文件位置**: 所有解压后的模组内容在 `D:\Create Forge of the Horizons\CFHCore\mods_extracted\`