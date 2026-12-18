package rtg.world.road;

import net.minecraft.block.BlockStone;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Biomes;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeProvider;


/**
 * 路面材质。按群系选，和 RTG 的地表风格保持一致。
 */
public final class RoadMaterials {

    /** 山道分界：高于这个高度改用安山岩。 */
    private static final int ALPINE_Y = 250;

    private RoadMaterials() {
    }

    private static Biome biomeAt(final World world, final int x, final int z) {
        final BiomeProvider provider = world.getBiomeProvider();
        return provider.getBiome(new BlockPos(x, 0, z));
    }

    public static IBlockState surface(final World world, final int x, final int z,
                                      final int y, final int ground) {

        final Biome biome = biomeAt(world, x, z);

        if (biome == Biomes.SWAMPLAND || biome == Biomes.MUTATED_SWAMPLAND) {
            return Blocks.PLANKS.getDefaultState();
        }
        if (biome.isSnowyBiome()) {
            return Blocks.STONEBRICK.getDefaultState();
        }
        if (y > ALPINE_Y) {
            return Blocks.STONE.getDefaultState().withProperty(BlockStone.VARIANT, BlockStone.EnumType.ANDESITE);
        }
        if (biome.getDefaultTemperature() >= 1.5F) {
            return Blocks.RED_SANDSTONE.getDefaultState();
        }
        if (biome.getRainfall() <= 0.05F && biome.getDefaultTemperature() >= 0.9F) {
            return Blocks.SANDSTONE.getDefaultState();
        }
        if (biome.getRainfall() > 0.85F && biome.getDefaultTemperature() > 0.8F) {
            return Blocks.MOSSY_COBBLESTONE.getDefaultState();
        }
        return Blocks.GRAVEL.getDefaultState();
    }

    public static IBlockState foundation(final World world, final int x, final int z,
                                         final int y, final int ground) {

        final Biome biome = biomeAt(world, x, z);

        if (biome == Biomes.SWAMPLAND || biome == Biomes.MUTATED_SWAMPLAND) {
            return Blocks.COBBLESTONE.getDefaultState();
        }
        if (biome.isSnowyBiome()) {
            return Blocks.STONEBRICK.getDefaultState();
        }
        return Blocks.STONE.getDefaultState();
    }

    public static IBlockState edge(final World world, final int x, final int z) {
        final Biome biome = biomeAt(world, x, z);
        if (biome.isSnowyBiome()) {
            return Blocks.STONEBRICK.getDefaultState();
        }
        return Blocks.COBBLESTONE.getDefaultState();
    }
}
