package com.example.data.local

enum class DebtDirection(val displayName: String, val shortLabel: String) {
    YO_DEBO("Yo debo", "Por pagar"),
    ME_DEBEN("Me deben", "Por cobrar"),
}

enum class DebtCategory(val displayName: String) {
    PERSONA("Persona"),
    INSTITUCION("Institución"),
}

enum class InstitutionDebtType(val displayName: String, val shortLabel: String) {
    PRESTAMO_PERSONAL("Préstamo personal", "Préstamo"),
    TARJETA_CREDITO("Tarjeta de crédito", "Tarjeta"),
    MSI("Meses Sin Intereses (MSI)", "MSI"),
    CREDITO_AUTOMOTRIZ("Crédito automotriz", "Automotriz"),
    OTRO("Otro crédito / servicio", "Otro"),
}

enum class PaymentMethod(val displayName: String) {
    EFECTIVO("Efectivo"),
    TRANSFERENCIA("Transferencia"),
    TARJETA("Tarjeta"),
}

enum class AppThemeMode(val displayName: String) {
    SYSTEM("Sistema"),
    LIGHT("Claro"),
    DARK("Oscuro"),
}

enum class SyncStatus {
    PENDING_UPSERT,
    PENDING_DELETE,
    SYNCED,
}
