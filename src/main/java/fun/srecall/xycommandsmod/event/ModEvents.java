package fun.srecall.xycommandsmod.event;

import fun.srecall.xycommandsmod.XYCommandsMod;
import fun.srecall.xycommandsmod.capability.CapabilityHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = XYCommandsMod.MODID)
public class ModEvents {
    // 用于在玩家死亡时临时存储数据，以便在重生后恢复
    private static final Map<UUID, CompoundTag> PLAYER_DEATH_DATA = new ConcurrentHashMap<>();

    @SubscribeEvent
    public static void onAttachCapabilitiesPlayer(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            if (!event.getObject().getCapability(CapabilityHandler.PLAYER_DATA).isPresent()) {
                event.addCapability(CapabilityHandler.PlayerDataProvider.IDENTIFIER, new CapabilityHandler.PlayerDataProvider());
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player) {
            player.getCapability(CapabilityHandler.PLAYER_DATA).ifPresent(data -> {
                CompoundTag nbt = data.serializeNBT();
                PLAYER_DEATH_DATA.put(player.getUUID(), nbt);
            });
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) {
            return;
        }

        Player originalPlayer = event.getOriginal();
        Player newPlayer = event.getEntity();
        CompoundTag savedData = PLAYER_DEATH_DATA.remove(originalPlayer.getUUID());

        if (savedData != null) {
            newPlayer.getCapability(CapabilityHandler.PLAYER_DATA).ifPresent(newData -> {
                newData.deserializeNBT(savedData);
                originalPlayer.getLastDeathLocation().ifPresent(deathLocation -> {
                    BlockPos deathPos = deathLocation.pos();
                    newData.setBack(deathPos, originalPlayer.level().dimension());
                });
            });
        }
    }

    @SubscribeEvent
    public static void onPlayerAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof Player targetPlayer)) {
            return;
        }

        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof Player attackerPlayer)) {
            return;
        }

        if (attackerPlayer.getUUID().equals(targetPlayer.getUUID())) {
            return;
        }

        attackerPlayer.getCapability(CapabilityHandler.PLAYER_DATA).ifPresent(attackerData -> {
            targetPlayer.getCapability(CapabilityHandler.PLAYER_DATA).ifPresent(targetData -> {
                if (!attackerData.isPvpEnabled() || !targetData.isPvpEnabled()) {
                    event.setCanceled(true);
                }
            });
        });
    }
}
