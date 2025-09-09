package fun.srecall.xycommandsmod;

import com.mojang.logging.LogUtils;
import fun.srecall.xycommandsmod.capability.CapabilityHandler;
import fun.srecall.xycommandsmod.command.ModCommands;
import fun.srecall.xycommandsmod.config.ModConfig;
import fun.srecall.xycommandsmod.manager.TpaManager;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(XYCommandsMod.MODID)
public class XYCommandsMod {

    public static final String MODID = "xycommands";
    private static final Logger LOGGER = LogUtils.getLogger();
    public static MinecraftServer server;

    public XYCommandsMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        // 注册Capability
        modEventBus.addListener(CapabilityHandler::register);

        // 注册配置文件
        ModLoadingContext.get().registerConfig(Type.COMMON, ModConfig.SPEC, "XYMod/xycommands.toml");

        // 注册事件监听器
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(TpaManager.class);
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        server = event.getServer();
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        ModCommands.register(event.getDispatcher());
    }
}
