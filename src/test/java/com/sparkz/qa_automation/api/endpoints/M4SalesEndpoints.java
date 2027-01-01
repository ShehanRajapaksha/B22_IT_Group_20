package com.sparkz.qa_automation.api.endpoints;

public final class M4SalesEndpoints {

    public static final String ADMIN_LOGIN = "/api/admin/auth/login";
    public static final String ADMIN_SALES = "/api/admin/sales";
    public static final String ADMIN_SALE_BY_ID = ADMIN_SALES + "/{id}";
    public static final String ADMIN_IN_STOCK_PLANTS = "/api/admin/plants/in-stock";

    private M4SalesEndpoints() {
    }
}
