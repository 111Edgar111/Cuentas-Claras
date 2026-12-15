<div align="center">

# 💰 Cuentas Claras

**Control integral de deudas y cuentas por cobrar en pesos mexicanos (MXN), con sincronización en tiempo real en la nube y soporte offline.**

![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Supabase](https://img.shields.io/badge/Supabase-Auth%20%2B%20Realtime-3ECF8E?style=for-the-badge&logo=supabase&logoColor=white)

<br />

[![Descargar APK](https://img.shields.io/badge/%E2%AC%87%EF%B8%8F_Descargar_APK_(Android)-1E40AF?style=for-the-badge&logo=android&logoColor=white)](https://github.com/111Edgar111/Cuentas-Claras/raw/main/releases/Cuentas-Claras.apk)

</div>

---

## 📲 Descarga e instalación directa (Android)

1. Descarga el archivo instalador directamente desde aquí:  
   👉 **[`Cuentas-Claras.apk`](https://github.com/111Edgar111/Cuentas-Claras/raw/main/releases/Cuentas-Claras.apk)** *(ubicado en [`releases/Cuentas-Claras.apk`](releases/Cuentas-Claras.apk))*
2. Abre el archivo descargado en tu dispositivo Android.
3. Si Android lo solicita, habilita **"Instalar apps desconocidas"** para tu navegador o gestor de archivos.
4. Abre **Cuentas Claras** y toca **"Continuar con Google"** para respaldar y sincronizar tus cuentas de forma privada.

> **Requisitos:** Android 7.0 (API 24) o superior con servicios de Google Play.

---

## ✨ Características principales

- **Yo debo / Me deben:** Gestiona tanto tus deudas con personas e instituciones (tarjetas, MSI, préstamos, créditos) como el dinero que te deben a ti, con cálculo automático de **Balance neto**.
- **Historial de abonos y cobros:** Registra pagos parciales, mensualidades, métodos de pago (efectivo, transferencia, tarjeta) y notas, con seguimiento de progreso y fechas límite.
- **Inicio de sesión con Google en 1 toque:** Integrado con **Android Credential Manager** y **Supabase Auth**. Cada usuario accede únicamente a su propia información protegida con **Row Level Security (RLS)**.
- **Sincronización en tiempo real + Offline-First:** Guarda al instante de forma local en **Room (SQLite)** para funcionar sin conexión y sincroniza automáticamente con **Supabase** (`Postgrest` + `Realtime`).
- **Notificaciones internas de errores:** Avisos discretos dentro de la app únicamente cuando ocurre un problema de conexión o un error inesperado, con opción de reintento inmediato.
- **Respaldo manual JSON y temas:** Exporta o importa copias de seguridad en JSON y elige entre tema **Sistema**, **Claro** u **Oscuro**.

---

## 🛠️ Stack tecnológico

| Capa | Tecnología |
| :--- | :--- |
| **Lenguaje y UI** | Kotlin, Jetpack Compose, Material Design 3 |
| **Base de datos local** | AndroidX Room (SQLite) + DataStore Preferences |
| **Backend y nube** | Supabase (`supabase-kt`: Auth, Postgrest, Realtime) + PostgreSQL con RLS |
| **Autenticación** | Android Credential Manager (`androidx.credentials` + `googleid`) |
| **Red y serialización** | Ktor OkHttp, Kotlinx Serialization, Moshi |

---

## 💻 Compilación local (para desarrolladores)

1. Clona el repositorio:
   ```bash
   git clone https://github.com/111Edgar111/Cuentas-Claras.git
   cd Cuentas-Claras
   ```
2. Crea un archivo `.env` en la raíz basado en [`.env.example`](.env.example):
   ```env
   SUPABASE_URL=https://tu-proyecto.supabase.co
   SUPABASE_ANON_KEY=tu_anon_o_publishable_key
   GOOGLE_WEB_CLIENT_ID=tu_web_client_id.apps.googleusercontent.com
   ```
3. Aplica el esquema SQL en tu proyecto de Supabase usando [`supabase/schema.sql`](supabase/schema.sql) y habilita el proveedor **Google** en *Authentication → Providers*.
4. Compila el APK de depuración con Gradle (requiere JDK 21 y Android SDK 36.1):
   ```bash
   ./gradlew :app:assembleDebug
   ```
