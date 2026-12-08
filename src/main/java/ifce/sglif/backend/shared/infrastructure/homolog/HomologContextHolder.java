package ifce.sglif.backend.shared.infrastructure.homolog;

import java.util.function.Supplier;

public final class HomologContextHolder {

    private static final ThreadLocal<Boolean> HOMOLOG_ACTIVE = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private HomologContextHolder() {
    }

    public static void setHomolog(boolean active) {
        if (active) {
            HOMOLOG_ACTIVE.set(Boolean.TRUE);
        } else {
            HOMOLOG_ACTIVE.remove();
        }
    }

    public static boolean isHomolog() {
        return Boolean.TRUE.equals(HOMOLOG_ACTIVE.get());
    }

    public static void clear() {
        HOMOLOG_ACTIVE.remove();
    }

    public static <T> T callInHomolog(Supplier<T> supplier) {
        boolean previous = isHomolog();
        setHomolog(true);
        try {
            return supplier.get();
        } finally {
            setHomolog(previous);
        }
    }

    public static void runInHomolog(Runnable runnable) {
        boolean previous = isHomolog();
        setHomolog(true);
        try {
            runnable.run();
        } finally {
            setHomolog(previous);
        }
    }
}
