# Changelog

## 0.1.4

### 修正 · 两处与道路无关的既有缺陷

- **林地府邸被埋进山体**：`WoodlandMansionRTG.Start.create` 用
  `getLandscape(...).noise` 生成临时地形来找平地，但这是**放大前**的高度。
  世界里真实地面是 `63 + (h-63)*2.0`，比它高几十格，府邸会整个生成在山体内部。
  已改为在 HighWorld 生效时先 `HighWorldSupport.scaledCopy(noise)`。
- **天光补丁在扩展高度下完全失效**：`EventHandlerCommon.fixLighting(Chunk,int,int)`
  硬编码从 `y=255` 开始扫，而且开头 `if (getBlockState(x,255,z) != AIR) return;`
  —— 山林区块在 255 高度基本都是实心岩层，直接命中 early return，整个函数什么都不做，
  而且永远修不到 256 以上。已改为从 `chunk.getHeightValue(x, z)` 往下扫，
  上界跟 `HighWorldSupport.buildHeight()` 走。

# Changelog

## 0.1.3

### 修正（0.1.2 发布后全量源码复核发现）

- **洞穴可能挖穿山顶**：`HighWorldCaves.carve` 用的是未经钳制的列高度，
  而 `fillExtended` 把 h 钳到了 `maxY-1`。当放大倍数调高、原始高度超过 `max_world_y` 时，
  洞穴的雕刻上界会落到 `maxY-1` —— 正好是表层方块的位置，山顶出现破洞。
  已改为先钳制再计算。
- **天光图被重复计算**：`generateChunk` 里调用了一次，`fillExtended` 结尾又调用一次，
  扩展高度下每区块多跑一整遍 28 段的天光计算。已合并为一次，并把顺序调整为
  「先填充 + 挖洞，再算天光」。
- **枯木长不到高处**：`DecoDeadBush` 的采样范围已扩到 448，但外层门槛还是 `y <= this.maxY`（255），
  256 以上永远不生成。已改为 `decoMaxY()`。
- **花丛多生成 76%**：`DecoFlowersRTG` 的循环补偿被无差别应用，但
  `RealisticBiomeBOPFlowerField` 与 `RealisticBiomeVanillaFlowerForest` 把它设成了
  `GET_HEIGHT_VALUE`（y 取自地形高度，不受采样范围影响）。已改为按 `heightType` 分支。


## 0.1.2

### 新增

- **扩展段洞穴**：256 以上不再是实心山体
  - 新增 `rtg/world/gen/HighWorldCaves.java`，用两条独立三维噪声的零值面相交挖出管状通道
  - 不能复用 RTG 的 `MapGenCaves`：它的 `addTunnel` / `addRoom` 只写 `ChunkPrimer`，够不到 256
  - 2 格粗网格采样 + 三线性插值，每区块约 5000 个噪声点
  - 每列顶部保留 5 层完整地表，不把山面挖穿
  - 雕刻在填石之后、`generateSkylightMap()` 之前
  - 参数：`rtg.highworld.caveWidth`（默认 0.07）/ `caveScaleXZ` / `caveScaleY`

### 变更

- `HighWorldSupport.fillExtended` 签名新增 `long seed` 参数
- `ChunkGeneratorRTG` 调用时传入 `this.rtgWorld.seed()`

### 说明

`caveWidth` 的默认值是按 OpenSimplex 噪声分布推算的（约挖空 2.6%），**未实机校准**。


## 9.1.0-highworld

基于 RTG Plus 公开源码 `ce51d0573a` 改造，把地形推到 256 格以上。

### 新增

- **高度扩展核心** `HighWorldSupport`
  - 地形高度按 `anchor` / `scale` 放大
  - 区块建好后补 256..h 这一段
  - 反射扩容 `Chunk.storageArrays` 到 CaveBiomesAPI 要求的段数
  - 补段后重算天光与高度图
- **装饰全面支持扩展高度**
  - 门槛型（树 / 仙人掌 / 农作物 / 倒木 / 灌木）：放开 Y 上限
  - 采样型（草 / 花 / 蘑菇 / 南瓜 / 芦苇 / 蛛网 / 巨石 / 海绵）：
    采样范围 + 循环次数同比例放大，密度不变
  - `WorldGenDoublePlantRTG` 重写，去掉 vanilla 的 `y < 254` 硬上限
  - `WorldGenFlowersRTG` 的 `y < 255` 改成世界高度
  - `SkylightTracker`、`TreeRTGPinusMonticola` 的 Y 上限
- **高海拔雪层**：`fillExtended` 按群系温度补雪

### 变更

- 构建系统从 ForgeGradle 5.1 + Gradle 7.2 换成 RetroFuturaGradle 2.0.6 + Gradle 9.9.4
- CI：JDK 25 跑 Gradle，JDK 8 做编译 toolchain
- 移除 JEID 编译依赖，改用反射调用 `setIntBiomeArray`
- `mcmod.info` / `RTGAPI` 的构建期 token 改成硬编码

### 修正（构建通过后自查发现）

- `scale` 默认值 2.8 → **2.0**。2.8 配合 `max_world_y=448` 会把原始高度超过 200.5 的列夹到 447，
  山顶塌成平台；2.0 的夹取阈值是 255.5，碰不到
- `DecoSponge` 还原为原始逻辑。它的 `maxY=45` 是「水底往下多少格」，被误当成世界高度，
  导致密度降到 1/17 且海绵能长到山上
- `decoLoops` 新增 `minY` 感知重载，修正 `DecoBoulder` 等约 0.5% 的密度偏差
- `WorldGenDoublePlantRTG` 恢复 `isNether()` 判断（下界仍限 254），另加 `y < buildHeight()` 硬上限
- 循环基数 `(int)` 改为 `(int) Math.ceil(...)`，与原版浮点循环语义一致

### 已知限制

- 洞穴只在 0..255
- 结构（村庄 / 矿井 / 要塞 / 神殿）只在 0..255
- JourneyMap 高度未适配
- 与 Alfheim 硬冲突（CaveBiomesAPI 写死拒绝启动）
