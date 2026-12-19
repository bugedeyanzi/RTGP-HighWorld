package rtg.world.road;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Random;

import net.minecraft.world.biome.BiomeProvider;
import net.minecraft.world.gen.structure.MapGenVillage;


/**
 * 路网拓扑：抖动网格上的「最近邻图」。
 *
 * <p>每个格子 {@code (i, j)} 放一个节点（位置由种子抖动），
 * 每个节点连到 3×3 邻域里最近的 {@value #NEIGHBOURS} 个节点，
 * 再按 {@code roadPrune} 随机删掉一部分边。
 *
 * <p>所有函数都是 {@code (seed, 坐标)} 的纯函数，没有状态、没有存档、
 * 没有区块加载顺序依赖。
 */
public final class RoadNetwork {

    /** 每个节点连几个邻居。 */
    private static final int NEIGHBOURS = 3;

    /** 原版村庄的栅格间距（区块）。RTG 把 villageDistance 改成了 48。 */
    private static final int VILLAGE_SPACING = 48;

    /** 原版村庄的盐值，见 MapGenVillage#canSpawnStructureAtCoords。 */
    private static final int VILLAGE_SALT = 10387312;

    private RoadNetwork() {
    }

    // ------------------------------------------------------------------
    // 确定性哈希与节点位置
    // ------------------------------------------------------------------

    public static long mix(final long seed, final long a, final long b) {
        long h = seed ^ (a * 0x9E3779B97F4A7C15L) ^ (b * 0xC2B2AE3D27D4EB4FL);
        h ^= (h >>> 33);
        h *= 0xFF51AFD7ED558CCDL;
        h ^= (h >>> 33);
        h *= 0xC4CEB9FE1A85EC53L;
        h ^= (h >>> 33);
        return h;
    }

    public static long nodeId(final int i, final int j) {
        return ((long) i << 32) ^ (j & 0xFFFFFFFFL);
    }

    public static double nodeX(final long seed, final int i, final int j) {
        final Random random = new Random(mix(seed, i, j) ^ 0x5DEECE66DL);
        final double spacing = RoadConfig.spacing();
        return i * spacing + spacing * 0.5D
            + (random.nextDouble() * 2.0D - 1.0D) * RoadConfig.jitter() * spacing;
    }

    public static double nodeZ(final long seed, final int i, final int j) {
        final Random random = new Random(mix(seed, i, j) ^ 0x27D4EB2FL);
        final double spacing = RoadConfig.spacing();
        return j * spacing + spacing * 0.5D
            + (random.nextDouble() * 2.0D - 1.0D) * RoadConfig.jitter() * spacing;
    }

    // ------------------------------------------------------------------
    // 边
    // ------------------------------------------------------------------

    static long edgeKey(final long a, final long b) {
        return a < b
            ? (a * 0x9E3779B97F4A7C15L) ^ (b + 0x165667B19E3779F9L)
            : (b * 0x9E3779B97F4A7C15L) ^ (a + 0x165667B19E3779F9L);
    }

    static RoadEdge makeEdge(final long key, final double x0, final double z0,
                             final double x1, final double z1,
                             final Random random, final double meanderFactor,
                             final boolean spur) {

        final double dx = x1 - x0;
        final double dz = z1 - z0;
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1.0E-4D) {
            len = 1.0E-4D;
        }
        final double nx = -dz / len;
        final double nz = dx / len;
        final double offset = (random.nextDouble() * 2.0D - 1.0D) * meanderFactor * len;
        return new RoadEdge(key, x0, z0, x1, z1,
            (x0 + x1) * 0.5D + nx * offset,
            (z0 + z1) * 0.5D + nz * offset,
            spur);
    }

    /** 某区块可能碰到的全部主干路段。 */
    public static List<RoadEdge> edgesNear(final long seed, final int chunkX, final int chunkZ) {

        final double spacing = RoadConfig.spacing();
        final double margin = spacing * 2.0D + 32.0D;
        final double bx = chunkX * 16.0D;
        final double bz = chunkZ * 16.0D;

        final int i0 = (int) Math.floor((bx - margin) / spacing);
        final int i1 = (int) Math.floor((bx + 16.0D + margin) / spacing);
        final int j0 = (int) Math.floor((bz - margin) / spacing);
        final int j1 = (int) Math.floor((bz + 16.0D + margin) / spacing);

        final LinkedHashMap<Long, RoadEdge> out = new LinkedHashMap<>();
        for (int i = i0; i <= i1; i++) {
            for (int j = j0; j <= j1; j++) {
                collectFromNode(seed, i, j, out);
            }
        }
        return new ArrayList<>(out.values());
    }

    private static void collectFromNode(final long seed, final int i, final int j,
                                        final LinkedHashMap<Long, RoadEdge> out) {

        final double ax = nodeX(seed, i, j);
        final double az = nodeZ(seed, i, j);

        final double[] dist = new double[8];
        final int[] ni = new int[8];
        final int[] nj = new int[8];
        int n = 0;

        for (int di = -1; di <= 1; di++) {
            for (int dj = -1; dj <= 1; dj++) {
                if (di == 0 && dj == 0) {
                    continue;
                }
                final double bx = nodeX(seed, i + di, j + dj);
                final double bz = nodeZ(seed, i + di, j + dj);
                dist[n] = (bx - ax) * (bx - ax) + (bz - az) * (bz - az);
                ni[n] = i + di;
                nj[n] = j + dj;
                n++;
            }
        }

        // 部分选择排序，取最近的 NEIGHBOURS 个
        for (int a = 0; a < NEIGHBOURS && a < n; a++) {
            int best = a;
            for (int b = a + 1; b < n; b++) {
                if (dist[b] < dist[best]) {
                    best = b;
                }
            }
            swap(dist, a, best);
            swap(ni, a, best);
            swap(nj, a, best);
        }

        final long idA = nodeId(i, j);
        for (int a = 0; a < NEIGHBOURS && a < n; a++) {
            final long idB = nodeId(ni[a], nj[a]);
            if (idA >= idB) {
                continue; // 每条边只由 id 小的一端建立，天然去重
            }
            final long key = edgeKey(idA, idB);
            if (out.containsKey(key)) {
                continue;
            }
            final Random random = new Random(key ^ seed);
            if (random.nextDouble() < RoadConfig.prune()) {
                continue;
            }
            out.put(key, makeEdge(key, ax, az,
                nodeX(seed, ni[a], nj[a]), nodeZ(seed, ni[a], nj[a]),
                random, RoadConfig.meander(), false));
        }
    }

    private static void swap(final double[] arr, final int a, final int b) {
        final double t = arr[a];
        arr[a] = arr[b];
        arr[b] = t;
    }

    private static void swap(final int[] arr, final int a, final int b) {
        final int t = arr[a];
        arr[a] = arr[b];
        arr[b] = t;
    }

    // ------------------------------------------------------------------
    // 村庄支线
    // ------------------------------------------------------------------

    /**
     * 村庄候选点 → 最近路网节点的支线。
     *
     * <p><b>注意</b>：这里复刻的是 {@code MapGenVillage#canSpawnStructureAtCoords}
     * 的<b>候选</b>判定，通过之后原版还要看村庄组件里非道路组件是否超过 2 个。
     * 那一步依赖 generator 共享的 rand 序列，无法离线复刻。
     * 所以有一部分支线会通向「只剩地基的荒地」——按古道遗迹理解即可。
     */
    public static List<RoadEdge> spursNear(final long seed, final int chunkX, final int chunkZ,
                                           final BiomeProvider provider, final int villageSpacing) {

        final List<RoadEdge> out = new ArrayList<>();
        if (provider == null) {
            return out;
        }

        final int spacingChunks = Math.max(8, villageSpacing);
        final int cellX = Math.floorDiv(chunkX, spacingChunks);
        final int cellZ = Math.floorDiv(chunkZ, spacingChunks);

        // 按 roadSpurMaxLength 推导要扫几圈；支线是贝塞尔，控制点还会横向鼓出 0.4×meander×len，一并算上。
        final double reachLen = RoadConfig.spurMaxLength() * (1.0D + 0.4D * RoadConfig.meander());
        final int reach = Math.max(1,
            (int) Math.ceil(reachLen / (spacingChunks * 16.0D)));

        for (int di = -reach; di <= reach; di++) {
            for (int dj = -reach; dj <= reach; dj++) {
                final RoadEdge edge = spurFor(seed, cellX + di, cellZ + dj, provider, spacingChunks);
                if (edge != null) {
                    out.add(edge);
                }
            }
        }
        return out;
    }

    private static RoadEdge spurFor(final long seed, final int cellX, final int cellZ,
                                    final BiomeProvider provider, final int villageSpacing) {

        final Random villageRandom = new Random(
            cellX * 341873128712L + cellZ * 132897987541L + seed + VILLAGE_SALT);

        final int span = Math.max(1, villageSpacing - 8);
        final int candChunkX = cellX * villageSpacing + villageRandom.nextInt(span);
        final int candChunkZ = cellZ * villageSpacing + villageRandom.nextInt(span);

        final int villageX = candChunkX * 16 + 8;
        final int villageZ = candChunkZ * 16 + 8;

        final double spacing = RoadConfig.spacing();
        final int ci = (int) Math.floor(villageX / spacing);
        final int cj = (int) Math.floor(villageZ / spacing);

        double best = Double.MAX_VALUE;
        int bestI = ci;
        int bestJ = cj;
        for (int i = ci - 1; i <= ci + 1; i++) {
            for (int j = cj - 1; j <= cj + 1; j++) {
                final double nx = nodeX(seed, i, j);
                final double nz = nodeZ(seed, i, j);
                final double d = (nx - villageX) * (nx - villageX) + (nz - villageZ) * (nz - villageZ);
                if (d < best) {
                    best = d;
                    bestI = i;
                    bestJ = j;
                }
            }
        }

        if (Math.sqrt(best) > RoadConfig.spurMaxLength()) {
            return null;
        }

        final Random pick = new Random(mix(seed, cellX, cellZ) ^ 0x5DEECE66DL);
        if (pick.nextDouble() > 0.75D) {
            return null;
        }

        // 群系检查比较贵，放到距离 / 长度 / 概率都通过之后再做。
        if (!provider.areBiomesViable(villageX, villageZ, 0, MapGenVillage.VILLAGE_SPAWN_BIOMES)) {
            return null;
        }

        final long key = edgeKey(nodeId(cellX, cellZ) ^ 0x5F356495L, nodeId(bestI, bestJ));
        return makeEdge(key, villageX, villageZ,
            nodeX(seed, bestI, bestJ), nodeZ(seed, bestI, bestJ),
            pick, RoadConfig.meander() * 0.4D, true);
    }
}
