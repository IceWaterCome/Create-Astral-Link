package io.github.icewatercome.astrallink;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Common config: rates of the oxygen machines. Stress impacts are fixed in {@link ModContent}. */
public final class AstralLinkConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue VENTILATOR_BLOCKS_PER_RPM;
    public static final ModConfigSpec.IntValue VENTILATOR_BLOCKS_PER_MB;
    public static final ModConfigSpec.DoubleValue CHARGER_MB_PER_RPM;
    public static final ModConfigSpec.DoubleValue SEPARATOR_RPM_PER_MB;
    public static final ModConfigSpec.IntValue SEPARATOR_WATER_PER_OXYGEN;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("ventilator");
        VENTILATOR_BLOCKS_PER_RPM = builder
                .comment("Blocks an oxygen ventilator can fill per RPM. Ad Astra's maxDistributionBlocks still caps it.")
                .defineInRange("blocksPerRpm", 24.0, 0.1, 1000.0);
        VENTILATOR_BLOCKS_PER_MB = builder
                .comment("Filled blocks that cost 1 mB of oxygen a tick (at least 1 mB a tick is always used).")
                .defineInRange("blocksPerMb", 1500, 1, 1000000);
        builder.pop();
        builder.push("charger");
        CHARGER_MB_PER_RPM = builder
                .comment("Oxygen in mB a tick an oxygen charger moves per RPM.")
                .defineInRange("mbPerRpm", 0.125, 0.001, 100.0);
        builder.pop();
        builder.push("separator");
        SEPARATOR_RPM_PER_MB = builder
                .comment("RPM a water separator needs to make 1 mB of oxygen a tick.")
                .defineInRange("rpmPerMb", 64.0, 0.1, 100000.0);
        SEPARATOR_WATER_PER_OXYGEN = builder
                .comment("Water in mB used for 1 mB of oxygen.")
                .defineInRange("waterPerOxygen", 25, 1, 1000);
        builder.pop();
        SPEC = builder.build();
    }

    private AstralLinkConfig() {}
}
