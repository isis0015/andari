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
