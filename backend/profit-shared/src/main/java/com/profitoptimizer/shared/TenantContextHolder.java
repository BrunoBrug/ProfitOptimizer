package com.profitoptimizer.shared;

public final class TenantContextHolder {

    private static final ThreadLocal<Long> ORG_ID = new ThreadLocal<>();

    private TenantContextHolder() {}

    public static void set(Long orgId) {
        ORG_ID.set(orgId);
    }

    public static Long get() {
        return ORG_ID.get();
    }

    public static void clear() {
        ORG_ID.remove();
    }

    public static boolean isSet() {
        return ORG_ID.get() != null;
    }
}
