# Semana 7 — Desarrollo de Aplicaciones Móviles

## Portal Mi Banco con MVVM, Supabase Auth y Retrofit

**Curso:** Desarrollo de Aplicaciones Móviles
**Semana:** 7
**Proyecto:** AppBanco_s7
**Package:** `com.example.appbanco_s7`
**Stack:** Kotlin, Jetpack Compose, MVVM, Retrofit, Supabase

---

## 1. Objetivos de aprendizaje

Al finalizar la semana, el estudiante será capaz de:

- Explicar las cuatro capas del patrón MVVM y la responsabilidad de cada una
- Conectar una aplicación Android con un backend remoto usando Retrofit y autenticación JWT
- Distinguir entre claves públicas (anon key) y claves privadas (service role) en Supabase
- Diseñar políticas de Row Level Security para proteger datos por usuario
- Resolver errores de compilación reales relacionados con packages, plugins y referencias no resueltas

---

## 2. Arquitectura del proyecto

### 2.1 Diagrama de capas

```
┌────────────────────────────────────────────────┐
│  UI (Jetpack Compose)                          │
│  ─ LoginScreen       ─ DashboardScreen         │
│         observa StateFlow ↓                    │
├────────────────────────────────────────────────┤
│  ViewModel                                     │
│  ─ AuthViewModel     ─ DashboardViewModel      │
│         expone sealed class UiState            │
├────────────────────────────────────────────────┤
│  Repository                                    │
│  ─ AuthRepository    ─ BancoRepository         │
│         devuelve Result<T>                     │
├────────────────────────────────────────────────┤
│  Remote (Retrofit + OkHttp)                    │
│  ─ SupabaseAuthApi   ─ SupabaseApi             │
│  ─ RetrofitClient    ─ SupabaseConfig          │
└────────────────────────────────────────────────┘
                      ↓ HTTPS + JWT
┌────────────────────────────────────────────────┐
│  Supabase (PostgreSQL + Auth + RLS)            │
└────────────────────────────────────────────────┘
```

### 2.2 Estructura de carpetas

```
com.example.appbanco_s7/
│
├── data/
│   ├── model/
│   │   ├── AuthModels.kt        (LoginRequest, AuthResponse, UserData)
│   │   └── BancoModels.kt       (Cuenta, Transaccion, CuentaAhorro)
│   ├── remote/
│   │   ├── SupabaseConfig.kt    (URL, anon key, headers)
│   │   ├── SupabaseAuthApi.kt   (interface POST /auth/v1)
│   │   ├── SupabaseApi.kt       (interface GET /rest/v1)
│   │   └── RetrofitClient.kt    (singleton HTTP)
│   └── repository/
│       ├── AuthRepository.kt    (envuelve SupabaseAuthApi)
│       └── BancoRepository.kt   (envuelve SupabaseApi)
│
├── navigation/
│   ├── Screen.kt                (sealed class con rutas)
│   └── NavGraph.kt              (NavHost)
│
├── ui/
│   ├── components/
│   │   └── Componentes.kt       (botones reutilizables)
│   ├── screens/
│   │   ├── LoginScreen.kt
│   │   └── DashboardScreen.kt
│   ├── theme/
│   │   ├── Color.kt
│   │   ├── Theme.kt             (función AppBancoS7Theme)
│   │   └── Type.kt
│   └── viewmodel/
│       ├── AuthViewModel.kt     (AuthUiState)
│       └── DashboardViewModel.kt (DataUiState genérico)
│
└── MainActivity.kt
```

### 2.3 Por qué esta arquitectura

Cada carpeta responde a una pregunta distinta:

- **`data/`** responde a "¿de dónde vienen los datos?". El estudiante no debe poner aquí nada relacionado con la pantalla.
- **`ui/`** responde a "¿qué ve el usuario?". Aquí no debe haber llamadas directas a Retrofit ni manejo de excepciones de red.
- **`navigation/`** responde a "¿cómo se mueve el usuario entre pantallas?". Es el cableado entre pantallas, ni datos ni UI puras.
- **`MainActivity`** es el punto de entrada único. Si tiene más de quince líneas, algo está mal.

La regla de oro: **una capa solo conoce a la capa inmediatamente inferior**. La pantalla habla con el ViewModel, el ViewModel con el Repository, el Repository con la API. Nunca se saltan capas.

---

## 3. Backend en Supabase

### 3.1 Crear el proyecto

Ingresar a `supabase.com`, crear un proyecto nuevo. Anotar dos valores que se encuentran en `Settings → API`:

- **Project URL:** `https://[tu-proyecto].supabase.co/`
- **anon public key:** cadena larga que empieza con `eyJhbGci...`

### 3.2 Crear los usuarios de prueba

Antes de ejecutar cualquier script, crear los usuarios en `Authentication → Users → Add user → Create new user`:

| Email                  | Password sugerida |
| ---------------------- | ----------------- |
| `cliente01@bbva.com`   | `Banco2026*`      |
| `cliente02@bbva.com`   | `Banco2026*`      |
| `cliente03@bbva.com`   | `Banco2026*`      |
| `cliente04@bbva.com`   | `Banco2026*`      |

Después de crear cada usuario, copiar su **UUID** desde la columna `id` de la tabla `auth.users`. Estos UUIDs se usan más adelante para sembrar datos.

> Para obtener todos los UUIDs de una vez, ejecutar en el SQL Editor:
>
> ```sql
> SELECT id, email FROM auth.users ORDER BY email;
> ```

### 3.3 Script de configuración completa

Abrir el SQL Editor de Supabase (ícono de terminal en el sidebar) y ejecutar el siguiente script. Crea las cinco tablas, activa RLS en todas y define las políticas básicas.

```sql
-- ============================================================
-- SUPABASE — Script de configuración completa
-- Portal Financiero Mi Banco · MVP v1.0
-- ============================================================
-- INSTRUCCIONES:
-- 1. Ir al proyecto en supabase.com
-- 2. Abrir el SQL Editor (ícono de terminal en el sidebar)
-- 3. Pegar este script completo y ejecutar con "Run"
-- ============================================================


-- ── 1. Tabla: cuentas ─────────────────────────────────────
CREATE TABLE IF NOT EXISTS public.cuentas (
  id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id        UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
  tipo           TEXT NOT NULL CHECK (tipo IN ('corriente', 'ahorro')),
  numero_cuenta  TEXT NOT NULL,
  saldo          NUMERIC(12,2) NOT NULL DEFAULT 0,
  moneda         TEXT NOT NULL DEFAULT 'PEN',
  created_at     TIMESTAMPTZ DEFAULT now()
);

-- ── 2. Tabla: transacciones ───────────────────────────────
CREATE TABLE IF NOT EXISTS public.transacciones (
  id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id        UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
  cuenta_id      UUID REFERENCES public.cuentas(id) ON DELETE SET NULL,
  tipo           TEXT NOT NULL CHECK (tipo IN ('debito', 'credito')),
  descripcion    TEXT NOT NULL,
  monto          NUMERIC(12,2) NOT NULL,
  fecha          TIMESTAMPTZ DEFAULT now()
);

-- ── 3. Tabla: pagos ───────────────────────────────────────
CREATE TABLE IF NOT EXISTS public.pagos (
  id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id          UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
  servicio         TEXT NOT NULL CHECK (servicio IN ('agua','luz','cable','telefono','gas')),
  numero_contrato  TEXT NOT NULL,
  monto            NUMERIC(10,2) NOT NULL,
  estado           TEXT NOT NULL DEFAULT 'completado',
  fecha            TIMESTAMPTZ DEFAULT now()
);

-- ── 4. Tabla: solicitudes_prestamo ───────────────────────
CREATE TABLE IF NOT EXISTS public.solicitudes_prestamo (
  id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id        UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
  monto          NUMERIC(12,2) NOT NULL,
  plazo_meses    INTEGER NOT NULL,
  tasa_anual     NUMERIC(5,2) NOT NULL,
  cuota_mensual  NUMERIC(10,2) NOT NULL,
  proposito      TEXT,
  estado         TEXT NOT NULL DEFAULT 'pendiente',
  created_at     TIMESTAMPTZ DEFAULT now()
);

-- ── 5. Tabla: cuentas_ahorro ──────────────────────────────
CREATE TABLE IF NOT EXISTS public.cuentas_ahorro (
  id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id         UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
  saldo           NUMERIC(12,2) NOT NULL DEFAULT 0,
  meta_ahorro     NUMERIC(12,2) NOT NULL DEFAULT 10000,
  tasa_interes    NUMERIC(5,2) NOT NULL DEFAULT 3.5,
  fecha_apertura  DATE DEFAULT CURRENT_DATE
);


-- ============================================================
-- ROW LEVEL SECURITY (RLS) — Cada usuario solo ve sus datos
-- ============================================================

-- Habilitar RLS en todas las tablas
ALTER TABLE public.cuentas              ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.transacciones        ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.pagos                ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.solicitudes_prestamo ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.cuentas_ahorro       ENABLE ROW LEVEL SECURITY;

-- ── Políticas: cuentas ────────────────────────────────────
CREATE POLICY "Usuario ve sus propias cuentas"
  ON public.cuentas FOR ALL
  USING (auth.uid() = user_id);

-- ── Políticas: transacciones ──────────────────────────────
CREATE POLICY "Usuario ve sus propias transacciones"
  ON public.transacciones FOR ALL
  USING (auth.uid() = user_id);

-- ── Políticas: pagos ──────────────────────────────────────
CREATE POLICY "Usuario ve sus propios pagos"
  ON public.pagos FOR ALL
  USING (auth.uid() = user_id);

-- ── Políticas: solicitudes_prestamo ──────────────────────
CREATE POLICY "Usuario ve sus propias solicitudes"
  ON public.solicitudes_prestamo FOR ALL
  USING (auth.uid() = user_id);

-- ── Políticas: cuentas_ahorro ─────────────────────────────
CREATE POLICY "Usuario ve su propia cuenta de ahorro"
  ON public.cuentas_ahorro FOR ALL
  USING (auth.uid() = user_id);
```

### 3.4 Explicación del script para los estudiantes

**Sobre `IF NOT EXISTS`:** evita que el script falle si la tabla ya existe. Permite re-ejecutar el script sin borrar datos previos.

**Sobre `REFERENCES auth.users(id) ON DELETE CASCADE`:** Supabase mantiene una tabla interna `auth.users` con todos los usuarios registrados. Al crear una clave foránea hacia ella, garantizamos que cada cuenta o transacción siempre pertenezca a un usuario real. El `ON DELETE CASCADE` significa que si se elimina al usuario, también se eliminan todos sus datos asociados, evitando registros huérfanos.

**Sobre `NUMERIC(12,2)`:** tipo de dato apropiado para dinero en PostgreSQL. Doce dígitos en total, dos de ellos decimales. **Nunca usar `FLOAT` o `DOUBLE` para dinero**, porque pierden precisión en operaciones aritméticas.

**Sobre `CHECK (tipo IN (...))`:** valida que el campo solo acepte valores de una lista cerrada. Es una restricción a nivel de base de datos, más segura que validar solo en la aplicación.

**Sobre `FOR ALL`:** la política aplica a las cuatro operaciones (`SELECT`, `INSERT`, `UPDATE`, `DELETE`). Una alternativa más restrictiva sería declarar políticas separadas para cada operación.

**Sobre `auth.uid() = user_id`:** función de Supabase que devuelve el UUID del usuario autenticado en la petición actual (extraído del JWT). PostgreSQL compara este UUID con el campo `user_id` de la fila y solo deja pasar las que coincidan.

### 3.5 Políticas adicionales para solicitudes públicas

Si el caso de uso requiere que cualquier visitante pueda enviar una solicitud de préstamo desde un formulario público (sin estar autenticado), se debe agregar una segunda capa de políticas para el rol `anon`.

> **Importante:** estas políticas son opcionales. Solo se aplican si el negocio requiere captar solicitudes de no-clientes. Si todas las solicitudes provienen de usuarios ya logueados, **no ejecutar este bloque**.

```sql
-- Permite a visitantes anónimos enviar solicitudes
CREATE POLICY "Permitir insertar solicitudes anónimas"
  ON public.solicitudes_prestamo FOR INSERT
  TO anon
  WITH CHECK (true);

-- Permite leer solicitudes (uso administrativo)
CREATE POLICY "Permitir leer solicitudes anónimas"
  ON public.solicitudes_prestamo FOR SELECT
  TO anon
  USING (true);

-- Permite eliminar solicitudes (uso administrativo)
CREATE POLICY "Permitir eliminar solicitudes anónimas"
  ON public.solicitudes_prestamo FOR DELETE
  TO anon
  USING (true);
```

### 3.6 Limpieza de tablas residuales (opcional)

Si se está reutilizando un proyecto Supabase de prácticas anteriores, conviene eliminar tablas que ya no se usan antes de ejecutar el script de creación. Por ejemplo, una tabla `pagos` con estructura distinta de un ejercicio anterior, o el historial de migraciones de Entity Framework.

```sql
DROP TABLE IF EXISTS public.pagos;
DROP TABLE IF EXISTS "__EFMigrationsHistory";
```

> **Atención:** `DROP TABLE` borra la tabla y todos sus datos. Solo ejecutar en proyectos de prácticas, nunca en producción. Después de limpiar, volver a ejecutar el script del paso 3.3 para recrear las tablas necesarias.

### 3.7 Sembrar datos por usuario

Para cada usuario creado en el paso 3.2, ejecutar el bloque correspondiente reemplazando el UUID al inicio. Estos bloques pueblan cuentas, cuenta de ahorro y transacciones realistas para hacer demostraciones en clase.

```sql
-- CLIENTE01@BBVA.COM
DO $$
DECLARE
  uid UUID := 'f03363d1-c24d-463b-a654-4c38dd590007';  -- UUID del usuario
  cc_id UUID;
  ca_id UUID;
BEGIN
  INSERT INTO public.cuentas (user_id, tipo, numero_cuenta, saldo)
  VALUES (uid, 'corriente', '019-1234567', 4250.00)
  RETURNING id INTO cc_id;

  INSERT INTO public.cuentas (user_id, tipo, numero_cuenta, saldo)
  VALUES (uid, 'ahorro', '019-7654321', 12875.50)
  RETURNING id INTO ca_id;

  INSERT INTO public.cuentas_ahorro (user_id, saldo, meta_ahorro, tasa_interes, fecha_apertura)
  VALUES (uid, 12875.50, 20000, 3.5, '2024-01-15');

  INSERT INTO public.transacciones (user_id, cuenta_id, tipo, descripcion, monto, fecha) VALUES
    (uid, cc_id, 'debito',  'Pago agua SEDAPAL',        85.00,   now() - interval '1 day'),
    (uid, cc_id, 'credito', 'Transferencia recibida',  500.00,   now() - interval '2 days'),
    (uid, cc_id, 'debito',  'Compra supermercado WONG',230.50,   now() - interval '3 days'),
    (uid, cc_id, 'debito',  'Pago Netflix',             39.90,   now() - interval '5 days'),
    (uid, cc_id, 'credito', 'Depósito sueldo',         3500.00,  now() - interval '7 days'),
    (uid, ca_id, 'credito', 'Depósito ahorro',         1000.00,  now() - interval '10 days'),
    (uid, cc_id, 'debito',  'Pago luz ENEL',           120.00,   now() - interval '12 days'),
    (uid, cc_id, 'credito', 'Devolución compra',       150.00,   now() - interval '15 days');
END $$;

-- CLIENTE02@BBVA.COM
DO $$
DECLARE
  uid UUID := 'cf9d51de-e948-44c6-8b86-1c1ba23f2aad';
  cc_id UUID;
  ca_id UUID;
BEGIN
  INSERT INTO public.cuentas (user_id, tipo, numero_cuenta, saldo)
  VALUES (uid, 'corriente', '019-2345678', 8720.00)
  RETURNING id INTO cc_id;

  INSERT INTO public.cuentas (user_id, tipo, numero_cuenta, saldo)
  VALUES (uid, 'ahorro', '019-8765432', 5340.75)
  RETURNING id INTO ca_id;

  INSERT INTO public.cuentas_ahorro (user_id, saldo, meta_ahorro, tasa_interes, fecha_apertura)
  VALUES (uid, 5340.75, 15000, 4.0, '2023-06-10');

  INSERT INTO public.transacciones (user_id, cuenta_id, tipo, descripcion, monto, fecha) VALUES
    (uid, cc_id, 'credito', 'Depósito sueldo',            4800.00, now() - interval '1 day'),
    (uid, cc_id, 'debito',  'Pago alquiler',              1200.00, now() - interval '2 days'),
    (uid, cc_id, 'debito',  'Compra Plaza Vea',            310.80, now() - interval '4 days'),
    (uid, cc_id, 'debito',  'Pago luz ENOSA',               95.50, now() - interval '6 days'),
    (uid, cc_id, 'credito', 'Transferencia recibida',      650.00, now() - interval '8 days'),
    (uid, ca_id, 'credito', 'Depósito ahorro programado',  800.00, now() - interval '9 days'),
    (uid, cc_id, 'debito',  'Pago Spotify',                 19.90, now() - interval '11 days'),
    (uid, cc_id, 'debito',  'Retiro cajero BCP',           300.00, now() - interval '14 days');
END $$;

-- CLIENTE03@BBVA.COM
DO $$
DECLARE
  uid UUID := 'e2861e66-2d97-4997-ade9-c4775589397b';
  cc_id UUID;
  ca_id UUID;
BEGIN
  INSERT INTO public.cuentas (user_id, tipo, numero_cuenta, saldo)
  VALUES (uid, 'corriente', '019-3456789', 2180.50)
  RETURNING id INTO cc_id;

  INSERT INTO public.cuentas (user_id, tipo, numero_cuenta, saldo)
  VALUES (uid, 'ahorro', '019-9876543', 18450.00)
  RETURNING id INTO ca_id;

  INSERT INTO public.cuentas_ahorro (user_id, saldo, meta_ahorro, tasa_interes, fecha_apertura)
  VALUES (uid, 18450.00, 25000, 3.75, '2022-11-20');

  INSERT INTO public.transacciones (user_id, cuenta_id, tipo, descripcion, monto, fecha) VALUES
    (uid, cc_id, 'credito', 'Depósito sueldo',            3200.00, now() - interval '2 days'),
    (uid, cc_id, 'debito',  'Pago agua SEDAPAR',            72.00, now() - interval '3 days'),
    (uid, cc_id, 'debito',  'Compra farmacia InkaFarma',    58.30, now() - interval '5 days'),
    (uid, cc_id, 'debito',  'Pago gas Cálidda',             45.00, now() - interval '7 days'),
    (uid, ca_id, 'credito', 'Intereses cuenta ahorro',     180.20, now() - interval '8 days'),
    (uid, cc_id, 'credito', 'Cobro honorarios',            750.00, now() - interval '10 days'),
    (uid, cc_id, 'debito',  'Pago HBO Max',                 29.90, now() - interval '12 days'),
    (uid, cc_id, 'debito',  'Pago telefonía Claro',         89.00, now() - interval '16 days');
END $$;

-- CLIENTE04@BBVA.COM
DO $$
DECLARE
  uid UUID := '6c6cc52f-98a3-4d2d-b98f-f074fef9b699';
  cc_id UUID;
  ca_id UUID;
BEGIN
  INSERT INTO public.cuentas (user_id, tipo, numero_cuenta, saldo)
  VALUES (uid, 'corriente', '019-4567890', 11350.00)
  RETURNING id INTO cc_id;

  INSERT INTO public.cuentas (user_id, tipo, numero_cuenta, saldo)
  VALUES (uid, 'ahorro', '019-0987654', 3200.25)
  RETURNING id INTO ca_id;

  INSERT INTO public.cuentas_ahorro (user_id, saldo, meta_ahorro, tasa_interes, fecha_apertura)
  VALUES (uid, 3200.25, 10000, 3.25, '2024-03-01');

  INSERT INTO public.transacciones (user_id, cuenta_id, tipo, descripcion, monto, fecha) VALUES
    (uid, cc_id, 'credito', 'Depósito sueldo',             6500.00, now() - interval '1 day'),
    (uid, cc_id, 'debito',  'Pago hipoteca',               2100.00, now() - interval '3 days'),
    (uid, cc_id, 'debito',  'Compra Ripley',                480.00, now() - interval '4 days'),
    (uid, cc_id, 'credito', 'Transferencia recibida',      1200.00, now() - interval '6 days'),
    (uid, cc_id, 'debito',  'Pago luz SEAL',                110.00, now() - interval '7 days'),
    (uid, ca_id, 'credito', 'Depósito ahorro',              500.00, now() - interval '9 days'),
    (uid, cc_id, 'debito',  'Pago Disney+',                  24.90, now() - interval '13 days'),
    (uid, cc_id, 'debito',  'Retiro cajero BBVA',            400.00, now() - interval '15 days');
END $$;
```

### 3.8 Verificación final del backend

Antes de seguir con la app móvil, ejecutar estas consultas para confirmar que todo está bien:

```sql
-- 1. Verificar que las cinco tablas existen
SELECT table_name
FROM information_schema.tables
WHERE table_schema = 'public'
ORDER BY table_name;

-- 2. Verificar que RLS está activo en todas
SELECT schemaname, tablename, rowsecurity
FROM pg_tables
WHERE schemaname = 'public';

-- 3. Verificar las políticas creadas
SELECT schemaname, tablename, policyname
FROM pg_policies
WHERE schemaname = 'public'
ORDER BY tablename;

-- 4. Confirmar que se sembraron datos para cada usuario
SELECT u.email, COUNT(c.id) AS cuentas, COUNT(t.id) AS transacciones
FROM auth.users u
LEFT JOIN public.cuentas c       ON c.user_id = u.id
LEFT JOIN public.transacciones t ON t.user_id = u.id
GROUP BY u.email
ORDER BY u.email;
```

Si las cuatro consultas devuelven resultados coherentes, el backend está listo.

---

## 4. Configuración del proyecto Android

### 4.1 Crear el proyecto

```
File → New → New Project → Empty Activity
Name:            AppBanco_s7
Package name:    com.example.appbanco_s7
Language:        Kotlin
Minimum SDK:     API 24 (Android 7.0)
Build conf.:     Kotlin DSL
```

### 4.2 Configurar `app/build.gradle.kts`

El bloque `plugins` debe ser exactamente:

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}
```

> **No agregar `id("kotlin-kapt")`.** Este proyecto no usa procesadores de anotaciones porque no tiene Room ni Hilt.

En `dependencies`, agregar al final del bloque las librerías para MVVM:

```kotlin
// Retrofit — cliente HTTP
implementation("com.squareup.retrofit2:retrofit:2.9.0")
implementation("com.squareup.retrofit2:converter-gson:2.9.0")
implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

// Coroutines
implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

// ViewModel + Compose
implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")

// Navigation Compose
implementation("androidx.navigation:navigation-compose:2.7.7")

// Material Icons Extended
implementation("androidx.compose.material:material-icons-extended:1.6.7")
```

Después, **File → Sync Project with Gradle Files**.

### 4.3 Permiso de internet

En `AndroidManifest.xml`, antes del tag `<application>`:

```xml
<uses-permission android:name="android.permission.INTERNET"/>
```

---

## 5. Implementación del código

### 5.1 SupabaseConfig.kt

Reemplazar `BASE_URL` y `ANON_KEY` con los valores del proyecto Supabase del paso 3.1.

```kotlin
package com.example.appbanco_s7.data.remote

object SupabaseConfig {
    const val BASE_URL = "https://fxbovcpcwihy.supabase.co/"
    const val ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."

    const val HEADER_API_KEY = "apikey"
    const val HEADER_AUTH    = "Authorization"
    const val HEADER_CONTENT = "Content-Type"
}
```

### 5.2 Modelos de datos

`AuthModels.kt` define lo que se envía y se recibe en el login. `BancoModels.kt` define las entidades de negocio.

```kotlin
// data/model/AuthModels.kt
package com.example.appbanco_s7.data.model

import com.google.gson.annotations.SerializedName

data class LoginRequest(
    val email:    String,
    val password: String
)

data class AuthResponse(
    @SerializedName("access_token")  val accessToken:  String = "",
    @SerializedName("refresh_token") val refreshToken: String = "",
    @SerializedName("expires_in")    val expiresIn:    Int    = 0,
    @SerializedName("token_type")    val tokenType:    String = "",
    val user: UserData? = null,
    val error: String?  = null,
    @SerializedName("error_description")
    val errorDescription: String? = null
)

data class UserData(
    val id:    String = "",
    val email: String = ""
)
```

```kotlin
// data/model/BancoModels.kt
package com.example.appbanco_s7.data.model

import com.google.gson.annotations.SerializedName

data class Cuenta(
    val id:           String = "",
    @SerializedName("user_id")
    val userId:       String = "",
    val tipo:         String = "",
    @SerializedName("numero_cuenta")
    val numeroCuenta: String = "",
    val saldo:        Double = 0.0
)

data class Transaccion(
    val id:          String = "",
    @SerializedName("cuenta_id")
    val cuentaId:    String = "",
    val tipo:        String = "",
    val descripcion: String = "",
    val monto:       Double = 0.0,
    val fecha:       String = ""
) {
    fun esDebito()        = tipo == "debito"
    fun montoFormateado() = "S/ %,.2f".format(monto)
}

data class CuentaAhorro(
    val id:            String = "",
    @SerializedName("user_id")
    val userId:        String = "",
    val saldo:         Double = 0.0,
    @SerializedName("meta_ahorro")
    val metaAhorro:    Double = 0.0,
    @SerializedName("tasa_interes")
    val tasaInteres:   Double = 0.0,
    @SerializedName("fecha_apertura")
    val fechaApertura: String = ""
) {
    fun porcentaje() = (saldo / metaAhorro).coerceIn(0.0, 1.0).toFloat()
}
```

### 5.3 Interfaces de la API

```kotlin
// data/remote/SupabaseAuthApi.kt
package com.example.appbanco_s7.data.remote

import com.example.appbanco_s7.data.model.AuthResponse
import com.example.appbanco_s7.data.model.LoginRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query

interface SupabaseAuthApi {
    @POST("auth/v1/token")
    suspend fun login(
        @Query("grant_type") grantType: String = "password",
        @Body body: LoginRequest
    ): Response<AuthResponse>
}
```

```kotlin
// data/remote/SupabaseApi.kt
package com.example.appbanco_s7.data.remote

import com.example.appbanco_s7.data.model.Cuenta
import com.example.appbanco_s7.data.model.CuentaAhorro
import com.example.appbanco_s7.data.model.Transaccion
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface SupabaseApi {

    @GET("rest/v1/cuentas")
    suspend fun getCuentas(
        @Header("Authorization") token:  String,
        @Query("select")         select: String = "*",
        @Query("order")          order:  String = "tipo.asc"
    ): Response<List<Cuenta>>

    @GET("rest/v1/transacciones")
    suspend fun getTransacciones(
        @Header("Authorization") token:    String,
        @Query("cuenta_id")      cuentaId: String,
        @Query("select")         select:   String = "*",
        @Query("order")          order:    String = "fecha.desc",
        @Query("limit")          limit:    Int    = 10
    ): Response<List<Transaccion>>

    @GET("rest/v1/cuentas_ahorro")
    suspend fun getCuentaAhorro(
        @Header("Authorization") token:  String,
        @Query("select")         select: String = "*",
        @Query("limit")          limit:  Int    = 1
    ): Response<List<CuentaAhorro>>
}
```

### 5.4 Cliente Retrofit

```kotlin
// data/remote/RetrofitClient.kt
package com.example.appbanco_s7.data.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {

    private val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val baseClient = OkHttpClient.Builder()
        .addInterceptor(logging)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .addHeader(SupabaseConfig.HEADER_API_KEY, SupabaseConfig.ANON_KEY)
                .addHeader(SupabaseConfig.HEADER_CONTENT, "application/json")
                .build()
            chain.proceed(request)
        }
        .build()

    val authApi: SupabaseAuthApi by lazy {
        Retrofit.Builder()
            .baseUrl(SupabaseConfig.BASE_URL)
            .client(baseClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SupabaseAuthApi::class.java)
    }

    val api: SupabaseApi by lazy {
        Retrofit.Builder()
            .baseUrl(SupabaseConfig.BASE_URL)
            .client(baseClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SupabaseApi::class.java)
    }
}
```

### 5.5 Repositorios

```kotlin
// data/repository/AuthRepository.kt
package com.example.appbanco_s7.data.repository

import com.example.appbanco_s7.data.model.AuthResponse
import com.example.appbanco_s7.data.model.LoginRequest
import com.example.appbanco_s7.data.remote.RetrofitClient

class AuthRepository {
    private val authApi = RetrofitClient.authApi

    suspend fun login(email: String, password: String): Result<AuthResponse> {
        return try {
            val response = authApi.login(body = LoginRequest(email, password))
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.error != null) {
                    Result.failure(Exception(body.errorDescription ?: "Error de autenticación"))
                } else {
                    Result.success(body)
                }
            } else {
                Result.failure(Exception("Credenciales incorrectas"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Sin conexión: ${e.message}"))
        }
    }
}
```

```kotlin
// data/repository/BancoRepository.kt
package com.example.appbanco_s7.data.repository

import com.example.appbanco_s7.data.model.Cuenta
import com.example.appbanco_s7.data.model.CuentaAhorro
import com.example.appbanco_s7.data.model.Transaccion
import com.example.appbanco_s7.data.remote.RetrofitClient

class BancoRepository {
    private val api = RetrofitClient.api

    suspend fun getCuentas(token: String): Result<List<Cuenta>> = try {
        val response = api.getCuentas("Bearer $token")
        if (response.isSuccessful) Result.success(response.body() ?: emptyList())
        else Result.failure(Exception("Error ${response.code()}"))
    } catch (e: Exception) { Result.failure(e) }

    suspend fun getTransacciones(token: String, cuentaId: String): Result<List<Transaccion>> = try {
        val response = api.getTransacciones(
            token    = "Bearer $token",
            cuentaId = "eq.$cuentaId"
        )
        if (response.isSuccessful) Result.success(response.body() ?: emptyList())
        else Result.failure(Exception("Error ${response.code()}"))
    } catch (e: Exception) { Result.failure(e) }

    suspend fun getCuentaAhorro(token: String): Result<CuentaAhorro?> = try {
        val response = api.getCuentaAhorro("Bearer $token")
        if (response.isSuccessful) Result.success(response.body()?.firstOrNull())
        else Result.failure(Exception("Error ${response.code()}"))
    } catch (e: Exception) { Result.failure(e) }
}
```

### 5.6 ViewModels

```kotlin
// ui/viewmodel/AuthViewModel.kt
package com.example.appbanco_s7.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appbanco_s7.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed class AuthUiState {
    object Idle    : AuthUiState()
    object Loading : AuthUiState()
    data class Success(val token: String, val email: String) : AuthUiState()
    data class Error(val mensaje: String) : AuthUiState()
}

class AuthViewModel : ViewModel() {
    private val repository = AuthRepository()
    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.value = AuthUiState.Error("Completa todos los campos")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val resultado = repository.login(email.trim(), password)
            _uiState.value = if (resultado.isSuccess) {
                val authData = resultado.getOrNull()!!
                AuthUiState.Success(
                    token = authData.accessToken,
                    email = authData.user?.email ?: email
                )
            } else {
                AuthUiState.Error(resultado.exceptionOrNull()?.message ?: "Error desconocido")
            }
        }
    }

    fun resetState() { _uiState.value = AuthUiState.Idle }
}
```

```kotlin
// ui/viewmodel/DashboardViewModel.kt
package com.example.appbanco_s7.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appbanco_s7.data.model.Cuenta
import com.example.appbanco_s7.data.model.CuentaAhorro
import com.example.appbanco_s7.data.model.Transaccion
import com.example.appbanco_s7.data.repository.BancoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed class DataUiState<out T> {
    object Loading                        : DataUiState<Nothing>()
    data class Success<T>(val data: T)    : DataUiState<T>()
    data class Error(val mensaje: String) : DataUiState<Nothing>()
}

class DashboardViewModel : ViewModel() {
    private val repository = BancoRepository()

    private val _cuentas = MutableStateFlow<DataUiState<List<Cuenta>>>(DataUiState.Loading)
    val cuentas: StateFlow<DataUiState<List<Cuenta>>> = _cuentas

    private val _transacciones = MutableStateFlow<DataUiState<List<Transaccion>>>(DataUiState.Loading)
    val transacciones: StateFlow<DataUiState<List<Transaccion>>> = _transacciones

    private val _ahorro = MutableStateFlow<DataUiState<CuentaAhorro?>>(DataUiState.Loading)
    val ahorro: StateFlow<DataUiState<CuentaAhorro?>> = _ahorro

    fun cargarDatos(token: String) {
        viewModelScope.launch {
            _cuentas.value = DataUiState.Loading
            val resCuentas = repository.getCuentas(token)
            _cuentas.value = if (resCuentas.isSuccess)
                DataUiState.Success(resCuentas.getOrNull()!!)
            else
                DataUiState.Error(resCuentas.exceptionOrNull()?.message ?: "Error")

            if (resCuentas.isSuccess) {
                val cuentaCorriente = resCuentas.getOrNull()
                    ?.firstOrNull { it.tipo == "corriente" }

                if (cuentaCorriente != null) {
                    _transacciones.value = DataUiState.Loading
                    val resTx = repository.getTransacciones(token, cuentaCorriente.id)
                    _transacciones.value = if (resTx.isSuccess)
                        DataUiState.Success(resTx.getOrNull()!!)
                    else
                        DataUiState.Error(resTx.exceptionOrNull()?.message ?: "Error")
                }
            }

            _ahorro.value = DataUiState.Loading
            val resAhorro = repository.getCuentaAhorro(token)
            _ahorro.value = if (resAhorro.isSuccess)
                DataUiState.Success(resAhorro.getOrNull())
            else
                DataUiState.Error(resAhorro.exceptionOrNull()?.message ?: "Error")
        }
    }
}
```

### 5.7 Navegación

```kotlin
// navigation/Screen.kt
package com.example.appbanco_s7.navigation

sealed class Screen(val route: String) {
    object Login     : Screen("login")
    object Dashboard : Screen("dashboard/{token}/{email}") {
        fun createRoute(token: String, email: String) = "dashboard/$token/$email"
    }
}
```

```kotlin
// navigation/NavGraph.kt
package com.example.appbanco_s7.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.appbanco_s7.ui.screens.DashboardScreen
import com.example.appbanco_s7.ui.screens.LoginScreen

@Composable
fun AppNavGraph(navController: NavHostController) {
    NavHost(navController = navController, startDestination = Screen.Login.route) {

        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = { token, email ->
                    navController.navigate(Screen.Dashboard.createRoute(token, email)) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Screen.Dashboard.route,
            arguments = listOf(
                navArgument("token") { type = NavType.StringType },
                navArgument("email") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val token = backStackEntry.arguments?.getString("token") ?: ""
            val email = backStackEntry.arguments?.getString("email") ?: ""
            DashboardScreen(
                token = token,
                email = email,
                onLogout = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
    }
}
```

### 5.8 Pantallas y MainActivity

El código completo de `LoginScreen.kt`, `DashboardScreen.kt`, los archivos de `theme/` y `MainActivity.kt` se encuentra en el material complementario del aula virtual. Lo importante es que:

- `LoginScreen` observa `AuthUiState` y maneja los cuatro estados (Idle, Loading, Success, Error)
- `DashboardScreen` observa `DataUiState` para cuentas, transacciones y ahorro
- `MainActivity` solo monta el `AppNavGraph` dentro del tema `AppBancoS7Theme`
- Los archivos de `theme/` deben tener el `package` correcto: `com.example.appbanco_s7.ui.theme`

---

## 6. Verificación en Logcat

Con la app corriendo y filtrando por `okhttp` en Logcat, un login exitoso debe mostrar:

```
--> POST https://[proyecto].supabase.co/auth/v1/token?grant_type=password
<-- 200 OK
{"access_token":"eyJhbGci...","user":{"email":"cliente01@bbva.com",...}}

--> GET https://[proyecto].supabase.co/rest/v1/cuentas
<-- 200 OK
[{"id":"...","tipo":"corriente","numero_cuenta":"019-1234567","saldo":4250.0}]
```

---

## 7. Errores frecuentes y cómo resolverlos

Esta sección documenta los errores reales que aparecieron durante el desarrollo en clase. Cada estudiante encontrará al menos uno de ellos.

### Error 1: `Unresolved reference 'kapt'`

**Causa:** se declaró el plugin `kotlin-kapt` o se usó `kapt(...)` en `dependencies`, pero el proyecto no tiene Room ni Hilt.

**Solución:** eliminar `id("kotlin-kapt")` del bloque `plugins` y eliminar cualquier línea que empiece con `kapt(` del bloque `dependencies`.

### Error 2: `Unresolved reference 'android'` en `libs.plugins.kotlin.android`

**Causa:** se intentó usar `alias(libs.plugins.kotlin.android)` pero ese alias no está declarado en `libs.versions.toml`.

**Solución:** dejar el bloque `plugins` solo con los dos alias que sí existen:

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}
```

### Error 3: `Unresolved reference 'AppBancoS7Theme'`

**Causa:** el archivo `Theme.kt` se copió de un proyecto anterior y la función todavía se llama `Appmibancosem2Theme` o algo similar.

**Solución:** abrir `ui/theme/Theme.kt`, ubicar el cursor sobre el nombre de la función y presionar **Shift + F6** para renombrar (refactor seguro). Cambiar a `AppBancoS7Theme`. Android Studio actualiza todas las referencias automáticamente.

### Error 4: `package` incorrecto en archivos de theme

**Causa:** los archivos `Color.kt`, `Theme.kt`, `Type.kt` se copiaron de otro proyecto y conservan el `package` antiguo (por ejemplo `com.example.appmibancosem2.ui.theme`).

**Solución:** cambiar manualmente la primera línea de cada archivo a:

```kotlin
package com.example.appbanco_s7.ui.theme
```

### Error 5: el login devuelve 200 pero no se cargan datos

**Causa:** las políticas RLS no están definidas o no aplican al rol `authenticated`.

**Solución:** verificar en `Authentication → Policies` que cada tabla tenga RLS activo y al menos una política `FOR ALL` o `FOR SELECT` que use `auth.uid() = user_id`. Si no existen, ejecutar el bloque de políticas del paso 3.3.

### Error 6: `git status` devuelve `fatal: not a git repository`

**Causa:** la carpeta del proyecto no se ha inicializado como repositorio Git.

**Solución:** ejecutar en la terminal de Android Studio:

```bash
git init
git branch -M main
```

### Error 7: tabla ya existe al ejecutar el script SQL

**Causa:** se intentó ejecutar el script de creación en un proyecto Supabase que ya tiene tablas con esos nombres.

**Solución:** el script usa `CREATE TABLE IF NOT EXISTS`, por lo que no debería fallar. Si la tabla existente tiene una estructura diferente y se necesita rehacerla desde cero, ejecutar primero los `DROP TABLE IF EXISTS` del paso 3.6 y luego volver a ejecutar el script de creación.

---

## 8. Subir el proyecto a GitHub

### 8.1 Crear `.gitignore`

Android Studio genera uno automáticamente. Verificar en la vista **Project** (no "Android") que existe en la raíz. Su contenido mínimo debe incluir:

```
.gradle/
build/
.idea/
*.iml
local.properties
*.apk
*.aab
google-services.json
keystore.properties
```

### 8.2 Commit y push

En la terminal de Android Studio:

```bash
git config --global user.name "Nombre Apellido"
git config --global user.email "tu-correo@ejemplo.com"

git init
git branch -M main
git add .
git commit -m "Semana 7: AppBanco_s7 con MVVM, Supabase Auth y Retrofit"
git remote add origin https://github.com/[usuario]/[repositorio].git
git push -u origin main
```

### 8.3 Personal Access Token

GitHub no acepta contraseña en operaciones Git desde 2021. Generar un token desde `github.com → Settings → Developer settings → Personal access tokens → Tokens (classic)`. Marcar el scope `repo`. Usar ese token cuando la terminal pida password.

---

## 9. Credenciales de prueba

| Email                  | Saldo corriente | Cuenta de ahorro |
| ---------------------- | --------------: | ---------------: |
| `cliente01@bbva.com`   | S/ 4,250.00     | S/ 12,875.50     |
| `cliente02@bbva.com`   | S/ 8,720.00     | S/ 5,340.75      |
| `cliente03@bbva.com`   | S/ 2,180.50     | S/ 18,450.00     |
| `cliente04@bbva.com`   | S/ 11,350.00    | S/ 3,200.25      |

La contraseña es la que se definió al crear cada usuario en Supabase Auth.

---


## 10. Para profundizar

- Persistir el token con DataStore para que el usuario no tenga que loguearse cada vez
- Implementar refresh token automático cuando el JWT expira
- Agregar la pantalla de pagos de servicios usando la tabla `pagos` (ya creada en el script)
- Agregar la pantalla de solicitud de préstamo usando `solicitudes_prestamo`
- Inyección de dependencias con Hilt — esto sí requiere `kapt` o `ksp`, y es buen pretexto para entender cuándo se necesitan procesadores de anotaciones
