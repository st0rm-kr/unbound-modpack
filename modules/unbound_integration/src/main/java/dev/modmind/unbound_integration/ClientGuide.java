package dev.modmind.unbound_integration;

import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Optional;
import java.util.UUID;
import static dev.modmind.unbound_integration.GuideNetwork.*;

/** 仅客户端主线程发送操作。true 只表示已发送；以服务端回传的新快照为准。 */
public final class ClientGuide {
    private static final Receiver receiver = new Receiver();
    private static volatile GuideModel.Snapshot latest;
    private ClientGuide() {}

    public static Optional<GuideModel.Snapshot> current() { return Optional.ofNullable(latest); }
    public static boolean refresh() { return send(Op.REFRESH, ""); }
    public static boolean opened() { return send(Op.OPEN, ""); }
    public static boolean track(String node) { return send(Op.TRACK, node); }
    public static boolean untrack() { return send(Op.TRACK, ""); }
    public static boolean claim(String node) { return send(Op.CLAIM, node); }

    private static boolean send(Op op, String id) {
        var view = latest;
        if (view == null || id == null) return false;
        if (!id.isEmpty() || op == Op.CLAIM) {
            var progress = view.find(id);
            if (progress == null || progress.status() == GuideModel.Status.HIDDEN
                    || op == Op.CLAIM && progress.status() != GuideModel.Status.READY) return false;
        }
        PacketDistributor.sendToServer(new Request(op,view.version(),view.token(),id));
        return true;
    }

    static void receive(UUID self, Part part) {
        var complete = receiver.accept(self,part);
        if (complete != null) latest = complete;
    }

    static void clear() {
        receiver.clear();
        latest = null;
    }
}
