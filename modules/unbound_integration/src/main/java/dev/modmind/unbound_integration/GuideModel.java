package dev.modmind.unbound_integration;

import java.util.List;
import java.util.UUID;

/** 开拓客户端只读模型。前置边由 requires 指向当前节点，目标进度按 goals 同序排列。 */
public final class GuideModel {
    private GuideModel() {}
    public static final String FINALE = "unbound.horizon";

    public record Chapter(String id, String title, String icon, String color, int x, int y) {}
    public record Goal(String type, String id, long count, String subject) {}
    public record Reward(String type, String id, long amount) {}
    public record Link(String type, String id) {}

    public record Node(String id, String chapter, String title, String description, String icon, int x, int y,
                       String scope, String category, boolean milestone, boolean hidden, List<Goal> reveal,
                       List<String> requires, String mode, List<Goal> goals, List<Reward> rewards, List<Link> links) {
        public Node {
            reveal = List.copyOf(reveal);
            requires = List.copyOf(requires);
            goals = List.copyOf(goals);
            rewards = List.copyOf(rewards);
            links = List.copyOf(links);
        }

        public List<String> dependencies() { return requires; }
    }

    public enum Status { HIDDEN, LOCKED, ACTIVE, READY, COMPLETE }
    public record Progress(Node node, Status status, List<Long> counts, boolean claimed) {
        public Progress { counts = List.copyOf(counts); }
        public boolean achieved() { return status == Status.READY || status == Status.COMPLETE; }
    }

    /** token 随连接及成功重载更新。opened 仅在实际进入开拓后置位。 */
    public record Snapshot(UUID player, UUID token, int version, boolean opened, String tracked,
                           List<Chapter> chapters, List<Progress> nodes) {
        public Snapshot {
            chapters = List.copyOf(chapters);
            nodes = List.copyOf(nodes);
        }
        public Progress find(String id) {
            for (Progress p : nodes) if (p.node().id().equals(id)) return p;
            return null;
        }
    }
}
