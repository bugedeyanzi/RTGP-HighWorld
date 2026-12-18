package rtg.world;

import net.minecraft.world.DimensionType;
import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.BiomeProvider;
import net.minecraft.world.gen.ChunkGeneratorOverworld;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.storage.WorldInfo;

import net.celestiald.cavebiomes.api.IExtendedHeightWorldType;

import rtg.RTG;
import rtg.api.RTGAPI;
import rtg.api.util.Logger;
import rtg.api.world.RTGWorld;
import rtg.world.biome.BiomeProviderRTG;
import rtg.world.gen.ChunkGeneratorRTG;
import rtg.world.gen.SkyRailwaySupport;


/**
 * RTGP-SkyRailway: 实现 CaveBiomesAPI 的 {@link IExtendedHeightWorldType} 标记接口。
 *
 * <p>CaveBiomesAPI 只对带这个标记的世界类型启用扩展高度语义
 * （建筑边界、天光、传送门、实体分节都会跟着放大）。
 * 没有这个标记，即使配置里写了 {@code max_world_y = 448}，
 * {@code WorldHeightAPI.usesExtendedHeight()} 也返回 {@code false}，
 * 区块仍然按原版 0..256 处理。
 */
public final class WorldTypeRTG extends WorldType implements IExtendedHeightWorldType {

    private static WorldTypeRTG INSTANCE;

    private WorldTypeRTG() {
        super(RTGAPI.RTG_WORLDTYPE_ID);
    }

    public static WorldTypeRTG getInstance() {
        if (INSTANCE == null) {
            init();
        }
        return INSTANCE;
    }

    public static void init() {
        INSTANCE = new WorldTypeRTG();
    }

    @Override
    public BiomeProvider getBiomeProvider(World world)
    {
        if (!world.isRemote) {
            final DimensionType type = world.provider.getDimensionType();
            if (RTGAPI.isAllowedDimensionType(type)) {
                Logger.debug("Allowed DimensionType detected (ID:{}, Type:{}, Suffix:{}).. returning BiomeProviderRTG", type.getId(), type, type.getSuffix());
                return new BiomeProviderRTG(RTGWorld.getInstance(world));
            } else {
                Logger.debug("DimensionType not in whitelist (ID:{}, Type:{}, Suffix:{}).. returning BiomeProvider", type.getId(), type, type.getSuffix());
            }
        }
        return new BiomeProvider(world.getWorldInfo());
    }

    @Override
    public IChunkGenerator getChunkGenerator(World world, String generatorOptions)
    {
        if (!world.isRemote) {
            final DimensionType type = world.provider.getDimensionType();
            if (RTGAPI.isAllowedDimensionType(type)) {
                Logger.debug("Allowed DimensionType detected (ID:{}, Type:{}, Suffix:{}).. returning ChunkGeneratorRTG", type.getId(), type, type.getSuffix());
                return new ChunkGeneratorRTG(RTGWorld.getInstance(world));
            } else {
                Logger.debug("DimensionType not in whitelist (ID:{}, Type:{}, Suffix:{}).. returning ChunkGeneratorOverworld", type.getId(), type, type.getSuffix());
            }
        }
        final WorldInfo wi = world.getWorldInfo();
        return new ChunkGeneratorOverworld(world, wi.getSeed(), wi.isMapFeaturesEnabled(), wi.getGeneratorOptions());
    }

    @Override
    public float getCloudHeight() {
        // 扩展高度下 256 会卡在山腰里，跟着世界高度往上抬；原版高度时仍是 256。
        return Math.max(256F, SkyRailwaySupport.buildHeight() - 64F);
    }

    @Override
    public boolean isCustomizable() {
        return true;
    }

    @Override // Client-only
    public String getTranslationKey() {
        return "gui.createWorld.worldtypename";
    }

    @Override // Client-only; we make a proxied call here (no going back to SideOnly) so the dedicated server doesn't flip out with ClassNotFoundException
    public void onCustomizeButton(net.minecraft.client.Minecraft mc, net.minecraft.client.gui.GuiCreateWorld guiCreateWorld) {
        RTG.getProxy().displayCustomizeWorldScreen(guiCreateWorld);
    }
}
