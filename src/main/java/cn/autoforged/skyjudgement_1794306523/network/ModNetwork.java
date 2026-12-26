package cn.autoforged.skyjudgement_1794306523.network;

import cn.autoforged.skyjudgement_1794306523.SkyJudgementMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

/**
 * 极简网络通道：同步处刑仪式的「世界染色着色器开关」「镜头偏移」，
 * 以及暴怒断剑的「右上角杀敌数 HUD」「大招闪黑」。
 */
public final class ModNetwork {
    private static final String PROTOCOL = "5";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(SkyJudgementMod.MOD_ID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private ModNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(0, RitualSyncPacket.class,
                RitualSyncPacket::encode, RitualSyncPacket::decode, RitualSyncPacket::handle);
        CHANNEL.registerMessage(1, FuryHudPacket.class,
                FuryHudPacket::encode, FuryHudPacket::decode, FuryHudPacket::handle);
        CHANNEL.registerMessage(2, FuryFlashPacket.class,
                FuryFlashPacket::encode, FuryFlashPacket::decode, FuryFlashPacket::handle);
        CHANNEL.registerMessage(3, SpearActionPacket.class,
                SpearActionPacket::encode, SpearActionPacket::decode, SpearActionPacket::handle);
        CHANNEL.registerMessage(4, SpearStatePacket.class,
                SpearStatePacket::encode, SpearStatePacket::decode, SpearStatePacket::handle);
        CHANNEL.registerMessage(5, CutsceneCameraPacket.class,
                CutsceneCameraPacket::encode, CutsceneCameraPacket::decode, CutsceneCameraPacket::handle);
    }

    /**
     * 破限演出运镜：mode 1 = 以 (x,y,z) 为中心、半径 radius、高度 height、角度 angle 环绕；
     * mode 0 = 回到玩家视角。
     */
    public static void sendCutsceneCamera(ServerPlayer player, int mode,
                                          double x, double y, double z,
                                          double angle, double radius, double height) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new CutsceneCameraPacket(mode, x, y, z, angle, radius, height));
    }

    public static void sendSpearState(ServerPlayer player, int state) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SpearStatePacket(state));
    }

    public static void sendFuryHud(ServerPlayer player, int kills, boolean visible) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new FuryHudPacket(kills, visible));
    }

    public static void sendBlackFlash(ServerPlayer player, int ticks) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new FuryFlashPacket(ticks));
    }

    public static void sendOverlay(ServerPlayer player, boolean active) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new RitualSyncPacket(active, 0, 0.0D, 0.0D, 0.0D));
    }

    /**
     * cameraMode: 1 = 运镜到目标偏移位置（世界坐标偏移），0 = 回到玩家原视角。
     */
    public static void sendCamera(ServerPlayer player, int cameraMode, double x, double y, double z) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new RitualSyncPacket(false, cameraMode, x, y, z));
    }

    public static final class FuryHudPacket {
        private final int kills;
        private final boolean visible;

        public FuryHudPacket(int kills, boolean visible) {
            this.kills = kills;
            this.visible = visible;
        }

        public static void encode(FuryHudPacket packet, FriendlyByteBuf buf) {
            buf.writeInt(packet.kills);
            buf.writeBoolean(packet.visible);
        }

        public static FuryHudPacket decode(FriendlyByteBuf buf) {
            return new FuryHudPacket(buf.readInt(), buf.readBoolean());
        }

        public static void handle(FuryHudPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> cn.autoforged.skyjudgement_1794306523.client.ClientFuryHud
                            .acceptHud(packet.kills, packet.visible)));
            context.setPacketHandled(true);
        }
    }

    public static final class FuryFlashPacket {
        private final int ticks;

        public FuryFlashPacket(int ticks) {
            this.ticks = ticks;
        }

        public static void encode(FuryFlashPacket packet, FriendlyByteBuf buf) {
            buf.writeVarInt(packet.ticks);
        }

        public static FuryFlashPacket decode(FriendlyByteBuf buf) {
            return new FuryFlashPacket(buf.readVarInt());
        }

        public static void handle(FuryFlashPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> cn.autoforged.skyjudgement_1794306523.client.ClientFuryHud
                            .acceptFlash(packet.ticks)));
            context.setPacketHandled(true);
        }
    }

    public static final class RitualSyncPacket {
        private final boolean overlay;
        private final int cameraMode;
        private final double offsetX;
        private final double offsetY;
        private final double offsetZ;

        public RitualSyncPacket(boolean overlay, int cameraMode, double offsetX, double offsetY, double offsetZ) {
            this.overlay = overlay;
            this.cameraMode = cameraMode;
            this.offsetX = offsetX;
            this.offsetY = offsetY;
            this.offsetZ = offsetZ;
        }

        public static void encode(RitualSyncPacket packet, FriendlyByteBuf buf) {
            buf.writeBoolean(packet.overlay);
            buf.writeByte(packet.cameraMode);
            buf.writeDouble(packet.offsetX);
            buf.writeDouble(packet.offsetY);
            buf.writeDouble(packet.offsetZ);
        }

        public static RitualSyncPacket decode(FriendlyByteBuf buf) {
            return new RitualSyncPacket(buf.readBoolean(), buf.readByte(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble());
        }

        public static void handle(RitualSyncPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> cn.autoforged.skyjudgement_1794306523.client.ClientRitualOverlay.accept(
                            packet.overlay, packet.cameraMode,
                            packet.offsetX, packet.offsetY, packet.offsetZ)));
            context.setPacketHandled(true);
        }
    }

    /**
     * 客户端 -> 服务端：懒惰之枪的按键动作。
     * action: 0 = 长按左键切换（召唤/收回），1 = 飞行模式下短按左键投出，
     * 2 = 飞行模式下按下右键开始瞄准，3 = 松开右键发动大招。
     */
    public static final class SpearActionPacket {
        private final int action;

        public SpearActionPacket(int action) {
            this.action = action;
        }

        public static void encode(SpearActionPacket packet, FriendlyByteBuf buf) {
            buf.writeVarInt(packet.action);
        }

        public static SpearActionPacket decode(FriendlyByteBuf buf) {
            return new SpearActionPacket(buf.readVarInt());
        }

        public static void handle(SpearActionPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer sender = context.getSender();
                if (sender != null) {
                    cn.autoforged.skyjudgement_1794306523.ability.LazynessSpearManager
                            .handleAction(sender, packet.action);
                }
            });
            context.setPacketHandled(true);
        }
    }

    /** 服务端 -> 客户端：破限演出运镜（环绕 / 复位）。 */
    public static final class CutsceneCameraPacket {
        private final int mode;
        private final double x;
        private final double y;
        private final double z;
        private final double angle;
        private final double radius;
        private final double height;

        public CutsceneCameraPacket(int mode, double x, double y, double z,
                                    double angle, double radius, double height) {
            this.mode = mode;
            this.x = x;
            this.y = y;
            this.z = z;
            this.angle = angle;
            this.radius = radius;
            this.height = height;
        }

        public static void encode(CutsceneCameraPacket packet, FriendlyByteBuf buf) {
            buf.writeVarInt(packet.mode);
            buf.writeDouble(packet.x);
            buf.writeDouble(packet.y);
            buf.writeDouble(packet.z);
            buf.writeDouble(packet.angle);
            buf.writeDouble(packet.radius);
            buf.writeDouble(packet.height);
        }

        public static CutsceneCameraPacket decode(FriendlyByteBuf buf) {
            return new CutsceneCameraPacket(buf.readVarInt(), buf.readDouble(), buf.readDouble(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble());
        }

        public static void handle(CutsceneCameraPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> cn.autoforged.skyjudgement_1794306523.client.ClientLimitBreakCutscene
                            .accept(packet.mode, packet.x, packet.y, packet.z,
                                    packet.angle, packet.radius, packet.height)));
            context.setPacketHandled(true);
        }
    }

    /**
     * 服务端 -> 客户端：懒惰之枪状态。0 = 未激活，1 = 飞行/悬浮模式，2 = 瞄准中。
     */
    public static final class SpearStatePacket {
        private final int state;

        public SpearStatePacket(int state) {
            this.state = state;
        }

        public static void encode(SpearStatePacket packet, FriendlyByteBuf buf) {
            buf.writeVarInt(packet.state);
        }

        public static SpearStatePacket decode(FriendlyByteBuf buf) {
            return new SpearStatePacket(buf.readVarInt());
        }

        public static void handle(SpearStatePacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> cn.autoforged.skyjudgement_1794306523.client.ClientSpearController
                            .acceptState(packet.state)));
            context.setPacketHandled(true);
        }
    }
}
