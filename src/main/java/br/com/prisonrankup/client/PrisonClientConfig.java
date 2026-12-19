package br.com.prisonrankup.client;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class PrisonClientConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue HUD_SIZE;
    static {
        var builder=new ModConfigSpec.Builder();
        HUD_SIZE=builder.comment("HUD size: 0 = compact auto, 1 = small, 2 = medium, 3 = large. Ctrl+H cycles it without changing menu scale.").defineInRange("hudSize",0,0,3);
        SPEC=builder.build();
    }
}
