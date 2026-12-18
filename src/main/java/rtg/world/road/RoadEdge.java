package rtg.world.road;


/**
 * 一条路段。几何是二次贝塞尔曲线：
 * {@code P(t) = (1-t)^2 * P0 + 2(1-t)t * C + t^2 * P1}。
 *
 * <p>端点与控制点全部由世界种子推导，因此同一个种子在任何时候算出来的路完全一致。
 */
public final class RoadEdge {

    public final long key;
    public final double x0;
    public final double z0;
    public final double x1;
    public final double z1;
    public final double cx;
    public final double cz;
    public final boolean spur;

    RoadEdge(final long key, final double x0, final double z0,
             final double x1, final double z1,
             final double cx, final double cz, final boolean spur) {

        this.key = key;
        this.x0 = x0;
        this.z0 = z0;
        this.x1 = x1;
        this.z1 = z1;
        this.cx = cx;
        this.cz = cz;
        this.spur = spur;
    }

    /** 起终点直线距离，用来决定纵断面的采样点数。 */
    public double length() {
        return Math.sqrt((x1 - x0) * (x1 - x0) + (z1 - z0) * (z1 - z0));
    }

    /** 曲线上的点，{@code t} 取 0..1。 */
    public double[] pointAt(final double t) {
        final double mt = 1.0D - t;
        final double a = mt * mt;
        final double b = 2.0D * mt * t;
        final double c = t * t;
        return new double[]{
            a * x0 + b * cx + c * x1,
            a * z0 + b * cz + c * z1
        };
    }

    /**
     * 粗筛：贝塞尔曲线一定落在三个控制点的凸包内，
     * 所以用三个点的包围盒判断就够了。
     */
    public boolean intersectsChunk(final int chunkX, final int chunkZ) {
        final double minX = Math.min(x0, Math.min(x1, cx));
        final double maxX = Math.max(x0, Math.max(x1, cx));
        final double minZ = Math.min(z0, Math.min(z1, cz));
        final double maxZ = Math.max(z0, Math.max(z1, cz));
        final double bx = chunkX * 16.0D;
        final double bz = chunkZ * 16.0D;
        return maxX >= bx && minX <= bx + 16.0D && maxZ >= bz && minZ <= bz + 16.0D;
    }
}
