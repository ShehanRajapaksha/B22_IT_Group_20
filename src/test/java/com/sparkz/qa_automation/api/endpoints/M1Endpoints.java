package com.sparkz.qa_automation.api.endpoints;

/**
 * API endpoint paths for Module 1 (M1) security, authorization, health, and dashboard tests.
 */
public final class M1Endpoints {

    // Auth endpoints
    public static final String ADMIN_LOGIN = "/api/admin/auth/login";
    public static final String CLIENT_LOGIN = "/api/client/public/auth/login";
    public static final String CLIENT_REGISTER = "/api/client/public/auth/register";

    // Health endpoint
    public static final String HEALTH = "/api/health";

    // Admin endpoints
    public static final String ADMIN_DASHBOARD_SUMMARY = "/api/admin/dashboard/summary";
    public static final String ADMIN_USERS = "/api/admin/users";
    public static final String ADMIN_USER_DEACTIVATE = "/api/admin/users/{id}/deactivate";
    public static final String ADMIN_USER_ACTIVATE = "/api/admin/users/{id}/activate";
    public static final String ADMIN_CATEGORIES = "/api/admin/categories";
    public static final String ADMIN_PLANTS = "/api/admin/plants";
    public static final String ADMIN_PLANT_BY_ID = "/api/admin/plants/{id}";
    public static final String ADMIN_SALES = "/api/admin/sales";

    // Client protected endpoints
    public static final String CLIENT_ME = "/api/client/me";
    public static final String CLIENT_PURCHASES = "/api/client/purchases";

    // Client public endpoints
    public static final String CLIENT_PUBLIC_PLANTS = "/api/client/public/plants";
    public static final String CLIENT_PUBLIC_CATEGORIES = "/api/client/public/categories";

    private M1Endpoints() {
    }
}
