package app.msx.analytics;

/** Vendor-independent opt-in gate, present only in the isolated QA variant. */
public final class ConsentGate {
    public interface Store {
        boolean granted();
        boolean save(boolean value);
    }
    public interface Backend {
        void enable();
        void disableAndReset();
    }
    public interface BackendFactory {
        Backend create();
    }
    private final Store store;
    private final BackendFactory factory;
    private Backend backend;
    private boolean enabled;

    public ConsentGate(Store store, BackendFactory factory) {
        this.store = store;
        this.factory = factory;
    }

    public synchronized boolean isEnabled() {
        return enabled;
    }

    public synchronized boolean restore() {
        try {
            return !store.granted() || setAllowed(true);
        } catch (RuntimeException failure) {
            return false;
        }
    }

    public synchronized boolean setAllowed(boolean allow) {
        if (!allow) return revoke();
        if (enabled) return true;
        try {
            if (!store.save(true)) return false;
            if (backend == null) backend = factory.create();
            backend.enable();
            enabled = true;
            return true;
        } catch (RuntimeException failure) {
            revoke();
            return false;
        }
    }

    private boolean revoke() {
        enabled = false;
        boolean persisted = false;
        try {
            persisted = store.save(false);
        } catch (RuntimeException ignored) { }
        // Never skip disabling/resetting the SDK because a local write failed.
        boolean stopped = true;
        if (backend != null) {
            try {
                backend.disableAndReset();
            } catch (RuntimeException failure) {
                stopped = false;
            }
        }
        return persisted && stopped;
    }
}
