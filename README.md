<div align="center">

# 🌻 GlowLab

**Tienda web de maquillaje** con catálogo, carrito, cuentas de clientas con puntos y niveles, y un panel de administración completo.

![Java](https://img.shields.io/badge/Java-21-C86B0A)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-6DB33F)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1)
![JWT](https://img.shields.io/badge/Seguridad-JWT%20HS256-F6C33B)
![Frontend](https://img.shields.io/badge/Frontend-HTML%20%7C%20CSS%20%7C%20JS-3B2A1A)

[Documentación](#-documentación) · [Inicio rápido](#-inicio-rápido) · [Funcionalidades](#-funcionalidades) · [Tokens JWT](#-seguridad-y-tokens-jwt) · [API](#-rutas-de-la-api)

</div>

---

## 📌 ¿Qué es GlowLab?

GlowLab tiene tres partes que corren por separado y se comunican por HTTP:

| Parte | Tecnología | Carpeta |
|---|---|---|
| **Frontend** | HTML + CSS + JavaScript (sin frameworks) | `frontend/` |
| **Backend** (API REST) | Java 21 · Spring Boot 4.2.0 · Spring Security 7 · JPA / Hibernate 7 | `backend/` |
| **Base de datos** | MySQL · base `glowlab_db` | `database/` |

```
Navegador (frontend) ── fetch + Authorization: Bearer ──►  Spring Boot :8081/api ── JDBC ──►  MySQL glowlab_db
                     ◄──────────────── JSON ────────────
```

El navegador **nunca** se conecta directo a MySQL: todo pasa por la API.

---

## 📚 Documentación

| Documento | Qué tiene |
|---|---|
| [Documentación del proyecto (PDF)](docs/GlowLab_documentacion_proyecto.pdf) | Objetivos, arquitectura, base de datos, seguridad, API, frontend y manual de uso |
| [Guía de estudio (PDF)](docs/GlowLab_guia_de_estudio.pdf) | Cómo se conecta todo, qué hace cada archivo, dónde están los tokens y preguntas de repaso |
| [Diagrama de la base de datos](docs/diagrama_base_datos.png) | Las 17 tablas y sus relaciones (editable en `database/diagram_3nf.drawio`) |
| [Arquitectura](docs/arquitectura.png) | Cómo se comunican frontend, backend y MySQL |
| Swagger | `http://localhost:8081/swagger-ui.html` (con el backend encendido) |
| Postman | `backend/postman_collection.json` |

---

## 🚀 Inicio rápido

### Requisitos
- **JDK 21** (IntelliJ: *File → Project Structure → SDK 21*)
- **MySQL 8** y **MySQL Workbench**
- **IntelliJ IDEA** u otro IDE con Maven (el proyecto trae Maven Wrapper `mvnw`)

### 1️⃣ Crear la base de datos (solo la primera vez)
Abran `database/glowlab_db.sql` en MySQL Workbench y ejecútenlo completo (⚡ **Run**).

> ⚠️ No lo vuelvan a ejecutar si la base ya existe (sale `Table 'clientes' already exists`). Las columnas nuevas las agrega Hibernate solo al arrancar.

### 2️⃣ Configurar su contraseña de MySQL
En `backend/src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/glowlab_db
spring.datasource.username=root
spring.datasource.password=SU_CONTRASEÑA_DE_MYSQL
```

> 🔒 **No suban su contraseña a GitHub.** Si solo cambiaron la contraseña, desmarquen `application.properties` al hacer commit.

### 3️⃣ Arrancar el backend
Ejecuten `BackendApplication` en IntelliJ (botón ▶) o por consola:

```bash
cd backend
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

Está listo cuando la consola muestra: `✨ GlowLab API lista en http://localhost:8081/api`

### 4️⃣ Abrir el frontend
Abran `frontend/index.html` en el navegador (o con Live Server).
La dirección de la API está en `frontend/js/app.js` → `const API_URL = "http://localhost:8081/api";`

### 🔑 Cuenta de administradora

| Usuario | Contraseña |
|---|---|
| `admin` | `GlowLab2026*` |

Se crea sola la primera vez que arranca el backend y se puede cambiar desde el panel.

### 🛠️ Si algo falla

| Mensaje en la consola | Causa | Solución |
|---|---|---|
| `Access denied for user 'root'@'localhost'` (1045) | Contraseña de MySQL incorrecta | Corregir `spring.datasource.password` |
| `Unknown database 'glowlab_db'` (1049) | Falta crear la base | Ejecutar `database/glowlab_db.sql` |
| `Port 8081 was already in use` | El backend ya está corriendo | Detener la ejecución anterior (■) |
| `No hay conexión con el servidor` (en la página) | El backend está apagado | Arrancar `BackendApplication` |

---

## ✨ Funcionalidades

<table>
<tr>
<td valign="top" width="33%">

**🛍️ Tienda**
- Inicio con banner, categorías, favoritos y ofertas
- **Kit Top Ventas**: las 3 variantes más vendidas con 15 % de descuento
- Catálogo con búsqueda y filtros (categoría, marca, acabado)
- Carrito y compra como invitada o con cuenta
- Seguimiento del pedido y comprobante `.txt`

</td>
<td valign="top" width="33%">

**💛 Mi cuenta**
- Registro e inicio de sesión con código (`GLOW-1042`) o correo
- **Puntos y niveles**: 1 punto por cada $1.000; el nivel da descuento
- Perfil, foto y cambio de contraseña
- Historial de pedidos
- Devoluciones (30 días) y buzón de sugerencias
- Alertas por correo de productos exclusivos

</td>
<td valign="top" width="33%">

**🧰 Panel de administración**
- Resumen con los números de la tienda
- Inventario: crear, editar, reponer, ocultar y eliminar tonos
- **Código automático** por categoría: `GL-UNA-01`, `GL-UNA-02`…
- **Categorías y marcas**
- Pedidos, ofertas, banner y alertas de stock
- Devoluciones, clientas, correos y reportes `.txt`
- Importar catálogo desde `.txt`

</td>
</tr>
</table>

---

## 🗂️ Estructura del proyecto

```
GlowLAB/
├── backend/
│   ├── pom.xml                       dependencias (Spring Boot 4.2.0, Java 21)
│   ├── postman_collection.json       pruebas de la API
│   └── src/
│       ├── main/java/GlowLab/Backend/
│       │   ├── BackendApplication.java   punto de entrada
│       │   ├── config/        SecurityConfig · WebConfig · OpenApiConfig
│       │   ├── controller/    15 controladores REST
│       │   ├── dto/           14 DTO (entrada/salida JSON + validaciones)
│       │   ├── entity/        17 entidades = tablas
│       │   ├── exception/     excepciones + GlobalExceptionHandler
│       │   ├── observer/      patrón Observer (puntos, stock, correos)
│       │   ├── repository/    17 repositorios JPA
│       │   ├── security/      JwtService · CuentaUserDetailsService · CuentaVigenteValidator · SecurityProblemHandlers
│       │   ├── service/       15 servicios (reglas de negocio)
│       │   └── util/          archivos .txt · correos · texto
│       ├── main/resources/    application.properties · catálogo inicial
│       └── test/              pruebas (MockMvc + Mockito)
├── database/
│   ├── glowlab_db.sql         script de la base
│   └── diagram_3nf.drawio     diagrama editable
├── docs/                      documentación (PDF e imágenes)
└── frontend/
    ├── index.html · catalogo.html · cliente.html · admin.html
    ├── css/                   estilos (paleta girasol) + responsive
    └── js/                    app.js (API, tokens, carrito, avisos) + uno por página
```

---

## 🏗️ Arquitectura del backend

```
Petición HTTP
   ▼
SecurityFilterChain   valida el token JWT
   ▼
Controller            recibe la petición y responde JSON (DTO)
   ▼
Service               reglas de negocio + @Transactional
   ▼
Repository            JpaRepository → consultas a MySQL
   ▼
Entity                clases @Entity = tablas (Hibernate)
```

| Patrón | Dónde | Para qué |
|---|---|---|
| **Capas** | controller → service → repository → entity | Una responsabilidad por clase |
| **DTO** | `dto/` | No exponer entidades y validar la entrada |
| **Repository** | `repository/` | Consultas con Spring Data JPA y JPQL |
| **Observer** | `observer/` + `VentaService` | Al confirmar una compra se avisa a puntos, stock y correos |
| **Inyección de dependencias** | constructores | Spring crea y conecta los componentes |
| **Manejo global de errores** | `GlobalExceptionHandler` | Todos los errores en formato RFC 9457 |

---

## 🔐 Seguridad y tokens JWT

La API es **sin estado (STATELESS)**: el servidor no guarda sesiones. Al iniciar sesión entrega un **token JWT firmado con HS256** y el navegador lo envía en cada petición protegida:

```http
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
```

### Flujo
1. `POST /api/admin/login` o `/api/clientes/login` con usuario y contraseña.
2. `AuthService` valida con `AuthenticationManager` + **BCrypt**.
3. `JwtService.emitir()` firma el token con `commerce.jwt.secret`.
4. Se responde un `TokenResponse` (`accessToken`, `tokenType`, `expiresIn`, `expiresAt`…).
5. El navegador lo guarda y `api()` (en `app.js`) lo agrega a cada petición.
6. En cada petición, `JwtDecoder` revisa firma y vencimiento, y `CuentaVigenteValidator` revisa que la cuenta siga vigente.

### ¿Dónde está cada cosa?

| Qué | Dónde |
|---|---|
| Clave secreta | `application.properties` → `commerce.jwt.secret` (o variable `COMMERCE_JWT_SECRET`) |
| Duración | Admin 8 h (`minutos-admin=480`) · Clienta 7 días (`minutos-cliente=10080`) |
| Encoder, decoder y rutas protegidas | `config/SecurityConfig.java` |
| Creación del token | `security/JwtService.java` → `emitir()` |
| Login | `service/AuthService.java` · `controller/AuthController.java` |
| Validación extra | `security/CuentaVigenteValidator.java` |
| Respuestas 401 / 403 | `security/SecurityProblemHandlers.java` |
| Token de la clienta (navegador) | `localStorage` → `glowlab_token_cliente` |
| Token del admin (navegador) | `sessionStorage` → `glowlab_admin` |
| Envío del token | `frontend/js/app.js` → `tokenPara()` y `api()` |

> 💡 Para verlo: **F12 → Application** → Local Storage / Session Storage.

### Contenido del token
| Claim | Significado |
|---|---|
| `sub` | Usuario del admin o código de la clienta |
| `iat` / `exp` | Cuándo se emitió y cuándo vence |
| `scope` | `ADMIN` o `CLIENTE` |
| `id_cliente` | Solo en tokens de clientas |
| `pwd` | Huella de la contraseña vigente (si cambia, el token deja de valer) |

### Permisos
| Rutas | Acceso |
|---|---|
| `/api/admin/**` | Solo `ADMIN` (excepto `/api/admin/login` y `/logout`) |
| `/api/clientes/yo/**` | Solo `CLIENTE` |
| Resto de `/api/**` | Público |

**401** = sin token, token alterado o vencido · **403** = token válido pero sin permiso para esa ruta.
Las contraseñas se guardan con **BCrypt**, nunca en texto plano.

---

## 🌐 Rutas de la API

Base: `http://localhost:8081/api` · **68 rutas**

<details>
<summary><b>🌍 Públicas</b></summary>

| Método | Ruta | Para qué |
|---|---|---|
| POST | `/admin/login` · `/clientes/login` | Iniciar sesión |
| POST | `/clientes` | Registro de clienta |
| POST | `/clientes/primera-clave` | Contraseña para cuentas antiguas |
| POST | `/admin/logout` · `/clientes/logout` | Cerrar sesión |
| GET | `/catalogo` · `/filtros` · `/categorias` | Catálogo |
| GET | `/combo-top` · `/ultimas-unidades` · `/ofertas` · `/banner` | Secciones de la tienda |
| POST | `/carrito/resumen` · `/compras` | Carrito y compra |
| GET | `/checkout/opciones` · `/opciones-postventa` | Pago, entrega y devoluciones |
| GET | `/pedidos/{codigoSeguimiento}` · `/ventas/{id}/comprobante` | Seguimiento y comprobante |
| POST | `/sugerencias` | Buzón |
</details>

<details>
<summary><b>💛 Clienta (token CLIENTE)</b></summary>

| Método | Ruta | Para qué |
|---|---|---|
| GET | `/clientes/yo` | Mis datos, nivel y puntos |
| PUT / POST | `/clientes/yo/perfil` · `/avatar` · `/password` · `/alertas` | Editar cuenta |
| GET | `/clientes/yo/pedidos` · `/correos` · `/sugerencias` | Historial |
| GET / POST | `/clientes/yo/devoluciones` | Devoluciones |
</details>

<details>
<summary><b>🧰 Administradora (token ADMIN)</b></summary>

| Método | Ruta | Para qué |
|---|---|---|
| GET | `/admin/resumen` | Panel |
| GET POST PUT DELETE | `/admin/inventario` · `/admin/variantes/{id}` · `/admin/variantes/{id}/reponer` | Inventario |
| DELETE PUT POST | `/admin/productos/{id}` · `/visibilidad` · `/admin/imagenes` · `/admin/importar` | Productos, fotos, importar |
| GET POST PUT DELETE | `/admin/categorias` · `/admin/categorias/siguiente-codigo?categoria=Uñas` | Categorías y próximo código |
| GET POST PUT DELETE | `/admin/marcas` | Marcas |
| GET PUT | `/admin/pedidos` · `/admin/pedidos/{id}/estado` | Pedidos |
| GET POST PUT DELETE | `/admin/ofertas` · PUT `/admin/banner` | Ofertas y banner |
| GET PUT | `/admin/alertas` · `/admin/devoluciones` · `/admin/sugerencias` | Alertas, devoluciones, buzón |
| GET PUT DELETE | `/admin/clientes` · GET `/admin/correos` | Clientas y correos |
| GET / PUT | `/admin/exportar/{tipo}` · `/admin/password` | Reportes y contraseña |
</details>

---

## 🗄️ Base de datos

![Diagrama de la base de datos](docs/diagrama_base_datos.png)

| Grupo | Tablas |
|---|---|
| Catálogo | `marcas` · `categorias` · `productos` · `variantes_producto` |
| Ventas | `ventas` · `detalle_venta` · `pedidos` · `pedido_historial` |
| Cuentas | `clientes` · `administradores` |
| Tienda | `ofertas` · `banner_inicio` · `alertas_stock` |
| Postventa | `devoluciones` · `devolucion_items` · `sugerencias` · `correos_enviados` |

| Objeto | Nombre | Qué hace |
|---|---|---|
| Función | `fn_porcentaje_descuento(puntos)` | 100 puntos → 5 % · 300 puntos → 10 % |
| Procedimiento | `sp_actualizar_nivel_cliente(id)` | Recalcula el nivel después de cada compra |
| Trigger | `trg_after_insert_detalle_venta` | Crea una alerta cuando el stock queda bajo el mínimo |
| Evento | `evt_limpiar_alertas_antiguas` | Cada día borra alertas atendidas de más de 30 días |

### 🔢 Código automático de productos
Cada categoría tiene `prefijo` (ej. `UNA`) y `ultimo_codigo` (contador). Al crear un tono:

```sql
UPDATE categorias SET ultimo_codigo = ultimo_codigo + 1 WHERE id_categoria = ?;
```

y se arma el código `GL-UNA-01`, `GL-UNA-02`… La fila queda bloqueada hasta el final de la transacción, así que **nunca se repite un código**.

> El diagrama todavía no muestra las columnas `prefijo` y `ultimo_codigo` de `categorias`.

---

## ⚠️ Errores de la API

Todos los errores siguen el formato **RFC 9457** (`application/problem+json`):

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
| `400` | Datos con formato inválido |
| `401` | Sin token, token inválido o credenciales incorrectas |
| `403` | Sin permiso para la ruta |
| `404` | El recurso no existe |
| `409` | Conflicto (marca repetida, categoría con productos…) |
| `422` | Regla de negocio (devolución fuera de plazo…) |
| `500` | Error inesperado (`instance` es el código para buscar en el log) |

---

## 🧪 Pruebas

| Herramienta | Cómo usarla |
|---|---|
| **Pruebas automáticas** (37) | `cd backend && ./mvnw test` (necesitan MySQL encendido) |
| **Swagger** | `http://localhost:8081/swagger-ui.html` → botón *Authorize* → pegar el token |
| **Postman** | Importar `backend/postman_collection.json`; el login guarda el token solo |

---

## 📝 Historial de versiones

| Versión | Cambios |
|---|---|
| **v1** | Tienda base: catálogo, carrito, compra, clientas, panel de admin y base de datos con trigger, procedimiento, función y evento |
| **v2** | Migración a JPA/Hibernate y estructura de Spring Initializr (`GlowLab.Backend`) |
| **v3** | Errores RFC 9457 (`ProblemDetail`) y Jakarta Validation |
| **v4** | Spring Boot 4.2.0 + Java 21, seguridad con JWT y BCrypt, Swagger, Postman y Javadoc |
| **v4.1** | Corrección de errores menores y 0 advertencias de compilación |
| **v4.2** | Código automático por categoría, gestión de marcas y carpeta `docs/` |

---

## 👩‍💻 Equipo

| Integrante |
|---|
| Marilud Uribe |
| Valeria Lizcano Arenas |
| Crisbely Graterol |

<div align="center">

Proyecto académico · 2026 · 🌻 GlowLab

</div>