package rtg.world.road;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.world.World;

import rtg.world.gen.ChunkGeneratorRTG;


/**
 * 路段的纵断面：沿曲线每 1 格一个采样点，算出每个点的路面高度。
 *
 * <p>三步：
 * <ol>
 *   <li><b>平滑</b>：把地形高度做宽窗三角滤波，抹掉小起伏；</li>
 *   <li><b>夹取</b>：不允许比地形低超过 {@code roadMaxCut}（否则就是钻地）；</li>
 *   <li><b>限坡</b>：双向扫描，把相邻两点的坡度压到 {@code roadMaxSlope} 以内。</li>
 * </ol>
 *
 * <p>第 3 步是顺序扫描，所以必须<b>整条路段一起算</b>，不能只算当前区块那一段——
 * 否则区块边界会出现台阶。这就是为什么这条路需要
 * {@link RoadTerrain#heightAt} 能跨区块取高度。
 */
public final class RoadProfile {

    private static final int CACHE_SIZE = 512;

    /** 平滑窗口半径（格）。 */
    private static final int SMOOTH_WINDOW = 24;

    /** 包络迭代次数。 */
    private static final int ENVELOPE_PASSES = 3;

    /** 海平面：路面不会低于它，跨海时自动变成桥。 */
    private static final float SEA_LEVEL = 63.0F;

    private static final Map<Long, float[]> CACHE =
        new LinkedHashMap<Long, float[]>(128, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(final Map.Entry<Long, float[]> eldest) {
                return size() > CACHE_SIZE;
            }
        };

    private RoadProfile() {
    }

    public static synchronized float[] get(final RoadEdge edge, final World world,
                                           final ChunkGeneratorRTG generator) {

        // 键里带上世界种子：edge.key 只由节点 id 决定，不同种子的同一对节点会撞车。
        final long key = edge.key ^ (world.getSeed() * 0xC2B2AE3D27D4EB4FL);
        float[] profile = CACHE.get(key);
        if (profile == null) {
            profile = compute(edge, world, generator);
            CACHE.put(key, profile);
        }
        return profile;
    }

    public static synchronized void clear() {
        CACHE.clear();
    }

    private static float[] compute(final RoadEdge edge, final World world,
                                   final ChunkGeneratorRTG generator) {

        // +1：相邻采样点距离 ≤ 1 格，取整后不会跳过整列（roadWidth=1 也不会断路）。
        int samples = (int) Math.ceil(edge.length()) + 1;
        if (samples < 8) {
            samples = 8;
        }
        if (samples > 4096) {
            samples = 4096;
        }

        final float[] ground = new float[samples];
        for (int i = 0; i < samples; i++) {
            final double t = i / (double) (samples - 1);
            final double[] point = edge.pointAt(t);
            final float h = RoadTerrain.heightAt(world, generator,
                (int) Math.round(point[0]), (int) Math.round(point[1]));
            ground[i] = Math.max(h, SEA_LEVEL);
        }

        final float[] result = smooth(ground, SMOOTH_WINDOW);
        final float maxSlope = (float) RoadConfig.maxSlope();
        final float maxCut = RoadConfig.maxCut();

        for (int pass = 0; pass < ENVELOPE_PASSES; pass++) {
            for (int i = 0; i < samples; i++) {
                result[i] = Math.max(result[i], ground[i] - maxCut);
            }
            limitSlope(result, maxSlope);
        }

        for (int i = 0; i < samples; i++) {
            if (result[i] < SEA_LEVEL - 2.0F) {
                result[i] = SEA_LEVEL - 2.0F;
            }
        }
        return result;
    }

    private static float[] smooth(final float[] input, final int window) {

        final int n = input.length;
        final float[] out = new float[n];
        final int w = Math.min(window, Math.max(1, (n - 1) / 2));

        for (int i = 0; i < n; i++) {
            float sum = 0.0F;
            float weightSum = 0.0F;
            for (int k = -w; k <= w; k++) {
                int j = i + k;
                if (j < 0) {
                    j = 0;
                } else if (j >= n) {
                    j = n - 1;
                }
                final float weight = w + 1 - Math.abs(k);
                sum += input[j] * weight;
                weightSum += weight;
            }
            out[i] = sum / weightSum;
        }
        return out;
    }

    private static void limitSlope(final float[] values, final float maxSlope) {

        final int n = values.length;
        final float slope = Math.max(0.05F, maxSlope);

        for (int i = 1; i < n; i++) {
            if (values[i] > values[i - 1] + slope) {
                values[i] = values[i - 1] + slope;
            } else if (values[i] < values[i - 1] - slope) {
                values[i] = values[i - 1] - slope;
            }
        }
        for (int i = n - 2; i >= 0; i--) {
            if (values[i] > values[i + 1] + slope) {
                values[i] = values[i + 1] + slope;
            } else if (values[i] < values[i + 1] - slope) {
                values[i] = values[i + 1] - slope;
            }
        }
    }
}
