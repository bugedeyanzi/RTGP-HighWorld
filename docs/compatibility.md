# 兼容性

## 扫描方法

对整合包内 **202 个 jar** 做常量池扫描，提取对以下世界高度 API 的调用：

`isOutsideBuildHeight` / `getActualHeight` / `getHeightValue` / `getHeightMapHeight` /
`getPrecipitationHeight` / `getTopSolidOrLiquidBlock` / `canSeeSky` / `World.getHeight`

先过滤掉 `BufferedImage.getHeight()`、`Rectangle.getHeight()` 这类 GUI 噪音，
再按 `owner` 类名过滤掉非世界类。**真读世界高度的只有 8 个 mod。**

## 结果

| mod | 读什么 | 影响 |
|---|---|---|
| **JourneyMap** | `getPrecipitationHeight`(ChunkMD)、`getActualHeight`(WorldProvider) | ⚠️ **CaveBiomesAPI 没有它的补丁**，源码里搜不到任何 journeymap 相关代码。地图高度可能不准 |
| **Fluidlogged API** | `getActualHeight`(FluidState) | ✅ CaveBiomesAPI 有专门 transformer |
| **UniversalTweaks** | `getActualHeight`（`UTNetherHeightWorldProviderMixin`） | ⚠️ 它自己也改了 Nether 高度，可能和 CaveBiomesAPI 的 WorldProvider 注入打架 |
| **CraftTweaker2** | `getActualHeight` / `getHeight`(WorldProvider) | 低 —— 只读不写 |
| **deepresonance** | `getActualHeight`(WorldProvider) | 低 |
| **Mekanism CE** | `isOutsideBuildHeight`(WorldUtils)、`canSeeSky`(太阳能) | 低 —— 高处反而更该能发电 |
| **Ice and Fire** | `canSeeSky`（蚂蚁实体 7 个类） | 低 |
| **Chocolate Quest** | `isOutsideBuildHeight`（专门检测 CubicChunks） | 无害，只是判断要不要走兼容分支 |

## 硬编码 256 的（更危险）

这些不调 API，直接写死数字，改 API 也救不了：

| mod | 情况 |
|---|---|
| **BetterCaves** | 37 处硬编码高度、42 处引用 `ChunkPrimer` |
| **ModernCaves** | 依赖 `SectionCache` / `ExtendedBlockStorage`，按 16 段写死 |
| **Alfheim** | `@Overwrite` 接管 Chunk 光照，内部全部假设 Y ∈ 0..255 |

整合包里另有 **42 个 jar 的字节码含 255/256 常量**，但绝大多数与高度无关。

## CaveBiomesAPI 自带适配的 mod

它有专门的 transformer，装了就能正常工作：

`OptiFine`（transformers 实测与你包里的 G6 兼容）、`Nothirium 0.4.x`、
`Fluidlogged API`、`Celeritas` / `Actinium`、`Dynmap`、`Xaero's Minimap`、
`Galacticraft`、`Twilight Forest`、`Mystcraft`、`AE2`、`WarpDrive`、`MoCreatures`

**没有 JourneyMap。**
