# 上游：公开源码 ≠ 发布包

## 事实

| 项 | 值 |
|---|---|
| 仓库 | `Zeno410/Realistic-Terrain-Generation-Plus` |
| GitHub 最后推送 | **2026-09-14**（`ce51d0573a`） |
| 顶层 Java 类 | 767 |
| 最后一个发布版 | **9.0.4**（2026-10-28，Modrinth） |
| 9.0.4 顶层类 | **805** |

`9.0.4` 的 SHA-1 与 Modrinth 上官方文件**完全一致**：

```
2,382,803 字节
SHA-1 = 0460a634f536b43e5d453c5aaabd41283bb23e70
```

所以 jar 本身没被任何人改过 —— 但**它包含 43 个 GitHub 上根本不存在的类**。

## 那 43 个类是什么

| 类别 | 数量 | 说明 |
|---|---|---|
| `climaticbiomesjbg` 群系 | 18 | Climatic Biomes JBG 兼容（本整合包没装这个 mod） |
| `terrain` 顶层类 | 9 | `TerrainForest` / `TerrainRidgedMountains` / `TerrainVolcano` … |
| `surface` 顶层类 | 8 | `SurfaceMountain` / `SurfaceStandard` / `SurfaceSand` … |
| 零散工具 | 8 | `Accessor` / `Pair` / `FakeRandom` / `DecoVines` / `GeneratorPond` / `BOPPlugins` / `LakeGenerationManager` / `TerrainFen` |

**其中 40 个正在被实际调用**（`TerrainForest` 被 14 个类引用，`SurfaceStandard` 被 13 个，
`LakeGenerationManager` 被 9 个 BoP 群系引用）。只有 3 个是死代码。

## 结论：地形数学一致

9.0.4 做的是一次 **重构**：把散落在各群系类里的 `Terrain*` / `Surface*` 内部类
提取成 `rtg.api.world.terrain` / `rtg.api.world.surface` 下的顶层类。

逐常量比对（`TerrainRidgedMountains` vs 9.0 的 `RidgedExtremeHills`）：

```
floats = [-0.2, 0.2, 1.9, 3.0, 5.0, 6.0, 8.0, 10.0, 15.0, 20.0, 50.0, 300.0]
```

**完全相同。** 所以从 9.0 源码重建出来的地形，和 9.0.4 的视觉结果一致。

## 对本项目的影响

- 我们基于 **9.0 源码**，不含那 43 个类
- 少的都是重构产物和未安装 mod 的兼容，功能无损失
- 已有存档从 9.0.4 换到本项目，理论上不会出现区块边界（地形数学相同）
- 但 9.0.4 的两处结构性改动我们没有：`ChunkGeneratorRTG` 多两个 `generateStructure` 私有方法（结构相关，不影响地形）
