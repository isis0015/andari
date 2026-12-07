# Continuar con Google (Fase 7)

El botón **Continuar con Google** está en `LoginScreen` y en `CrearCuentaScreen`. Sirve para entrar y para
crear la cuenta: la primera vez Supabase crea el usuario y el trigger `al_registrarse` le asigna el rol
`CLIENTE`. Después sigue el mismo flujo que el login con correo.

Solo funciona en **Android**. En iPhone el botón muestra "Continuar con Google estará disponible
próximamente en iPhone."

## Cómo funciona

```
LoginScreen / CrearCuentaScreen
        │  onGoogle
        ▼
App.kt ── authViewModel.iniciarConGoogle(proveedorGoogle)
        ▼
AuthViewModel ── proveedor.obtenerCredencial()      (selector de cuentas de Google)
        │        repo.iniciarSesionConGoogle(...)   (manda el token a Supabase)
        ▼
AuthRepoImpl → AuthManager → supabase.auth.signInWith(IDToken) { provider = Google }
```

| Archivo | Qué hace |
|---|---|
| `domain/ProveedorGoogle.kt` | Interfaz `ProveedorGoogle` y `CredencialGoogle(idToken, nonce)` |
| `androidMain/.../data/ProveedorGoogleAndroid.kt` | Abre el selector de cuentas (Credential Manager) |
| `ui/components/RecordarProveedorGoogle*.kt` | `expect/actual`: Android usa el real, iOS avisa "Próximamente" |
| `data/AuthManager.kt` | `signInWith(IDToken)` hacia Supabase |

**Nonce.** Se genera un valor aleatorio. A Google se le manda su SHA-256 en hexadecimal y a Supabase el
valor **sin hash**; Supabase vuelve a calcular el hash y lo compara con el que viene dentro del token.

**Qué client ID usa la app.** `GOOGLE_WEB_CLIENT_ID` de `local.properties` (el cliente **Web**). El cliente
**Android** no se escribe en ningún archivo: solo existe en Google Cloud para que Google compruebe el
paquete y el SHA-1 de la app.

## Configuración (una sola vez por proyecto)

### 1. Google Cloud (proyecto de la app)

1. **Pantalla de consentimiento de OAuth** (Google Auth platform → Branding / Audience):
   - Tipo de usuario **Externo**. Mientras esté en "Testing" solo entran los **usuarios de prueba**.
   - En **Audience → Test users** agrega el correo de cada integrante que vaya a probar.
   - En **Data Access (Scopes)**: `openid`, `.../auth/userinfo.email` y `.../auth/userinfo.profile`.
     Con esos tres no hace falta verificación de Google.
2. **Cliente Web** (Credentials → Create credentials → OAuth client ID → *Web application*):
   - Authorized redirect URI: la **Callback URL** que muestra Supabase en
     Authentication → Providers → Google (`https://<proyecto>.supabase.co/auth/v1/callback`).
   - Su **Client ID** va en `GOOGLE_WEB_CLIENT_ID` de cada `local.properties`.
   - Su **Client secret** se pega en Supabase (paso 2). No va en el código ni en git.
3. **Cliente Android** (OAuth client ID → *Android*), uno por cada SHA-1:
   - Package name: `com.example.andari`
   - SHA-1: el de cada integrante (ver abajo).

**SHA-1 de debug de cada integrante** (Windows, desde la raíz del proyecto):

```
.\gradlew.bat signingReport
```

Se copia la línea `SHA1:` del bloque `Variant: debug`. Si falla por `JAVA_HOME`:
`$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"` y se repite el comando.

Cada computadora tiene su propio `debug.keystore`, así que **cada integrante necesita su SHA-1 registrado**
(un cliente Android por SHA-1, o varios clientes en el mismo proyecto). Para una APK `release` hace falta
registrar además el SHA-1 de la llave de firma de release.

### 2. Supabase

Authentication → Sign In / Providers → **Google**:

- **Enable Sign in with Google**: activado.
- **Client IDs**: el Client ID **Web** (si se quiere, seguido de una coma y el Client ID Android).
- **Client Secret**: el secreto del cliente **Web**.
- **Skip nonce check**: **desactivado** (la app sí manda nonce).

Authentication → **Users**: tras el primer login con Google aparece el usuario con proveedor *google*.

### 3. `local.properties` (no se sube a git)

```
GOOGLE_WEB_CLIENT_ID=<client id del cliente WEB>
```

## Cómo probar en el emulador

1. El emulador debe ser una imagen **con Google Play** (en Device Manager, la columna Play Store muestra el
   triángulo de colores).
2. En el emulador: **Ajustes → Contraseñas y cuentas → Agregar cuenta → Google**, con un correo que esté en
   *Test users*.
3. Correr la app, ir a **Login** o **Crear cuenta** y tocar **Continuar con Google**.
4. Debe abrir el selector de cuentas, elegir la cuenta y entrar al menú de Dama.

Build desde terminal: `.\gradlew.bat :androidApp:assembleDebug`
Pruebas del ViewModel: en Android Studio, clic derecho sobre `AuthViewModelTest` → **Run 'AuthViewModelTest'**.

## Si falla

| Síntoma | Causa probable |
|---|---|
| Mensaje "No pudimos obtener tu cuenta de Google" | No hay cuenta de Google en el emulador, o el **package name / SHA-1** no coincide con el cliente Android de Google Cloud, o el `GOOGLE_WEB_CLIENT_ID` es del cliente equivocado (debe ser el **Web**) |
| Google dice "Acceso bloqueado" / `access_denied` | El correo no está en **Test users** de la pantalla de consentimiento |
| Mensaje "No se pudo iniciar sesión con Google" (el selector sí abrió) | Supabase rechazó el token: revisar que Google esté activado, que el **Client ID Web** esté en *Client IDs* y que *Skip nonce check* esté desactivado. En Logcat filtrar por `AuthRestException` |
| No pasa nada al cerrar el selector | Es lo esperado: cerrar el selector no muestra error |
| iPhone: "Próximamente" | Esperado: el login con Google solo está en Android |
| Cambió el SHA-1 (otra computadora, otro usuario de Windows) | Registrar el nuevo SHA-1 en Google Cloud; puede tardar unos minutos en aplicar |
