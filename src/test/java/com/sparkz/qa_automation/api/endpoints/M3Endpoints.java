package com.sparkz.qa_automation.api.endpoints;

/**
 * API endpoint paths for Module 3 (M3) Admin Plant Management tests.
 */
public final class M3Endpoints {

    public static final String ADMIN_LOGIN = "/api/admin/auth/login";

    public static final String ADMIN_CATEGORIES = "/api/admin/categories";
    public static final String ADMIN_CATEGORIES_MAIN = "/api/admin/categories/main";
    public static final String ADMIN_CATEGORIES_SUB = "/api/admin/categories/sub";

    public static final String ADMIN_PLANTS = "/api/admin/plants";
    public static final String ADMIN_PLANT_BY_ID = "/api/admin/plants/{id}";

    public static final String ADMIN_SALES = "/api/admin/sales";
    public static final String ADMIN_SALE_BY_ID = "/api/admin/sales/{id}";

    private M3Endpoints() {
    }
}
