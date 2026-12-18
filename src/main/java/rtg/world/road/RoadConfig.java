package rtg.world.road;

import rtg.RTGConfig;


/**
 * 道路功能的参数入口。
 *
 * <p>所有值都来自 {@link RTGConfig} 的 {@code roads} 分类，
 * 因此可以在游戏内的 Mod Options → RTG → Config 里直接调，
 * 也可以直接改 {@code config/RTG/rtg.cfg}。
 *
 * <p>改动只影响<b>新生成的区块</b>；已生成的路不会重铺。
 */
public final class RoadConfig {

    private RoadConfig() {
    }

    public static boolean enabled() {
        return RTGConfig.roadsEnabled();
    }

    public static int spacing() {
        return RTGConfig.roadSpacing();
    }

    public static double jitter() {
        return RTGConfig.roadJitter();
    }

    public static double meander() {
        return RTGConfig.roadMeander();
    }

    public static double prune() {
        return RTGConfig.roadPrune();
    }

    public static int width() {
        return Math.max(1, RTGConfig.roadWidth() | 1);
    }

    public static double maxSlope() {
        return RTGConfig.roadMaxSlope();
    }

    public static int maxCut() {
        return RTGConfig.roadMaxCut();
    }

    public static int maxFill() {
        return RTGConfig.roadMaxFill();
    }

    public static int maxTunnel() {
        return RTGConfig.roadMaxTunnel();
    }

    public static boolean villageSpurs() {
        return RTGConfig.roadVillageSpurs();
    }

    public static int spurMaxLength() {
        return RTGConfig.roadSpurMaxLength();
    }
}
