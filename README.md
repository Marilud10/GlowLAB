# 🌻 GlowLab

Tienda web de maquillaje con catálogo, carrito, cuentas de clientas con puntos y niveles, y un panel de administración completo.

Tiene tres partes:

| Parte | Tecnología | Carpeta |
|---|---|---|
| Frontend | HTML + CSS + JavaScript (sin frameworks) | `frontend/` |
| Backend (API REST) | Java 21 · Spring Boot 4.2.0 · Spring Security 7 · JPA/Hibernate 7 | `backend/` |
| Base de datos | MySQL · base `glowlab_db` | `database/` |

```
Navegador (frontend)  ──fetch + Authorization: Bearer──►  Spring Boot :8081/api  ──JDBC──►  MySQL glowlab_db
                      ◄──────────── JSON ───────────────
```

---

## 📚 Documentación

| Documento | Qué tiene |
|---|---|
| [Documentación del proyecto (PDF)](docs/GlowLab_documentacion_proyecto.pdf) | Documento completo: objetivos, arquitectura, base de datos, seguridad, API, frontend y manual de uso |
| [Guía de estudio (PDF)](docs/GlowLab_guia_de_estudio.pdf) | Cómo se conecta todo, qué hace cada archivo, dónde están los tokens y preguntas de repaso |
| [Diagrama de la base de datos](docs/diagrama_base_datos.png) | Diagrama lógico de las 17 tablas y sus relaciones (editable en `database/diagram_3nf.drawio`) |
| [Arquitectura](docs/arquitectura.png) | Cómo se comunican el frontend, el backend y MySQL |
| Swagger | `http://localhost:8081/swagger-ui.html` con el backend encendido |

![Diagrama de la base de datos](docs/diagrama_base_datos.png)

> En el diagrama, `categorias` aún no muestra las columnas `prefijo` y `ultimo_codigo` que se agregaron para el código automático (ver [Base de datos](#base-de-datos)).

---

## Contenido

1. [Funcionalidades](#funcionalidades)
2. [Cómo correr el proyecto](#cómo-correr-el-proyecto)
3. [Estructura de carpetas](#estructura-de-carpetas)
4. [Arquitectura del backend](#arquitectura-del-backend)
5. [Seguridad y tokens JWT](#seguridad-y-tokens-jwt)
6. [Rutas de la API](#rutas-de-la-api)
7. [Base de datos](#base-de-datos)
8. [Errores de la API](#errores-de-la-api)
9. [Pruebas, Swagger y Postman](#pruebas-swagger-y-postman)
10. [Historial de cambios](#historial-de-cambios)
11. [Equipo](#equipo)

---

## Funcionalidades

**Tienda (visitante y clienta)**
- Inicio con banner, categorías, **Kit Top Ventas** (las 3 variantes más vendidas con 15 % de descuento), favoritos y ofertas.
- Catálogo con búsqueda y filtros por categoría, marca y acabado; cada producto tiene sus tonos (variantes).
- Carrito guardado en el navegador y compra como invitada o con cuenta. El backend recalcula precios y descuenta el stock en una sola transacción.
- Seguimiento del pedido con código y comprobante en `.txt`.

**Mi cuenta (clienta)**
- Registro e inicio de sesión con código único (`GLOW-1042`) o correo + contraseña.
- **Puntos y niveles**: 1 punto por cada $1.000; el nivel da un % de descuento.
- Perfil, foto, cambio de contraseña, alertas por correo, historial de pedidos, devoluciones (30 días) y buzón de sugerencias.

**Panel de administración**
- Resumen con los números de la tienda.
- Inventario de tonos: crear, editar, reponer stock, ocultar y eliminar; subir fotos; importar el catálogo desde `.txt`.
- **Código automático por categoría**: al crear un producto en "Uñas" recibe `GL-UNA-01`, luego `GL-UNA-02`… El contador vive en MySQL.
- **Categorías y marcas**: crear, renombrar y eliminar (solo si no tienen productos).
- Pedidos y cambio de estado, ofertas, banner del inicio, alertas de stock, devoluciones, sugerencias, clientas, correos enviados y reportes `.txt`.

---

## Cómo correr el proyecto

### Requisitos
- **JDK 21** (en IntelliJ: *File → Project Structure → SDK 21*).
- **MySQL 8** y **MySQL Workbench**.
- IntelliJ IDEA (o cualquier IDE con Maven). El proyecto trae Maven Wrapper (`mvnw`), no hace falta instalar Maven.

### 1. Crear la base de datos (solo la primera vez)
En MySQL Workbench abran `database/glowlab_db.sql` y ejecútenlo completo (⚡ Run).
Se crea la base `glowlab_db` con sus tablas, datos de ejemplo, trigger, procedimiento, función y evento.

> ⚠️ No lo vuelvan a ejecutar si la base ya existe: sale `Table 'clientes' already exists`. Las columnas nuevas las agrega Hibernate solo al arrancar (`spring.jpa.hibernate.ddl-auto=update`).

### 2. Poner **su** contraseña de MySQL
En `backend/src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/glowlab_db
spring.datasource.username=root
spring.datasource.password=SU_CONTRASEÑA_DE_MYSQL
```

> ⚠️ **No suban su contraseña a GitHub.** Al hacer commit, desmarquen `application.properties` si solo cambiaron la contraseña. Si cada una tiene una distinta, el que la suba le dañará el arranque a las demás.

Si al arrancar sale `Access denied for user 'root'@'localhost'` (error 1045), la contraseña no es la correcta. Si sale `Unknown database 'glowlab_db'` (error 1049), falta el paso 1.

### 3. Arrancar el backend
Abran la carpeta `backend/` en IntelliJ y ejecuten `BackendApplication` (botón ▶).
Cuando la consola muestre `✨ GlowLab API lista en http://localhost:8081/api`, está listo.

O por consola:
```bash
cd backend
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

### 4. Abrir el frontend
Abran `frontend/index.html` en el navegador (o con Live Server). La URL de la API está en `frontend/js/app.js`:
```js
const API_URL = "http://localhost:8081/api";
```

### Cuenta de administradora
| Usuario | Contraseña |
|---|---|
| `admin` | `GlowLab2026*` |

Se crea sola la primera vez que arranca el backend (`glowlab.admin.usuario` / `glowlab.admin.password` en `application.properties`). Se puede cambiar desde el panel.

---

## Estructura de carpetas

```
GlowLAB/
├── backend/
│   ├── pom.xml                     dependencias (Spring Boot 4.2.0, Java 21)
│   ├── postman_collection.json     pruebas de la API para Postman
│   └── src/
│       ├── main/java/GlowLab/Backend/
│       │   ├── BackendApplication.java   punto de entrada (main)
│       │   ├── config/        SecurityConfig, WebConfig, OpenApiConfig
│       │   ├── controller/    15 controladores REST (reciben HTTP)
│       │   ├── dto/           14 DTO: lo que entra y sale en JSON (+ validaciones)
│       │   ├── entity/        17 entidades @Entity = tablas
│       │   ├── exception/     excepciones propias + GlobalExceptionHandler
│       │   ├── observer/      patrón Observer (puntos, stock, correos)
│       │   ├── repository/    17 interfaces JpaRepository
│       │   ├── security/      JwtService, CuentaUserDetailsService, CuentaVigenteValidator, SecurityProblemHandlers
│       │   ├── service/       15 servicios con las reglas de negocio
│       │   └── util/          archivos .txt, correos, validaciones de texto
│       ├── main/resources/
│       │   ├── application.properties
│       │   ├── data-import/catalogo_inicial.txt
│       │   └── META-INF/additional-spring-configuration-metadata.json
│       └── test/java/…    pruebas (MockMvc + Mockito)
├── database/
│   ├── glowlab_db.sql       script de la base
│   └── diagram_3nf.drawio   diagrama de la base (3FN)
├── docs/                    documentación (PDF e imágenes)
└── frontend/
    ├── index.html · catalogo.html · cliente.html · admin.html
    ├── css/   styles.css (paleta girasol), uno por página, responsive.css, effects.css
    └── js/    app.js (compartido: API, tokens, carrito, avisos) + uno por página
```

---

## Arquitectura del backend

```
Petición HTTP
   │
   ▼
SecurityFilterChain   valida el token (config/SecurityConfig)
   ▼
Controller            recibe la petición y devuelve JSON (DTO)
   ▼
Service               reglas de negocio + @Transactional
   ▼
Repository            JpaRepository → consultas a MySQL
   ▼
Entity                clases @Entity mapeadas a las tablas (Hibernate)
```

| Patrón | Dónde | Para qué |
|---|---|---|
| Capas | controller → service → repository → entity | Cada clase con una sola responsabilidad |
| DTO | `dto/` | No exponer entidades y validar la entrada (Jakarta Validation) |
| Repository | `repository/` | Consultas con Spring Data JPA (y JPQL con `@Query`) |
| Observer | `observer/` + `VentaService` | Al confirmar una compra se avisa a `FidelizacionObserver` (puntos), `AlertaStockObserver` (stock bajo) y `CorreoExclusivosObserver` (correos) |
| Inyección de dependencias | constructores | Spring crea y conecta los `@Service`, `@RestController`… |
| Manejo global de errores | `GlobalExceptionHandler` | Todos los errores con el mismo formato (RFC 9457) |

---

## Seguridad y tokens JWT

La API es **sin estado (STATELESS)**: el servidor no guarda sesiones. Al iniciar sesión entrega un **token JWT firmado (HS256)** y el navegador lo manda en cada petición protegida:

```
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
```

**Flujo**
1. `POST /api/admin/login` o `/api/clientes/login` con usuario y contraseña.
2. `AuthService` valida con `AuthenticationManager` + **BCrypt** (las contraseñas nunca se guardan en texto plano).
3. `JwtService.emitir()` firma el token con `commerce.jwt.secret`.
4. Se responde un `TokenResponse` (`accessToken`, `tokenType: Bearer`, `expiresIn`, `expiresAt`…).
5. El navegador lo guarda y `api()` de `app.js` lo agrega en cada petición.
6. En cada petición, `JwtDecoder` revisa firma y vencimiento, y `CuentaVigenteValidator` revisa que la cuenta exista y no haya cambiado su contraseña.

**Dónde está cada cosa**

| Qué | Dónde |
|---|---|
| Clave secreta | `application.properties` → `commerce.jwt.secret` (o variable de entorno `COMMERCE_JWT_SECRET`) |
| Duración | `commerce.jwt.minutos-admin=480` (8 h) · `commerce.jwt.minutos-cliente=10080` (7 días) |
| Encoder, decoder y rutas protegidas | `config/SecurityConfig.java` |
| Creación del token | `security/JwtService.java` → `emitir()` |
| Login | `service/AuthService.java` · `controller/AuthController.java` |
| Validación extra | `security/CuentaVigenteValidator.java` |
| Respuestas 401 / 403 | `security/SecurityProblemHandlers.java` |
| Token de la clienta en el navegador | `localStorage` → `glowlab_token_cliente` |
| Token del admin en el navegador | `sessionStorage` → `glowlab_admin` (se borra al cerrar la pestaña) |
| Envío del token | `frontend/js/app.js` → `tokenPara()` y `api()` |

**Claims del token**: `sub` (usuario o código de la clienta), `iat`, `exp`, `scope` (`ADMIN` o `CLIENTE`), `id_cliente` (solo clientas) y `pwd` (huella de la contraseña vigente, para invalidar tokens viejos cuando cambia la contraseña).

**Permisos**

| Rutas | Quién |
|---|---|
| `/api/admin/**` | Solo token `ADMIN` (menos `/api/admin/login` y `/logout`) |
| `/api/clientes/yo/**` | Solo token `CLIENTE` |
| Resto de `/api/**` | Público |

`401` = sin token, token alterado, vencido o de una cuenta que cambió su contraseña · `403` = token válido pero del tipo equivocado.

---

## Rutas de la API

Base: `http://localhost:8081/api` · 68 rutas en total.

<details>
<summary><b>Públicas</b></summary>

| Método | Ruta | Para qué |
|---|---|---|
| POST | `/admin/login` · `/clientes/login` | Iniciar sesión (devuelve el token) |
| POST | `/clientes` | Registro de clienta |
| POST | `/clientes/primera-clave` | Crear contraseña en cuentas antiguas |
| POST | `/admin/logout` · `/clientes/logout` | Cerrar sesión |
| GET | `/catalogo` · `/filtros` · `/categorias` | Catálogo, filtros y categorías |
| GET | `/combo-top` · `/ultimas-unidades` · `/ofertas` · `/banner` | Secciones de la tienda |
| POST | `/carrito/resumen` · `/compras` | Totales del carrito y compra |
| GET | `/checkout/opciones` · `/opciones-postventa` | Pago, entrega y devoluciones |
| GET | `/pedidos/{codigoSeguimiento}` · `/ventas/{id}/comprobante` | Seguimiento y comprobante |
| POST | `/sugerencias` | Buzón |
</details>

<details>
<summary><b>Clienta (token CLIENTE)</b></summary>

| Método | Ruta | Para qué |
|---|---|---|
| GET | `/clientes/yo` | Mis datos, nivel y puntos |
| PUT / POST | `/clientes/yo/perfil` · `/avatar` · `/password` · `/alertas` | Editar cuenta |
| GET | `/clientes/yo/pedidos` · `/correos` · `/sugerencias` | Mi historial |
| GET / POST | `/clientes/yo/devoluciones` | Devoluciones |
</details>

<details>
<summary><b>Administradora (token ADMIN)</b></summary>

| Método | Ruta | Para qué |
|---|---|---|
| GET | `/admin/resumen` | Panel |
| GET POST PUT DELETE | `/admin/inventario` · `/admin/variantes/{id}` · `/admin/variantes/{id}/reponer` | Inventario de tonos |
| DELETE PUT POST | `/admin/productos/{id}` · `/admin/productos/{id}/visibilidad` · `/admin/imagenes` · `/admin/importar` | Productos, fotos, importar |
| GET POST PUT DELETE | `/admin/categorias` · `/admin/categorias/siguiente-codigo?categoria=Uñas` | Categorías y próximo código |
| GET POST PUT DELETE | `/admin/marcas` | Marcas |
| GET PUT | `/admin/pedidos` · `/admin/pedidos/{id}/estado` | Pedidos |
| GET POST PUT DELETE | `/admin/ofertas` · PUT `/admin/banner` | Ofertas y banner |
| GET PUT | `/admin/alertas` · `/admin/devoluciones` · `/admin/sugerencias` | Alertas, devoluciones, buzón |
| GET PUT DELETE | `/admin/clientes` · GET `/admin/correos` | Clientas y correos |
| GET / PUT | `/admin/exportar/{tipo}` · `/admin/password` | Reportes y contraseña |
</details>

---

## Base de datos

`glowlab_db` tiene 17 tablas:

| Grupo | Tablas |
|---|---|
| Catálogo | `marcas`, `categorias`, `productos`, `variantes_producto` |
| Ventas | `ventas`, `detalle_venta`, `pedidos`, `pedido_historial` |
| Cuentas | `clientes`, `administradores` |
| Tienda | `ofertas`, `banner_inicio`, `alertas_stock` |
| Postventa | `devoluciones`, `devolucion_items`, `sugerencias`, `correos_enviados` |

| Objeto | Nombre | Qué hace |
|---|---|---|
| Función | `fn_porcentaje_descuento(puntos)` | % de descuento según los puntos (100 → 5 %, 300 → 10 %) |
| Procedimiento | `sp_actualizar_nivel_cliente(id)` | Recalcula el nivel después de cada compra |
| Trigger | `trg_after_insert_detalle_venta` | Crea la alerta cuando una venta deja el stock bajo el mínimo |
| Evento | `evt_limpiar_alertas_antiguas` | Cada día borra alertas atendidas de hace más de 30 días |

**Código automático**: `categorias.prefijo` (ej. `UNA`) + `categorias.ultimo_codigo` (contador). Al crear un tono se ejecuta `UPDATE categorias SET ultimo_codigo = ultimo_codigo + 1` y se arma `GL-UNA-01`. La fila queda bloqueada hasta el commit, así que nunca se repite un código.

---

## Errores de la API

Todos los errores salen en formato **RFC 9457** (`application/problem+json`):

```json
{
  "type": "urn:glowlab:problema:validacion",
  "title": "Datos no válidos",
  "status": 400,
  "detail": "Revisa los datos marcados.",
  "instance": "urn:uuid:3f1c…",
  "errors": { "nombre": ["Escribe el nombre de la marca."] }
}
```

| Código | Cuándo |
|---|---|
| 400 | Datos con formato inválido (Jakarta Validation) |
| 401 | Sin token, token inválido/vencido o credenciales incorrectas |
| 403 | Sin permiso para la ruta |
| 404 | No existe |
| 409 | Conflicto (marca repetida, categoría con productos…) |
| 422 | Regla de negocio (devolución fuera de plazo…) |
| 500 | Error inesperado; `instance` es el código para buscar en el log |

En el frontend, `app.js` convierte la respuesta en un `ErrorApi` y muestra un aviso (toast).

---

## Pruebas, Swagger y Postman

- **Pruebas** (37): `cd backend && ./mvnw test`. Necesitan MySQL corriendo para `contextLoads`.
- **Swagger**: con el backend encendido, `http://localhost:8081/swagger-ui.html`. Usen *Authorize* y peguen el token del login.
- **Postman**: importen `backend/postman_collection.json` (`baseUrl` = `http://localhost:8081/api`). El login guarda el token solo.

---

## Historial de cambios

| Versión | Cambio |
|---|---|
| v1 | Tienda base: catálogo, carrito, compra, clientas, panel de admin, base de datos con trigger, procedimiento, función y evento. |
| v2 | JPA/Hibernate con repositorios y entidades; estructura de Spring Initializr (paquete `GlowLab.Backend`). |
| v3 | Errores RFC 9457 (`ProblemDetail`) y validaciones con Jakarta Validation. |
| v4 | Spring Boot 4.2.0 + Java 21; seguridad con **JWT HS256** y BCrypt (`SecurityConfig`, `security/`, `AuthController`); Swagger y colección de Postman; Javadoc en los DTO; el frontend envía el token Bearer y muestra avisos. |
| #25 | Revisión de errores menores: aviso 401 en el panel, 0 advertencias de compilación, metadatos de las propiedades `glowlab.*`. |
| #26 | **Código automático por categoría** (`GL-UNA-01`…) y **gestión de marcas** desde el admin; arreglo del campo precio que no dejaba guardar precios redondos. |

Toda la documentación está en la carpeta [`docs/`](docs/).

---

## Equipo

- Marilud Uribe
- Valeria Lizcano Arenas
- Crisbely Graterol

Proyecto académico · 2026
