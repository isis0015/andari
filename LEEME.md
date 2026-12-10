# Andarí

## 1. Descripción

Andarí es una app de tienda de huaraches artesanales (secciones Dama, Caballero y Niño) hecha con
**Kotlin Multiplatform (KMP)** y **Compose Multiplatform**. La navegación y los ViewModels usan
**PreCompose** (`moe.tlaster.precompose`).

El proyecto Gradle tiene dos módulos (`settings.gradle.kts`):

- `androidApp` – app de Android; solo arranca y muestra `App()` del módulo compartido.
- `shared` – todo el código común: navegación, pantallas, ViewModel, dominio, datos, modelos,
  imágenes y fuentes.

## 2. Mapa de carpetas

`shared/src/commonMain/kotlin/com/example/andari/`

```
App.kt                     Punto de entrada: PreComposeApp, NavHost (rutas) y creación del ViewModel
data/
  Manager.kt               Fuente de datos en memoria (carrito, favoritos, pedidos)
  RepoImpl.kt              Implementación de Repository; delega en Manager
domain/
  Repository.kt            Interfaz del repositorio (contrato que usa el ViewModel)
model/
  Producto.kt              Producto y Catalogo
  CartItem.kt              Elemento del carrito
  Favorito.kt              Producto favorito
  Pedido.kt                Pedido y DatosPedido
presentation/
  ViewModel.kt             ViewModel de PreCompose; expone UIState con StateFlow
ui/
  components/Lienzo.kt     Ayudantes para colocar elementos con coordenadas de Figma
  screens/                 Pantallas (*Screen.kt): Inicio, Login, Recuperar, CrearCuenta,
                           MenuDama (incluye Caballero y Niño), Articulo, Carrito, Favoritos,
                           Perfil, Pedido, CompraRealizada
  theme/
    AndariColores.kt       Colores
    Fuentes.kt             Fuentes
```

Recursos (imágenes y fuentes): `shared/src/commonMain/composeResources/` (`drawable/`, `font/`).

## 3. Arquitectura

```
Screen  ->  ViewModel  ->  Repository (interfaz, domain)  ->  RepoImpl + Manager (data)
```

- **Screen** (`ui/screens`): solo dibuja. Recibe datos ya listos y callbacks (`onX = { ... }`)
  desde `App.kt`.
- **ViewModel** (`presentation`): guarda el estado (`UIState`) y llama al `Repository`.
- **Repository** (`domain`): interfaz; define qué operaciones existen.
- **RepoImpl + Manager** (`data`): implementación real; `RepoImpl` delega en `Manager`.

El cableado se hace en `App.kt`: `ViewModel(RepoImpl(Manager))`.

**Regla: las pantallas no tocan datos.** Una pantalla nunca importa ni usa `Manager`, `RepoImpl`,
`Repository` ni `Catalogo` directamente. Todo pasa por el ViewModel. Si una pantalla necesita un
dato nuevo, se agrega al `Repository` → `RepoImpl` → `Manager`, se expone en el `ViewModel` y se
pasa a la pantalla como parámetro desde `App.kt`.

## 4. Convenciones

- **Nombres en español**: clases, funciones, variables, rutas y archivos
  (`agregarAlCarrito`, `CarritoScreen`, `/menu_dama`).
- **Ramas**: `t-XX/st-N` (tarea XX, subtarea N), por ejemplo `t-01/st-1`. Se crean desde
  `development`.
- **Commits pequeños**: un cambio lógico por commit, con mensaje claro en español.
- **Nunca hacer push a `main`.** Los cambios entran por Pull Request.

## 5. Build

```
./gradlew :androidApp:assembleDebug
```

En Windows (PowerShell/cmd): `.\gradlew.bat :androidApp:assembleDebug`.

## 6. Seguridad

**Prohibido poner claves, tokens, contraseñas o URLs privadas en el código** (ni en Kotlin, ni en
Gradle, ni en recursos). Los valores locales van en archivos ignorados por git, como
`local.properties`, que nunca se sube.

## 7. API de código postal (COPOMEX)

En la pantalla **Pedido**, al escribir los 5 dígitos del código postal la app consulta
[COPOMEX](https://api.copomex.com/documentacion/) y llena **Estado** y **Ciudad o municipio**; si el
código tiene varias colonias muestra la lista para elegir una. Los campos siguen editables: si la API
falla o no hay internet, la dirección se escribe a mano y el pedido se puede enviar igual.

- Código: `data/CodigoPostalManager.kt` → `RepoImpl.consultarCodigoPostal` →
  `ViewModel.buscarCodigoPostal` → `PedidoScreen` (parámetros `codigoPostal` y `onCodigoPostal`).
- Token: `COPOMEX_TOKEN` en `local.properties`. Si no está, se usa `pruebas`, que responde
  **datos inventados** y no gasta consultas (sirve para probar el flujo).
- El plan gratis solo trae **50 consultas**: el ViewModel guarda cada código ya consultado y no lo
  vuelve a pedir mientras la app está abierta. Usar el token real solo para la demo final.

## 8. APK y Appetize

El workflow `.github/workflows/apk-appetize.yml` compila el APK de debug en GitHub Actions para
descargarlo o probar la app en el navegador con [Appetize.io](https://appetize.io).

**Cuándo corre:** en push a `development` y `main`, en cada Pull Request hacia `development` y a
mano desde **Actions → APK debug + Appetize → Run workflow**.

**Qué hace:**

1. Crea `local.properties` en el runner a partir de los secrets (nunca se imprime y se borra al final).
2. Si existe `DEBUG_KEYSTORE_BASE64`, lo restaura en `~/.android/debug.keystore` para firmar el APK
   con el mismo keystore de siempre. Si no existe, compila igual pero deja un aviso: el login con
   Google no funcionará en Appetize.
3. Compila con `./gradlew :androidApp:assembleDebug` y corre las pruebas con
   `./gradlew :shared:testAndroidHostTest`. Si una prueba falla, el workflow falla.
4. Renombra el APK a `andari-<rama>-<sha corto>.apk` y lo sube como artefacto (dura 14 días).
5. En push o ejecución manual (no en PR), si existe `APPETIZE_API_TOKEN`, lo sube a Appetize y deja
   el enlace en el resumen de la ejecución.
6. En push a `development`, reemplaza el pre-release **`apk-development`**, que siempre trae solo
   el APK más reciente.

### Secrets

Se crean en **Settings → Secrets and variables → Actions → New repository secret**. Ningún valor
va en el código ni en el workflow.

| Secret | ¿Obligatorio? | Para qué |
|---|---|---|
| `SUPABASE_URL` | Sí | Igual que en `local.properties` |
| `SUPABASE_ANON_KEY` | Sí | Igual que en `local.properties` |
| `GOOGLE_WEB_CLIENT_ID` | Sí | Igual que en `local.properties` |
| `COPOMEX_TOKEN` | No | Si falta se usa `pruebas` (datos inventados) |
| `DEBUG_KEYSTORE_BASE64` | No | Keystore de debug fijo para "Continuar con Google" |
| `APPETIZE_API_TOKEN` | No | Subir el APK a Appetize automáticamente |
| `APPETIZE_PUBLIC_KEY` | No | Actualizar siempre la misma app de Appetize (el enlace no cambia) |

Los PR que vienen de un fork no reciben secrets, así que en ellos el build falla.

### Descargar el APK

- **Desde una ejecución:** Actions → elegir la ejecución → sección **Artifacts** → descargar
  `andari-<rama>-<sha>.apk` (viene dentro de un .zip).
- **Último de development:** pestaña **Releases** → pre-release **`apk-development`**
  (`https://github.com/isis0015/andari/releases/tag/apk-development`).

### Subirlo a Appetize

- **Automático:** crear el secret `APPETIZE_API_TOKEN` (Appetize → Account → API token). Después de
  la primera subida, copiar el `publicKey` del enlace (`https://appetize.io/app/<publicKey>`) al
  secret `APPETIZE_PUBLIC_KEY` para que las siguientes subidas actualicen esa misma app.
- **A mano:** en [appetize.io/upload](https://appetize.io/upload) subir el `.apk` descargado
  (descomprimido) y abrir el enlace que da.

### Keystore fijo para "Continuar con Google"

Google solo acepta el login si el SHA-1 del certificado que firmó el APK está registrado. Para que el
APK de Actions use el mismo keystore que tu compu:

1. Convertir tu keystore de debug a base64 (PowerShell en Windows) y guardarlo en el secret
   `DEBUG_KEYSTORE_BASE64`:

   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("$env:USERPROFILE\.android\debug.keystore"))
   ```

2. Ver su SHA-1:

   ```powershell
   keytool -list -v -keystore "$env:USERPROFILE\.android\debug.keystore" -alias androiddebugkey -storepass android
   ```

3. En Google Cloud Console → **APIs y servicios → Credenciales**, registrar ese SHA-1 en un cliente
   OAuth de tipo **Android** con el paquete `com.example.andari`.

El keystore usa el alias `androiddebugkey` y las contraseñas `android` (los valores por defecto de
Android). Es solo de debug: no sirve para publicar en Play Store.

## 9. Versión de iPhone (Appetize)

Nadie del equipo tiene Mac, así que la app de iPhone se compila en GitHub Actions con el workflow
`.github/workflows/ios-appetize.yml`. Genera un **build de simulador** (no un `.ipa`), que es lo
único que acepta Appetize para iOS.

**Cuándo corre:** en push a `development`, en cada Pull Request hacia `development` y a mano desde
**Actions → iOS simulador + Appetize → Run workflow**.

**Qué hace** (en un runner `macos-latest` con la versión estable más reciente de Xcode):

1. Crea `local.properties` desde los mismos secrets que el workflow de Android (sección 8). No se
   imprime y se borra al final.
2. Compila el framework `Shared` de Kotlin para simulador **arm64** (no hay target `iosX64`).
3. Compila `iosApp/iosApp.xcodeproj` en Debug para el simulador, solo arm64 y **sin firmar** (no se
   necesita cuenta de Apple ni `TEAM_ID`).
4. Revisa con `lipo` que `Andari.app` es arm64 y que trae el código de `Shared`.
5. Comprime `Andari.app` en `andari-ios-<rama>-<sha corto>.zip` y lo sube como artefacto (dura 14 días).
6. En push a `development`, reemplaza el pre-release **`ios-development`**, que siempre trae solo
   el zip más reciente.
7. En push o ejecución manual (no en PR), si existen los secrets `APPETIZE_API_TOKEN` y
   `APPETIZE_IOS_PUBLIC_KEY`, actualiza la app de iOS en Appetize.

### Descargar el .zip

- **Desde una ejecución:** Actions → elegir la ejecución → sección **Artifacts** →
  `andari-ios-<rama>-<sha>.zip`. GitHub lo entrega dentro de **otro** .zip: descomprime ese primero
  y quédate con `andari-ios-....zip` (ese **no** se descomprime).
- **Último de development:** pestaña **Releases** → pre-release **`ios-development`**
  (`https://github.com/isis0015/andari/releases/tag/ios-development`). Ahí el zip ya viene listo.

### Subirlo a Appetize

- **A mano:** en [appetize.io/upload](https://appetize.io/upload) elegir el `andari-ios-....zip`
  **tal cual** (sin descomprimir), plataforma **iOS**, y abrir el enlace que da. Usar un dispositivo
  con iOS 18.2 o más nuevo (la app pide iOS 18.2 como mínimo).
- **Automático:** después de subirla a mano la primera vez, copiar el `publicKey` del enlace
  (`https://appetize.io/app/<publicKey>`) al secret **`APPETIZE_IOS_PUBLIC_KEY`**. Es un secret
  distinto a `APPETIZE_PUBLIC_KEY` para no pisar la app de Android. También hace falta
  `APPETIZE_API_TOKEN` (el mismo de Android).

### Login en iPhone

En iPhone, **"Continuar con Google" todavía no está**: el botón muestra "Próximamente". Para probar
la app en Appetize hay que entrar con **correo y contraseña** (o crear una cuenta así).
