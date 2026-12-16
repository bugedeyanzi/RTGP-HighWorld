package rtg.api.world.gen.feature;

import java.util.Random;

import net.minecraft.block.BlockDoublePlant;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenDoublePlant;

import rtg.world.gen.HighWorldSupport;


/**
 * 原版 {@link WorldGenDoublePlant#generate} 里写死了 {@code blockpos.getY() < 254}，
 * 所以扩展高度之后双高草永远长不到 254 以上。
 *
 * <p>这里照抄原版逻辑，只把那道闸门换成 {@link HighWorldSupport#buildHeight()}。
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
        final int ceiling = HighWorldSupport.buildHeight();

        for (int i = 0; i < 64; ++i) {

            final BlockPos target = pos.add(
                rand.nextInt(8) - rand.nextInt(8),
                rand.nextInt(4) - rand.nextInt(4),
                rand.nextInt(8) - rand.nextInt(8));

            if (world.isAirBlock(target)
                && target.getY() < ceiling
                && Blocks.DOUBLE_PLANT.canPlaceBlockAt(world, target)) {

                Blocks.DOUBLE_PLANT.placeAt(world, target, this.type, 2);
                placed = true;
            }
        }

        return placed;
    }
}
