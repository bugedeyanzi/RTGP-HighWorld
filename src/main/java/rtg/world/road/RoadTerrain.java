package rtg.world.road;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;

import rtg.world.gen.ChunkGeneratorRTG;
import rtg.world.gen.ChunkLandscape;
import rtg.world.gen.SkyRailwaySupport;


/**
 * 地形高度查询。
 *
 * <p><b>只用 RTG 的纯数学地形，绝不读世界里的方块。</b>
 *
 * <p>原因有两个：
 * <ol>
 *   <li>{@code world.getHeight()} 读到的是「已经被村庄、湖泊、上一条路改过」的高度，
 *       跨区块算出来的路面会出现 1~3 格的台阶；</li>
 *   <li>读世界会强制加载区块，在 {@code populate} 里等于主动制造级联世界生成。</li>
 * </ol>
 *
 * <p>{@link ChunkGeneratorRTG#getLandscape} 的代价和生成一个区块的地形差不多，
 * 所以这里按区块缓存整列高度（16×16 个 float，1 KB / 区块）。
 */
public final class RoadTerrain {

    private static final int CACHE_SIZE = 1024;

    private static final Map<Long, float[]> CACHE =
        new LinkedHashMap<Long, float[]>(256, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(final Map.Entry<Long, float[]> eldest) {
                return size() > CACHE_SIZE;
            }
        };

    private RoadTerrain() {
    }

    private static long key(final long seed, final int chunkX, final int chunkZ) {
        // 必须带上种子：CACHE 是静态的，单人存档来回切换时同一组区块坐标会撞车。
        return ((long) chunkX << 32) ^ (chunkZ & 0xFFFFFFFFL) ^ (seed * 0x9E3779B97F4A7C15L);
    }

    /** 由 {@code generateChunk} 调用，把已经算好的放大后的高度列存进来。 */
    public static synchronized void cache(final long seed, final int chunkX, final int chunkZ,
                                          final float[] noise) {
        if (noise != null && noise.length >= 256) {
            CACHE.put(key(seed, chunkX, chunkZ), noise);
        }
    }

    /** 世界坐标 (x, z) 处的地表高度，索引是 {@code (x & 15) * 16 + (z & 15)}。 */
    public static synchronized float heightAt(final World world, final ChunkGeneratorRTG generator,
                                              final int x, final int z) {

        final int chunkX = x >> 4;
        final int chunkZ = z >> 4;
        final long k = key(world.getSeed(), chunkX, chunkZ);

        float[] column = CACHE.get(k);
        if (column == null) {
            final ChunkLandscape landscape =
                generator.getLandscape(world.getBiomeProvider(), new ChunkPos(chunkX, chunkZ));
            column = SkyRailwaySupport.isActive(world)
                ? SkyRailwaySupport.scaledCopy(landscape.noise)
                : landscape.noise;
            CACHE.put(k, column);
        }

        return column[(x & 15) * 16 + (z & 15)];
    }

    /** 只清缓存，用于测试或换世界。 */
    public static synchronized void clear() {
        CACHE.clear();
    }
}
