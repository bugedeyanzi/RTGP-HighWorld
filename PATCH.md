# 相对上游 RTGP 的改动清单

上游基线：`Zeno410/Realistic-Terrain-Generation-Plus` @ `main` (ce51d0573a, 2026-09-14)
本文档是"以后作者更新了怎么合"的唯一依据。**每改一处都要记在这里。**

---

## 为什么需要这份清单

上游公开发布（Modrinth）的 9.0.4 比 GitHub 上的源码多 **43 个类**，作者没有推送。
我们 fork 的是 GitHub 的 `main`（≈ 9.0）。所以：

- 我们的基线是 **9.0 的公开源码**，不是 9.0.4
- 那 43 个类里：18 个是 Climatic Biomes 兼容（本整合包没装）、17 个是 terrain/surface 内部类拆成顶层类（数学等价）、8 个零散工具
- **地形数学是一致的**（已比对 `TerrainRidgedMountains` vs `RidgedExtremeHills` 的常量完全相同）

---

## 已改动

### 1. 构建系统：ForgeGradle 5.1 → RetroFuturaGradle 2.0.6

| 文件 | 改动 |
|---|---|
| `build.gradle` + `build-common.gradle` | **删除**，换成 `build.gradle.kts` |
| `settings.gradle` | **删除**，换成 `settings.gradle.kts`（加 foojay，自动拉 JDK 8） |
| `gradle/wrapper/gradle-wrapper.properties` | Gradle 7.2 → 8.10 |
| `mcmod.info` | `@version@` / `@mcversion@` 改为硬编码（免掉 `processResources` 过滤） |
| `rtg/api/RTGAPI.java` L32 | `"@API_VERSION@"` 改为 `"1.0.0"`（免掉 `replaceTokens` 任务） |

**理由**：原构建依赖 CurseMaven 拉 JEID、依赖 gradle 7.2，在 CI 和 JDK 17+ 下不可靠。

### 2. 移除 JEID 编译依赖

| 文件 | 改动 |
|---|---|
| `rtg/world/gen/ChunkGeneratorRTG.java` | 删 `import org.dimdev.jeid.INewChunk`；`(INewChunk) chunk` 强转改为反射调用 `setIntBiomeArray`，失败回退 `setBiomeArray` |

**理由**：JEID 在 CurseForge，REID（你装的）包名相同但不能直接当编译依赖。
改成反射后：编译不依赖任何 ID 扩展 mod，运行时 JEID / REID 都能识别（两者的 modid 都是 `jeid`）。

---

## 需要同步上游时的检查点

上游一旦推送新代码，按下面顺序合：

1. `git fetch upstream && git diff upstream/main -- src/` 看上游改了什么
2. 重点检查这几个文件（我们后续会改它们）：
   - `rtg/world/gen/ChunkGeneratorRTG.java` — `generateTerrain` / `generateChunk`
   - `rtg/world/gen/ChunkLandscape.java` — 地形数据容器
   - `rtg/api/world/terrain/TerrainBase.java` — `mountainCap`
   - `rtg/world/WorldTypeRTG.java` — 世界类型
   - `rtg/api/world/deco/*` — 装饰的 maxY
3. 如果上游把 terrain/surface 内部类拆成顶层类（9.0.4 就是这么干的），我们的改动点行号会全部偏移，但结构不变
4. 如果上游改了 `generateTerrain` 的签名，我们的注入会失效 —— 这是最需要留意的地方

---

### 3. 新增 `rtg/world/gen/HighWorldSupport.java`（新文件，不改上游）

高度扩展的全部逻辑集中在这一个文件里，上游代码只做三处单行接入。
参数走系统属性：`-Drtg.highworld.anchor=63`、`-Drtg.highworld.scale=2.8`。

### 4. `rtg/world/gen/ChunkGeneratorRTG.java`（3 处接入）

| 位置 | 改动 |
|---|---|
| `generateChunk` 开头 | 用 `HighWorldSupport.scaledCopy(landscape.noise)` 生成放大副本（**不就地改**，避免污染 landscape 缓存） |
| `replaceBiomeBlocks(...)` 调用 | 第 6 个参数 `landscape.noise` → `highNoise` |
| `chunk.generateSkylightMap()` 之后 | 追加 `HighWorldSupport.fillExtended(...)` |

### 5. `rtg/world/WorldTypeRTG.java`

加 `implements IExtendedHeightWorldType`（CaveBiomesAPI 的标记接口）。
没有它，`WorldHeightAPI.usesExtendedHeight()` 恒为 false，区块仍按 0..256 处理。

### 6. 编译依赖

| 依赖 | 用途 |
|---|---|
| `libs/BiomesOPlenty-1.12.2-7.0.1.2445-universal.jar` | 上游本来就要 |
| `libs/cavebiomesapi-1.1.6.jar` | `WorldHeightAPI` / `ExtendedChunkAPI` / `IExtendedHeightWorldType` |

两个都由 CI 从 Modrinth CDN 下载并校验 SHA-1，不入库。

### 7. 装饰（deco）高度上限放开 —— 7 个类

上游 `DecoTree` 的判断是：

```java
final BlockPos pos = offsetPos.add(rand.nextInt(16), 0, rand.nextInt(16));
int y = rtgWorld.world().getHeight(pos).getY();     // 该列真实地表高度
if (y <= this.maxY && y >= this.minY && ...) { ... }
```

`y` 来自地表高度，`maxY` 只是门槛 —— **抬高它不会稀释密度**，只是放行高处的生成。

改动：`this.maxY = maxY;` → `this.maxY = Math.max(maxY, HighWorldSupport.decoMaxY());`

| 类 | 原默认值 | 扩展后 |
|---|---|---|
| `DecoTree` | 230 | 447 |
| `DecoCactus` | 255 | 447 |
| `DecoCrop` | 255 | 447 |
| `DecoFallenTree` | 80 | 447 |
| `DecoShrub` | 255 | 447 |
| `DecoVariableFallenTree` | 80 | 447 |
| `DecoWorldGen` | 255 | 447 |

**故意没改的**：`DecoGrass`、`DecoFlowersRTG`、`DecoDeadBush`、`DecoDoubleGrass`、
`DecoJungleCacti`、`DecoMushrooms`、`DecoPumpkin`、`DecoReed`、`DecoCobwebs`、`DecoBoulder`、`DecoSponge`。

原因：它们用 `rand.nextInt(this.maxY)` 取随机 Y。把 255 抬到 447 会让低海拔的
命中概率从 1/255 降到 1/447，**密度直接砍半**。要正确处理需要改成「以该列地表高度为中心取随机」，
是另一轮的工作，见 README 的「已知限制」。
