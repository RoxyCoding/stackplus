package chihalu.stackplus;

/** ローカル設定を保持したまま、接続先のルールだけを一時的に適用する。 */
final class StackRuleSession {
    private volatile StackRules local;
    private volatile StackRules active;
    private volatile boolean remote;
    private boolean pendingBroadcast;

    StackRuleSession(StackRules local) {
        this.local = local;
        this.active = local;
    }

    StackRules local() {
        return local;
    }

    // 同期待ちと未導入サーバーでは、元のゲームや他のMODの上限に任せる。
    StackRules active() {
        return active;
    }

    boolean isRemote() {
        return remote;
    }

    synchronized void beginRemoteSession() {
        active = null;
        remote = true;
        pendingBroadcast = false;
    }

    synchronized void acceptServerRules(StackRules rules) {
        if (remote) {
            active = rules;
        }
    }

    synchronized void endRemoteSession() {
        active = local;
        remote = false;
    }

    synchronized void updateLocal(StackRules rules) {
        if (remote || local.equals(rules)) {
            return;
        }
        local = rules;
        active = rules;
        pendingBroadcast = true;
    }

    // 同じティック内に複数の設定が更新された場合は最後の状態だけを送る。
    synchronized void requestBroadcast() {
        if (!remote) {
            pendingBroadcast = true;
        }
    }

    synchronized StackRules pollBroadcast() {
        if (!pendingBroadcast) {
            return null;
        }
        pendingBroadcast = false;
        return local;
    }
}
