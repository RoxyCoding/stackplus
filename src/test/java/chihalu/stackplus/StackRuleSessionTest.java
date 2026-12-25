package chihalu.stackplus;

import com.google.gson.JsonParser;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;

final class StackRuleSessionTest {
    static void run() {
        checkVersionRequirement();
        StackRules local = new StackRules(1_000, Map.of("minecraft:stone", 90), Map.of(), Set.of(), Set.of());
        StackRules server = new StackRules(256, Map.of("minecraft:dirt", 32), Map.of("minecraft:potion#AQ", 8),
                Set.of("minecraft:ender_pearl"), Set.of("minecraft:stone"));

        StackRuleSession host = new StackRuleSession(server);
        StackRuleSession first = new StackRuleSession(local);
        StackRuleSession second = new StackRuleSession(local);
        for (StackRuleSession guest : new StackRuleSession[]{first, second}) {
            guest.beginRemoteSession();
            check(null, guest.active());
            guest.acceptServerRules(StackRules.decode(host.local().encode()));
            check(server, guest.active());
            check(local, guest.local());
        }

        // 表示設定の保存では再送せず、同じティックのルール変更だけをまとめる。
        host.updateLocal(StackRules.decode(server.encode()));
        check(null, host.pollBroadcast());
        host.updateLocal(local);
        StackRules changed = new StackRules(128, Map.of(), Map.of(), Set.of(), Set.of());
        host.updateLocal(changed);
        String update = host.pollBroadcast().encode();
        check(null, host.pollBroadcast());
        first.acceptServerRules(StackRules.decode(update));
        second.acceptServerRules(StackRules.decode(update));
        check(changed, first.active());
        check(changed, second.active());
        first.updateLocal(changed);
        check(local, first.local());
        check(null, first.pollBroadcast());

        // 切断後は元のルールに戻り、遅れて届いたパケットや次の未導入サーバーに引き継がない。
        first.endRemoteSession();
        first.acceptServerRules(server);
        check(local, first.active());
        first.beginRemoteSession();
        check(null, first.active());
        first.endRemoteSession();
        check(local, first.active());
        first.beginRemoteSession();
        first.acceptServerRules(StackRules.decode(host.local().encode()));
        check(changed, first.active());
        check(changed, second.active());

        // 既存の設定キーを読み込み、表示設定を同期データに含めない。
        Properties saved = server.properties();
        saved.setProperty("displayMode", "99plus");
        saved.setProperty("stackLimit", "512");
        StackRules restarted = StackRules.load(saved);
        check(512, restarted.stackLimit());
        check(32, restarted.itemStackLimits().get("minecraft:dirt"));
        check(null, restarted.properties().getProperty("displayMode"));
        check(restarted, StackRules.decode(restarted.encode()));
        check(1_000, StackRules.load(new Properties()).stackLimit());
    }

    private static void checkVersionRequirement() {
        try (var input = StackRuleSessionTest.class.getResourceAsStream("/fabric.mod.json");
             var reader = new InputStreamReader(Objects.requireNonNull(input), StandardCharsets.UTF_8)) {
            var metadata = JsonParser.parseReader(reader).getAsJsonObject();
            var protocol = metadata.getAsJsonObject("custom").getAsJsonObject("fabric:mod_protocol_v1");
            String version = metadata.get("version").getAsString();
            String requirement = protocol.get("require_client").getAsString();
            check("=" + version, requirement);
            var predicate = VersionPredicate.parse(requirement);
            check(true, predicate.test(Version.parse(version)));
            check(false, predicate.test(Version.parse("3.1.4")));
            check(false, protocol.has("require_server"));
        } catch (Exception exception) {
            throw new AssertionError("StackPlus protocol check failed", exception);
        }
    }

    private static void check(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError("expected=" + expected + ", actual=" + actual);
        }
    }
}
