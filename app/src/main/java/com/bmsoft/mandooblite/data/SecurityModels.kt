package com.bmsoft.mandooblite.data

enum class UserRole(val key: String, val labelAr: String, val labelEn: String) {
    ADMIN("admin", "مدير (كامل الصلاحيات)", "Administrator (Full Access)"),
    LIMITED("rep", "مستخدم (صلاحيات محدودة)", "Limited User");

    companion object {
        fun fromKey(key: String?): UserRole =
            if (key.equals("admin", ignoreCase = true)) ADMIN else LIMITED
    }
}

enum class AppPermission(
    val key: String,
    val labelAr: String,
    val labelEn: String
) {
    CREATE_SALES("create_sales", "إنشاء فواتير البيع والمرتجع", "Sales & Return Invoices"),
    MANAGE_CUSTOMERS("manage_customers", "العملاء والتحصيل والتقييم", "Customers & Collections"),
    MANAGE_PRODUCTS("manage_products", "الأسعار والمخزون والتحويل", "Products & Stock Transfer"),
    MANAGE_SUPPLIERS("manage_suppliers", "الموردين وفواتير الشراء", "Suppliers & Purchases"),
    MANAGE_VOUCHERS("manage_vouchers", "السندات والمصروفات", "Vouchers & Expenses"),
    VIEW_LEDGER("view_ledger", "سجل العمليات وتعديل القيود", "Operations Ledger & Edits"),
    VIEW_REPORTS("view_reports", "التقارير وميزان المراجعة", "Reports & Trial Balance"),
    MANAGE_BACKUP_SETTINGS("manage_backup", "النسخ الاحتياطي وإعدادات النظام", "Backup & System Settings");

    companion object {
        val DEFAULT_LIMITED: Set<AppPermission> = setOf(
            CREATE_SALES,
            MANAGE_CUSTOMERS,
            MANAGE_VOUCHERS
        )

        fun parseSet(raw: String?): Set<AppPermission> {
            if (raw.isNullOrBlank()) return emptySet()
            return raw.split(",")
                .map { it.trim() }
                .mapNotNull { key -> entries.find { it.key == key } }
                .toSet()
        }

        fun serializeSet(perms: Set<AppPermission>): String =
            perms.joinToString(",") { it.key }
    }
}

fun User.isAdmin(): Boolean = role.equals(UserRole.ADMIN.key, ignoreCase = true)

fun User.permissionSet(): Set<AppPermission> =
    if (isAdmin()) AppPermission.entries.toSet() else AppPermission.parseSet(permissions)

fun User.hasPermission(permission: AppPermission): Boolean =
    isActive && (isAdmin() || permission in permissionSet())
