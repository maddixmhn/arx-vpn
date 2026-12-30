package app.msx.analytics;

import java.util.ArrayList;
import java.util.List;

public final class AnalyticsQaConsentGateTest {
    private static final class MemoryStore implements ConsentGate.Store {
        boolean granted;
        boolean writable = true;
        MemoryStore(boolean granted) { this.granted = granted; }
        public boolean granted() { return granted; }
        public boolean save(boolean value) {
            if (!writable) return false;
            granted = value;
            return true;
        }
    }
    private static final class FakeBackend implements ConsentGate.Backend {
        boolean enabled;
        boolean failEnable;
        int resets;
        final List<String> calls = new ArrayList<>();
        public void enable() {
            calls.add("enable");
            if (failEnable) throw new IllegalStateException("fixture failure");
            enabled = true;
        }
        public void disableAndReset() {
            calls.add("disableAndReset");
            enabled = false;
            resets++;
        }
    }
    private static void check(boolean result, String msg) {
        if (!result) throw new AssertionError(msg);
    }
    public static void main(String[] args) {
        MemoryStore absent = new MemoryStore(false);
        ConsentGate gate = new ConsentGate(absent, () -> { throw new AssertionError("Initialized without consent"); });
        check(gate.restore() && !gate.isEnabled(), "Default off must not initialize backend");
        check(gate.setAllowed(false), "Refusing analytics must be a no-op");

        MemoryStore store = new MemoryStore(false);
        FakeBackend backend = new FakeBackend();
        gate = new ConsentGate(store, () -> backend);
        check(gate.setAllowed(true) && gate.isEnabled() && store.granted && backend.enabled, "Explicit opt-in enables and persists consent");
        check(gate.setAllowed(false) && !gate.isEnabled() && !store.granted && !backend.enabled && backend.resets == 1, "Withdrawal disables, resets local SDK state and persists denial");
        ConsentGate restored = new ConsentGate(store, () -> { throw new AssertionError("Disabled state initialized backend"); });
        check(restored.restore() && !restored.isEnabled(), "Revoked consent must survive restart");

        MemoryStore failStore = new MemoryStore(false);
        failStore.writable = false;
        gate = new ConsentGate(failStore, () -> { throw new AssertionError("Persistence failure initialized backend"); });
        check(!gate.setAllowed(true) && !gate.isEnabled(), "Failure to persist consent fails closed");

        MemoryStore enableFails = new MemoryStore(false);
        FakeBackend faulty = new FakeBackend();
        faulty.failEnable = true;
        gate = new ConsentGate(enableFails, () -> faulty);
        check(!gate.setAllowed(true) && !gate.isEnabled() && !enableFails.granted && faulty.resets == 1, "Backend failure resets and revokes consent");

        MemoryStore accepted = new MemoryStore(true);
        FakeBackend resumed = new FakeBackend();
        gate = new ConsentGate(accepted, () -> resumed);
        check(gate.restore() && gate.isEnabled() && resumed.enabled, "Previously explicit consent restores on the separate QA install");
        accepted.writable = false;
        check(!gate.setAllowed(false) && !gate.isEnabled() && !resumed.enabled && resumed.resets == 1, "Disable backend even if persistence fails; report failure");
        System.out.println("PASS six consent scenarios");
    }
}
