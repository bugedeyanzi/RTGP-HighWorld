package rtg.api.world.gen.feature;

import java.util.Random;

import net.minecraft.block.BlockDoublePlant;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenDoublePlant;

import rtg.world.gen.SkyRailwaySupport;


/**
 * 原版 {@link WorldGenDoublePlant#generate} 的高度条件是：
 *
 * <pre>
 * (!worldIn.provider.isNether() || blockpos.getY() &lt; 254)
 * </pre>
 *
 * 也就是说<b>只有下界</b>限高 254，主世界不加限制，因为主世界的世界高度本来就只有 256。
 *
 * <p>扩展高度之后，主世界可以到 448，而原版那道「主世界不限高」的口子恰好可以复用。
 * 这里保留 {@code isNether()} 的判断（不改变下界行为），另外补一道
 * {@code y < buildHeight()} 的硬上限 —— 原版没有这道检查，是因为生成器输入永远不会
 * 超过 255；扩展之后需要它来避免把方块写到世界外面去。
 *
 * <p>下界的行为与原版完全一致：仍然限制在 {@code y < 254}。
 */
public class WorldGenDoublePlantRTG extends WorldGenDoublePlant {

    private final BlockDoublePlant.EnumPlantType type;

    public WorldGenDoublePlantRTG(final BlockDoublePlant.EnumPlantType type) {

        super();
        super.setPlantType(type);
        this.type = type;
    }

    @Override
    public boolean generate(final World world, final Random rand, final BlockPos pos) {

        boolean placed = false;
        final int ceiling = SkyRailwaySupport.buildHeight();

        for (int i = 0; i < 64; ++i) {

            final BlockPos target = pos.add(
                rand.nextInt(8) - rand.nextInt(8),
                rand.nextInt(4) - rand.nextInt(4),
                rand.nextInt(8) - rand.nextInt(8));

            if (world.isAirBlock(target)
                && (!world.provider.isNether() || target.getY() < 254)
                && target.getY() < ceiling
                && Blocks.DOUBLE_PLANT.canPlaceBlockAt(world, target)) {

                Blocks.DOUBLE_PLANT.placeAt(world, target, this.type, 2);
                placed = true;
            }
        }

        return placed;
    }
}
