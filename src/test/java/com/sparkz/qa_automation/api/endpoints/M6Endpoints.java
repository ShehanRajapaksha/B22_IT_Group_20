package com.sparkz.qa_automation.api.endpoints;

/**
 * API endpoint paths for Module 6 (M6) Client Catalog, Plant Details,
 * Buy Plant, and My Purchases automation scenarios.
 */
public final class M6Endpoints {

    // Auth endpoints
    public static final String ADMIN_LOGIN = "/api/admin/auth/login";
    public static final String CLIENT_LOGIN = "/api/client/public/auth/login";
    public static final String CLIENT_REGISTER = "/api/client/public/auth/register";

    // Client public catalog endpoints
    public static final String CLIENT_PUBLIC_PLANTS = "/api/client/public/plants";
    public static final String CLIENT_PUBLIC_PLANT_BY_ID = "/api/client/public/plants/{id}";
    public static final String CLIENT_PUBLIC_CATEGORIES = "/api/client/public/categories";

    // Client protected purchase endpoints
    public static final String CLIENT_PURCHASES = "/api/client/purchases";
    public static final String CLIENT_PLANT_BUY_INFO = "/api/client/plants/{id}/buy-info";

    // Admin setup & verification endpoints
    public static final String ADMIN_CATEGORIES = "/api/admin/categories";
    public static final String ADMIN_PLANTS = "/api/admin/plants";
    public static final String ADMIN_PLANT_BY_ID = "/api/admin/plants/{id}";
    public static final String ADMIN_SALES = "/api/admin/sales";
    public static final String ADMIN_SALE_BY_ID = "/api/admin/sales/{id}";
    public static final String ADMIN_USERS = "/api/admin/users";

    private M6Endpoints() {
    }
}

