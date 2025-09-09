package fun.srecall.xycommandsmod.manager;

import fun.srecall.xycommandsmod.XYCommandsMod;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 用于管理待处理的 TPA 请求，包含超时和独占逻辑。
 * 通过监听服务器Tick事件主动处理过期请求。
 */
public class TpaManager {

    public static final int REQUEST_TIMEOUT_SECONDS = 30;
    private static final Map<UUID, TpaRequest> PENDING_REQUESTS = new ConcurrentHashMap<>();

    private static class TpaRequest {
        private final UUID requesterUuid;
        private final long creationTimestamp;

        public TpaRequest(UUID requesterUuid) {
            this.requesterUuid = requesterUuid;
            this.creationTimestamp = System.currentTimeMillis();
        }

        public boolean isExpired() {
            long timeoutMillis = REQUEST_TIMEOUT_SECONDS * 1000L;
            return (System.currentTimeMillis() - creationTimestamp) > timeoutMillis;
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && XYCommandsMod.server.getTickCount() % 20 == 0) {
            Iterator<Map.Entry<UUID, TpaRequest>> iterator = PENDING_REQUESTS.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<UUID, TpaRequest> entry = iterator.next();
                if (entry.getValue().isExpired()) {
                    notifyRequestExpired(entry.getKey(), entry.getValue().requesterUuid);
                    iterator.remove();
                }
            }
        }
    }

    private static void notifyRequestExpired(UUID targetUuid, UUID requesterUuid) {
        ServerPlayer requester = XYCommandsMod.server.getPlayerList().getPlayer(requesterUuid);
        ServerPlayer target = XYCommandsMod.server.getPlayerList().getPlayer(targetUuid);

        Component requesterName = (requester != null) ? requester.getDisplayName() : Component.literal("一位玩家");
        Component targetName = (target != null) ? target.getDisplayName() : Component.literal("一位玩家");

        if (target != null) {
            target.sendSystemMessage(Component.literal("来自 ").append(requesterName).append(" 的传送请求已过期。"));
        }
        if (requester != null) {
            requester.sendSystemMessage(Component.literal("你向 ").append(targetName).append(" 发送的传送请求已过期。"));
        }
    }

    public static boolean addRequest(ServerPlayer requester, ServerPlayer target) {
        if (PENDING_REQUESTS.containsKey(target.getUUID())) {
            return false;
        }
        PENDING_REQUESTS.put(target.getUUID(), new TpaRequest(requester.getUUID()));
        return true;
    }

    public static void removeRequest(UUID targetUuid) {
        PENDING_REQUESTS.remove(targetUuid);
    }

    @Nullable
    public static UUID getRequester(UUID targetUuid) {
        TpaRequest request = PENDING_REQUESTS.get(targetUuid);
        return request != null ? request.requesterUuid : null;
    }
}
