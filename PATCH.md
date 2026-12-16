# 相对上游 RTGP 的改动清单

上游基线：`Zeno410/Realistic-Terrain-Generation-Plus` @ `main` `ce51d0573a`（2026-09-14）

**这份清单是「上游更新了怎么合」的唯一依据。每改一处必须记在这里。**

---

## 为什么需要这份清单

上游 **公开发布版**（Modrinth 9.0.4）比 **GitHub 源码** 多 43 个类 —— 作者没推送。
详见 [`docs/upstream.md`](docs/upstream.md)。

结论：我们 fork 的是 **9.0 的公开源码**，不是 9.0.4。地形数学一致（已逐常量比对），
但类组织方式不同（9.0.4 把 terrain/surface 内部类提取成了顶层类）。

---

## 一、构建系统

| 文件 | 改动 |
|---|---|
| `build.gradle` + `build-common.gradle` | **删除**，换成 `build.gradle.kts` |
| `settings.gradle` | **删除**，换成 `settings.gradle.kts`（不用 foojay） |
| `gradle/at.gradle` | **新增**。AT 接线放在 Groovy 里，避免 Kotlin 脚本对 RFG 内部类型的编译期依赖 |
| `gradle/wrapper/gradle-wrapper.properties` | Gradle 7.2 → **9.9.4** |
| `gradle.properties` | 精简，加上 Forge 14.23.5.2860 |
| `.github/workflows/build.yml` | **新增**。JDK 25 跑 Gradle + JDK 8 编译 toolchain |
| `mcmod.info` | `@version@` / `@mcversion@` 改成硬编码 |
| `rtg/api/RTGAPI.java` | `"@API_VERSION@"` → `"1.0.0"` |

**为什么要换构建系统**

原 `build.gradle` 用 ForgeGradle 5.1 + Gradle 7.2，依赖 CurseMaven 拉 JEID，
在 JDK 17+ 和现代 Gradle 下不可靠。换成 RetroFuturaGradle 2.0.6。

⚠️ **RFG 2.0.6 是 Java 25 字节码**（major 69）。Gradle 必须跑在 JDK 25 上，
不然配置阶段就挂在 `Unsupported class file major version 69`。
但编译产物必须是 Java 8 —— 所以 CI 里同时装两个 JDK。

---

## 二、移除 JEID 编译依赖

| 文件 | 改动 |
|---|---|
| `rtg/world/gen/ChunkGeneratorRTG.java` | 删 `import org.dimdev.jeid.INewChunk`；`(INewChunk) chunk` 强转改成反射调用 `setIntBiomeArray`，失败回退 `setBiomeArray` |

**理由**：JEID 在 CurseForge，REID（整合包里装的）包名相同但不能当编译依赖。
改反射后编译不依赖任何 ID 扩展 mod，运行时 JEID / REID 都能识别（两者 modid 都是 `jeid`）。

---

## 三、高度扩展核心

### 3.1 新增 `rtg/world/gen/HighWorldSupport.java`

**唯一的新文件。** 所有扩展逻辑集中在这里，上游代码只做单点接入。

| 方法 | 作用 |
|---|---|
| `isActive(World)` | 该世界是否启用扩展高度 |
| `scaledCopy(float[])` | 造放大副本，**不修改传入数组**（`ChunkLandscape` 会被缓存） |
| `fillExtended(...)` | 区块建好后补 256..h 这一段，含雪层 |
| `growSections(Chunk, ...)` | 反射把 `storageArrays` 扩到 CaveBiomesAPI 要求的段数 |
| `decoMaxY()` | 门槛型装饰的 Y 上限 |
| `decoSampleRange(int)` | 采样型装饰的随机范围 |
| `decoLoops(int, int)` | 采样范围扩大后按比例补回循环次数 |
| `buildHeight()` | 生成器可用的最高 Y（替代写死的 255） |

参数走系统属性：`-Drtg.highworld.anchor=63`、`-Drtg.highworld.scale=2.8`。

### 3.2 `rtg/world/gen/ChunkGeneratorRTG.java` —— 3 处接入

| 位置 | 改动 |
|---|---|
| `generateChunk` 开头 | 用 `scaledCopy(landscape.noise)` 生成放大副本 |
| `replaceBiomeBlocks(...)` | 第 6 个参数 `landscape.noise` → `highNoise` |
| `chunk.generateSkylightMap()` 之后 | 追加 `fillExtended(...)` |

### 3.3 `rtg/world/WorldTypeRTG.java`

加 `implements IExtendedHeightWorldType`（CaveBiomesAPI 的标记接口）。
没它 `WorldHeightAPI.usesExtendedHeight()` 恒为 false，区块仍按 0..256 处理。

---

## 四、装饰（deco）

### 4.1 门槛型 —— 只放开上限（7 个）

这些装饰的 `y` 来自 `world.getHeight(pos).getY()`（该列真实地表高度），
`maxY` 只是门槛 —— **抬高它不影响密度**，只放行高处的生成。

```java
this.maxY = maxY;
// ↓
this.maxY = Math.max(maxY, HighWorldSupport.decoMaxY());
```

`DecoTree` / `DecoCactus` / `DecoCrop` / `DecoFallenTree` / `DecoShrub` /
`DecoVariableFallenTree` / `DecoWorldGen`

### 4.2 采样型 —— 范围 + 循环一起放大（11 个）

这些用 `rand.nextInt(maxY)` 取随机 Y。**只抬范围会砍半密度**（1/255 → 1/448），
所以范围扩大后要按比例补回循环次数：

```java
final int loopCount = HighWorldSupport.decoLoops(原循环数, this.maxY);
final int sampleRange = HighWorldSupport.decoSampleRange(this.maxY);
rand.nextInt(sampleRange)
```

命中概率 ∝ `loops / range`，两者同比例放大 → 密度不变。

`DecoGrass` / `DecoDoubleGrass` / `DecoMushrooms` / `DecoPumpkin` / `DecoReed` /
`DecoDeadBush` / `DecoFlowersRTG` / `DecoJungleCacti` / `DecoCobwebs` /
`DecoBoulder` / `DecoSponge`

> `DecoBoulder` / `DecoSponge` 只放开 `y <= maxY` 门槛 —— 它们本来就用 `getHeight`。

### 4.3 生成器内部的 Y 上限

**光改装饰采样没用**，生成器自己还有一道闸门：

| 文件 | 原来 | 改成 |
|---|---|---|
| `WorldGenFlowersRTG` | `pos.getY() < 255` | `HighWorldSupport.buildHeight()` |
| `WorldGenDoublePlantRTG` | 继承 vanilla 的 `y < 254` | **重写 `generate`**，去掉上限 |

`DecoGrass` 原本用 vanilla `WorldGenDoublePlant`，改成用重写过的 `WorldGenDoublePlantRTG`。

### 4.4 树木相关

| 文件 | 原来 | 改成 |
|---|---|---|
| `SkylightTracker` | `if (y >= 254) continue;` | `buildHeight() - 2` |
| `TreeRTGPinusMonticola` | `y < 256 - l - 1` | `buildHeight() - l - 1` |

### 4.5 高海拔雪层

原版 `TerrainBase.calcSnowHeight` 只写 `ChunkPrimer`，够不到 256 以上。
改成在 `fillExtended` 里按群系温度（`< 0.15f`）单独补雪层。

---

## 五、同步上游时的检查点

上游一旦推送新代码：

1. `git fetch upstream && git diff upstream/main -- src/`
2. 重点盯这几个文件（我们改过）：
   - `rtg/world/gen/ChunkGeneratorRTG.java` — `generateChunk` / `generateTerrain`
   - `rtg/world/WorldTypeRTG.java`
   - `rtg/api/world/deco/*`（18 个类）
   - `rtg/api/world/gen/feature/WorldGenFlowersRTG.java`
   - `rtg/api/world/gen/feature/WorldGenDoublePlantRTG.java`
   - `rtg/api/world/gen/feature/tree/rtg/SkylightTracker.java`
   - `rtg/api/world/gen/feature/tree/rtg/TreeRTGPinusMonticola.java`
3. **最坏情况**：上游改了 `generateTerrain(ChunkPrimer, float[])` 的签名 → 我们的接入要重写。
4. 如果上游把 terrain/surface 内部类拆成顶层类（9.0.4 就是这么干的），行号会全变但结构不变。

`HighWorldSupport.java` 是新增文件，一般不会冲突。
