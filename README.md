# RTGP-HighWorld

让 [RTG Plus](https://github.com/Zeno410/Realistic-Terrain-Generation-Plus) 的地形突破 Minecraft 1.12.2 的 256 格建筑高度上限。

基于 RTGP 源码改造（不是运行时 Mixin 补丁），配合 [CaveBiomesAPI](https://github.com/Vendetta1871/CaveBiomesAPI) 提供的高度扩展能力。

---

## 状态

**开发中，未编译验证。**

已实现：地形填充到扩展高度、区块段扩容、高度图重算、树/倒木/仙人掌等装饰的高度上限放开。

## 运行环境

| 项 | 要求 |
|---|---|
| Minecraft | 1.12.2 |
| 加载器 | **Cleanroom 0.6.10+ / 0.7.x**（也兼容 Forge 14.23.5.2860） |
| Java | **21 ~ 25**（jar 本身是 Java 8 字节码） |
| 必需前置 | [MixinBooter](https://github.com/CleanroomMC/MixinBooter) 12.6+ |
| 必需前置 | [CaveBiomesAPI](https://github.com/Vendetta1871/CaveBiomesAPI) 1.1.6 |
| 可选 | Biomes O' Plenty 7.0.1.2445 |
| **不兼容** | **Alfheim**（见下） |

### 关于 Alfheim

Alfheim 是光照引擎替换。它的 `ChunkMixin` 用 `@Overwrite` 接管了
`Chunk.getLightFor` / `setLightFor` / `getLightSubtracted` / `generateSkylightMap`，
并且内部大量假设「Y 恒在 0..255」。CaveBiomesAPI 里有一处硬检查：

```java
public static boolean conflicts(int minY, int maxY, boolean alfheimInstalled) {
    return alfheimInstalled && (minY < 0 || maxY > 256);   // 命中直接拒绝启动
}
```

**装 Alfheim 就必须把世界高度留在 0..256，两者只能二选一。**

---

## 构建

### 方式一：GitHub Actions（推荐）

推送到仓库后自动触发，产物在 Actions 的 Artifacts 里。

流水线会用 JDK 21 跑 Gradle、用 toolchain 拉 JDK 8 编译，
所以**不需要你在本地装 JDK 8**，也不受你本地 JDK 25 与 Gradle 版本不匹配的影响。

### 方式二：本地构建

需要 JDK 17 或 21（Gradle 8.10 不支持 JDK 25 直接跑）：

```bash
mkdir -p libs
curl -L -o libs/BiomesOPlenty-1.12.2-7.0.1.2445-universal.jar \
  https://cdn.modrinth.com/data/HXF82T3G/versions/e5wgKLKS/BiomesOPlenty-1.12.2-7.0.1.2445-universal.jar
./gradlew build
```

产物：`build/libs/RTG-1.12.2-highworld-9.1.0-highworld.jar`

---

## 已知限制

| 限制 | 说明 |
|---|---|
| 高坡缺草和花 | `DecoGrass` 等 11 个装饰用 `rand.nextInt(maxY)` 取随机 Y，直接抬高会砍半密度，故暂未处理。树、倒木、仙人掌、藤蔓已放开 |
| 洞穴只在 0..255 | BetterCaves / ModernCaves 都按 256 写死，扩展层目前是实心山体 |
| 结构只在 0..255 | 矿井、村庄、要塞的选址逻辑未改 |
| JourneyMap 未适配 | CaveBiomesAPI 没有 JourneyMap 补丁，地图高度可能不准 |

---

## 上游关系

本项目是 [RTG Plus](https://github.com/Zeno410/Realistic-Terrain-Generation-Plus) 的 fork，
遵循 **GPL-3.0**（见 `LICENSE.txt`）。所有改动记录在 [`PATCH.md`](PATCH.md)。

上游公开发布版与 GitHub 源码不同步（发布版多 43 个类），本项目基于 **GitHub 源码**。
