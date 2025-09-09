package fun.srecall.xycommandsmod.config;

import fun.srecall.xycommandsmod.XYCommandsMod;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = XYCommandsMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static class CommandConfig {
        public final ForgeConfigSpec.BooleanValue enabled;
        public final ForgeConfigSpec.IntValue cooldown;
        public final ForgeConfigSpec.BooleanValue enableTpToPos;

        public CommandConfig(ForgeConfigSpec.Builder builder, String commandName, String comment, boolean defaultEnabled, int defaultCooldown) {
            builder.comment(comment).push(commandName);
            enabled = builder.comment("是否启用 /xy " + commandName + " 命令。")
                    .define("enabled", defaultEnabled);
            cooldown = builder.comment("命令 /xy " + commandName + " 的冷却时间（单位：秒）。")
                    .defineInRange("cooldown", defaultCooldown, 0, Integer.MAX_VALUE);

            if ("tp".equals(commandName)) {
                this.enableTpToPos = builder.comment("是否启用 /xy tp <坐标> 命令。")
                        .define("enableTpToPos", false);
            } else {
                this.enableTpToPos = null;
            }

            builder.pop();
        }
    }

    public static final CommandConfig ZS_CONFIG;
    public static final CommandConfig SETHOME_CONFIG;
    public static final CommandConfig HOME_CONFIG;
    public static final CommandConfig BACK_CONFIG;
    public static final CommandConfig TP_CONFIG;
    public static final CommandConfig PVP_CONFIG;
    public static final CommandConfig TPA_CONFIG;

    static {
        BUILDER.comment("XYToolMod 命令设置").push("commands");

        ZS_CONFIG = new CommandConfig(BUILDER, "zs", "关于自杀命令 (/xy zs) 的设置。", true, 15);
        SETHOME_CONFIG = new CommandConfig(BUILDER, "sethome", "关于设置家命令 (/xy sethome) 的设置。", true, 15);
        HOME_CONFIG = new CommandConfig(BUILDER, "home", "关于回家命令 (/xy home) 的设置。", true, 15);
        BACK_CONFIG = new CommandConfig(BUILDER, "back", "关于返回上一个地点命令 (/xy back) 的设置。", true, 15);
        TP_CONFIG = new CommandConfig(BUILDER, "tp", "关于直接传送命令 (/xy tp) 的设置。", false, 15);
        PVP_CONFIG = new CommandConfig(BUILDER, "pvp", "关于开关PVP命令 (/xy pvp) 的设置。", true, 30);
        TPA_CONFIG = new CommandConfig(BUILDER, "tpa", "关于请求传送命令 (/xy tpa) 的设置。", true, 15);

        BUILDER.pop();
        SPEC = BUILDER.build();
    }

    public static final ForgeConfigSpec SPEC;
}
