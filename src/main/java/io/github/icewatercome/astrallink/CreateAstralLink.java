package io.github.icewatercome.astrallink;

import com.mojang.logging.LogUtils;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

/**
 * Links Create with Ad Astra.
 *
 * <p>Oxygen machines: three kinetic blocks that attach to a Create fluid tank holding oxygen, the
 * way a steam engine attaches to a boiler (see the {@code oxygen} package). The ventilator fills a
 * sealed room with oxygen, the charger fills space suits and gas tanks, and the separator makes
 * oxygen from water.
 *
 * <p>Steel: two brick multiblocks without screens (see the {@code furnace} package). The coke oven
 * turns coal into coal coke and creosote oil, the blast furnace turns iron and coal coke into Ad
 * Astra's steel.
 */
@Mod(CreateAstralLink.MOD_ID)
public final class CreateAstralLink {
    public static final String MOD_ID = "create_astral_link";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CreateAstralLink(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, AstralLinkConfig.SPEC);
        ModContent.init(modBus);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            io.github.icewatercome.astrallink.client.ClientSetup.init(modBus);
        }
    }
}
