package rtg.world.road;

import java.util.List;

import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;

import rtg.api.util.Logger;
import rtg.world.biome.BiomeProviderRTG;
import rtg.world.gen.ChunkGeneratorRTG;


/**
 * 道路功能的入口，由 {@code ChunkGeneratorRTG} 调用。
 *
 * <p>只服务 RTG 世界的第 0 维；其它维度、其它群系提供器一律跳过。
 */
public final class RoadSupport {

    private RoadSupport() {
    }

    public static boolean isEnabled(final World world) {

        if (!RoadConfig.enabled()) {
            return false;
        }
        if (world == null || world.provider == null || world.isRemote) {
            return false;
        }
        if (world.provider.getDimension() != 0) {
            return false;
        }
        return world.getBiomeProvider() instanceof BiomeProviderRTG;
    }

    /** 区块刚生成完时把放大后的高度列存起来，供后面的路段计算用。 */
    public static void cacheTerrain(final long seed, final int chunkX, final int chunkZ,
                                    final float[] noise) {
        RoadTerrain.cache(seed, chunkX, chunkZ, noise);
    }

    public static void buildChunk(final World world, final ChunkGeneratorRTG generator,
                                  final int chunkX, final int chunkZ) {

        if (!isEnabled(world)) {
            return;
        }

        final long seed = world.getSeed();

        try {
            final List<RoadEdge> edges = RoadNetwork.edgesNear(seed, chunkX, chunkZ);

            final List<RoadEdge> spurs;
            if (RoadConfig.villageSpurs()
                && generator.isMapFeaturesEnabled()
                && generator.getChunkGenSettings().useVillages) {
                spurs = RoadNetwork.spursNear(seed, chunkX, chunkZ,
                    world.getBiomeProvider(), generator.getChunkGenSettings().villageDistance);
            } else {
                spurs = java.util.Collections.emptyList();
            }

            if (edges.isEmpty() && spurs.isEmpty()) {
                return;
            }

            // 只取本区块附近（外扩 32 格）的结构包围盒；放到 try 里，任何异常都不该拖垮世界生成。
            final List<StructureBoundingBox> structureBoxes =
                generator.getStructureBoxes(chunkX, chunkZ, 32);

            for (int i = 0; i < edges.size(); i++) {
                RoadBuilder.build(world, generator, edges.get(i), chunkX, chunkZ, structureBoxes);
            }
            for (int i = 0; i < spurs.size(); i++) {
                RoadBuilder.build(world, generator, spurs.get(i), chunkX, chunkZ, structureBoxes);
            }
        } catch (final Throwable t) {
            // 任何一种意外都不应该让整个世界生成崩掉。
            Logger.error("[RTGP-Roads] road generation failed at chunk {},{}: {}",
                Integer.valueOf(chunkX), Integer.valueOf(chunkZ), t);
        }
    }
}
