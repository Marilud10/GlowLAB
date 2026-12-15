/* =====================================================================
   GlowLab · app.js  (v4)
   Conexión con la API de Spring Boot y lógica de la interfaz.
   Cada página tiene <body data-page="..."> y aquí se ejecuta su init.
   ===================================================================== */

// Cambia esta URL si tu backend corre en otro puerto/servidor
const API_URL = "http://localhost:8081/api";
const SERVIDOR = API_URL.replace(/\/api\/?$/, ""); // para las imágenes /uploads

const LS_CLIENTE = "glowlab_cliente";
const LS_CARRITO = "glowlab_carrito";
const LS_TOKEN = "glowlab_token_cliente";
const LS_OFERTAS_VISTAS = "glowlab_ofertas_vistas";
const LS_PEDIDOS_VISTOS = "glowlab_pedidos_vistos";
const SS_ADMIN = "glowlab_admin";
const SS_AVISO = "glowlab_aviso"; // aviso pendiente para mostrar tras cambiar de página
const TIPO_REQUIERE_CLAVE = "urn:glowlab:problema:requiere-crear-password";
const SS_COMPRA = "glowlab_ultima_compra";

/* ---------------------------------------------------------------------
   Íconos SVG propios (línea fina, trazo redondeado)
   --------------------------------------------------------------------- */
const ICONOS = {
 "inicio": "<path d=\"M3 10.5 12 3l9 7.5\"/><path d=\"M5 9.5V20a1 1 0 0 0 1 1h4v-6h4v6h4a1 1 0 0 0 1-1V9.5\"/>",
 "catalogo": "<rect x=\"3.5\" y=\"3.5\" width=\"7\" height=\"7\" rx=\"2\"/><rect x=\"13.5\" y=\"3.5\" width=\"7\" height=\"7\" rx=\"2\"/><rect x=\"3.5\" y=\"13.5\" width=\"7\" height=\"7\" rx=\"2\"/><rect x=\"13.5\" y=\"13.5\" width=\"7\" height=\"7\" rx=\"2\"/>",
 "campana": "<path d=\"M6 8.5a6 6 0 0 1 12 0c0 6.5 2.5 8.5 2.5 8.5h-17S6 15 6 8.5\"/><path d=\"M10.2 20.5a2 2 0 0 0 3.6 0\"/>",
 "bolsa": "<path d=\"M5 8h14l-1.1 11.1a2 2 0 0 1-2 1.9H8.1a2 2 0 0 1-2-1.9z\"/><path d=\"M9 10V6.5a3 3 0 0 1 6 0V10\"/>",
 "usuario": "<circle cx=\"12\" cy=\"8\" r=\"4\"/><path d=\"M4 21a8 8 0 0 1 16 0\"/>",
 "usuarios": "<circle cx=\"9\" cy=\"8\" r=\"3.5\"/><path d=\"M2.5 20a6.5 6.5 0 0 1 13 0\"/><path d=\"M16 4.6a3.5 3.5 0 0 1 0 6.8\"/><path d=\"M18 14.3a6.2 6.2 0 0 1 3.5 5.7\"/>",
 "escudo": "<path d=\"M12 3 4.5 6v5.5c0 4.8 3.2 8 7.5 9.5 4.3-1.5 7.5-4.7 7.5-9.5V6z\"/><path d=\"m9 12 2 2 4-4\"/>",
 "buscar": "<circle cx=\"11\" cy=\"11\" r=\"7\"/><path d=\"m20 20-3.6-3.6\"/>",
 "filtro": "<path d=\"M4 7h9M17 7h3M4 17h3M11 17h9\"/><circle cx=\"15\" cy=\"7\" r=\"2\"/><circle cx=\"9\" cy=\"17\" r=\"2\"/>",
 "cerrar": "<path d=\"M6 6l12 12M18 6 6 18\"/>",
 "mas": "<path d=\"M12 5v14M5 12h14\"/>",
 "menos": "<path d=\"M5 12h14\"/>",
 "papelera": "<path d=\"M4 7h16M10 11v6M14 11v6\"/><path d=\"m6 7 1 12.5a1.5 1.5 0 0 0 1.5 1.5h7a1.5 1.5 0 0 0 1.5-1.5L18 7\"/><path d=\"M9 7V4.5h6V7\"/>",
 "editar": "<path d=\"M4 20h4L19 9l-4-4L4 16z\"/><path d=\"m13.5 6.5 4 4\"/>",
 "camion": "<path d=\"M3 6.5h11v9.5H3z\"/><path d=\"M14 9.5h4l3 3.5v3h-7\"/><circle cx=\"7\" cy=\"17.5\" r=\"1.8\"/><circle cx=\"17\" cy=\"17.5\" r=\"1.8\"/>",
 "tienda": "<path d=\"M4 9 5.5 4h13L20 9\"/><path d=\"M4 9a2.7 2.7 0 0 0 5.3 0 2.7 2.7 0 0 0 5.4 0A2.7 2.7 0 0 0 20 9\"/><path d=\"M5 11.5V20h14v-8.5\"/><path d=\"M10 20v-5h4v5\"/>",
 "tarjeta": "<rect x=\"3\" y=\"5\" width=\"18\" height=\"14\" rx=\"2.5\"/><path d=\"M3 10h18M7 15h3\"/>",
 "banco": "<path d=\"M3 9.5 12 4l9 5.5\"/><path d=\"M5 10v7.5M9.5 10v7.5M14.5 10v7.5M19 10v7.5M3 20.5h18\"/>",
 "movil": "<rect x=\"7\" y=\"2.5\" width=\"10\" height=\"19\" rx=\"2.5\"/><path d=\"M11 18h2\"/>",
 "billete": "<rect x=\"2.5\" y=\"6\" width=\"19\" height=\"12\" rx=\"2\"/><circle cx=\"12\" cy=\"12\" r=\"2.8\"/><path d=\"M6 10v4M18 10v4\"/>",
 "check": "<path d=\"M5 12.5 9.5 17 19 7\"/>",
 "reloj": "<circle cx=\"12\" cy=\"12\" r=\"9\"/><path d=\"M12 7v5l3 2\"/>",
 "paquete": "<path d=\"M12 3 3.5 7.5v9L12 21l8.5-4.5v-9z\"/><path d=\"M3.5 7.5 12 12l8.5-4.5M12 12v9M7.8 5.2l8.4 4.6\"/>",
 "pin": "<path d=\"M12 21s-7-6.2-7-12a7 7 0 0 1 14 0c0 5.8-7 12-7 12z\"/><circle cx=\"12\" cy=\"9\" r=\"2.5\"/>",
 "corona": "<path d=\"M3 8l4.5 4L12 5l4.5 7L21 8l-2 11H5z\"/>",
 "regalo": "<rect x=\"3\" y=\"8\" width=\"18\" height=\"4\" rx=\"1\"/><path d=\"M5 12v8.5h14V12M12 8v12.5\"/><path d=\"M12 8S10.5 3.5 8 4.6 9 8 12 8zm0 0s1.5-4.5 4-3.4S15 8 12 8z\"/>",
 "etiqueta": "<path d=\"M3.5 12.2V4.5a1 1 0 0 1 1-1h7.7l8.8 8.8-8.7 8.7z\"/><circle cx=\"8\" cy=\"8\" r=\"1.5\"/>",
 "alerta": "<path d=\"M12 3.5 2.5 20h19z\"/><path d=\"M12 10v4.5M12 17.5v.01\"/>",
 "archivo": "<path d=\"M14 3H6.5a1.5 1.5 0 0 0-1.5 1.5v15A1.5 1.5 0 0 0 6.5 21h11a1.5 1.5 0 0 0 1.5-1.5V8z\"/><path d=\"M14 3v5h5M9 13h6M9 17h6\"/>",
 "descarga": "<path d=\"M12 4v11M7 10.5l5 5 5-5M5 20h14\"/>",
 "subir": "<path d=\"M12 20V9M7 13.5l5-5 5 5M5 4h14\"/>",
 "candado": "<rect x=\"5\" y=\"11\" width=\"14\" height=\"10\" rx=\"2.5\"/><path d=\"M8 11V7.5a4 4 0 0 1 8 0V11\"/>",
 "salir": "<path d=\"M15 4h3a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-3M10 17l5-5-5-5M15 12H4\"/>",
 "ver": "<path d=\"M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12z\"/><circle cx=\"12\" cy=\"12\" r=\"3\"/>",
 "ocultar": "<path d=\"M3 3l18 18M10.6 5.1A10 10 0 0 1 12 5c6.5 0 10 7 10 7a17 17 0 0 1-3.2 4.2M6.6 6.6C3.9 8.4 2 12 2 12s3.5 7 10 7a9.7 9.7 0 0 0 5.4-1.6M9.9 9.9a3 3 0 0 0 4.2 4.2\"/>",
 "imagen": "<rect x=\"3\" y=\"4\" width=\"18\" height=\"16\" rx=\"2.5\"/><circle cx=\"8.5\" cy=\"9.5\" r=\"1.6\"/><path d=\"m21 15.5-5-5-9.5 9.5\"/>",
 "copiar": "<rect x=\"8.5\" y=\"8.5\" width=\"12\" height=\"12\" rx=\"2.5\"/><path d=\"M15.5 8.5V6a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v7.5a2 2 0 0 0 2 2h2.5\"/>",
 "grafico": "<path d=\"M4 20V11M10 20V5M16 20v-7M22 20.5H2\"/>",
 "flecha": "<path d=\"M5 12h14M13 6l6 6-6 6\"/>",
 "atras": "<path d=\"M19 12H5M11 6l-6 6 6 6\"/>",
 "recarga": "<path d=\"M3 12a9 9 0 1 0 3-6.7L3 8\"/><path d=\"M3 3.5V8h4.5\"/>",
 "calendario": "<rect x=\"3.5\" y=\"5\" width=\"17\" height=\"15.5\" rx=\"2.5\"/><path d=\"M3.5 10h17M8 3v4M16 3v4\"/>",
 "telefono": "<path d=\"M5 4h3.5l2 5-2.3 1.4a11 11 0 0 0 5.4 5.4L15 13.5l5 2V19a2 2 0 0 1-2 2A16 16 0 0 1 3 6a2 2 0 0 1 2-2\"/>",
 "chispa": "<path d=\"M12 3c.6 4.2 2.8 6.4 7 7-4.2.6-6.4 2.8-7 7-.6-4.2-2.8-6.4-7-7 4.2-.6 6.4-2.8 7-7z\"/><path d=\"M19 15.5c.3 1.6 1 2.3 2.5 2.5-1.5.3-2.2 1-2.5 2.5-.3-1.5-1-2.2-2.5-2.5 1.5-.2 2.2-.9 2.5-2.5z\"/>",
 "cupon": "<path d=\"M3 8.5V6a1 1 0 0 1 1-1h16a1 1 0 0 1 1 1v2.5a3.5 3.5 0 0 0 0 7V18a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1v-2.5a3.5 3.5 0 0 0 0-7z\"/><path d=\"M14 5v14\" stroke-dasharray=\"2 2.5\"/>",
 "labial": "<path d=\"M8.5 13.5h7V21h-7z\"/><path d=\"M9.6 13.5V9L14.4 4v9.5\"/><path d=\"M8.5 16.5h7\"/>",
 "brocha": "<path d=\"M3.5 20.5 10 14\"/><path d=\"m10 14-1.6-1.6 4.2-4.2a4 4 0 0 1 5.7 0 4 4 0 0 1 0 5.7l-4.2 4.2z\"/><path d=\"m12.3 16.3 3-3\"/>",
 "ojo": "<path d=\"M2.5 13s3.5-6 9.5-6 9.5 6 9.5 6-3.5 6-9.5 6-9.5-6-9.5-6z\"/><circle cx=\"12\" cy=\"13\" r=\"2.8\"/><path d=\"M12 3.5v2M6.3 5l1 1.6M17.7 5l-1 1.6\"/>",
 "gota": "<path d=\"M12 3s6 6.4 6 11a6 6 0 0 1-12 0c0-4.6 6-11 6-11z\"/><path d=\"M9.3 14.3A2.7 2.7 0 0 0 12 17\"/>",
 "esmalte": "<path d=\"M10 3h4v5h-4z\"/><path d=\"M8.2 8h7.6l1.2 3v8a2 2 0 0 1-2 2H9a2 2 0 0 1-2-2v-8z\"/><path d=\"M7 14.5h10\"/>",
 "perfume": "<path d=\"M10 3h4v3h-4zM12 6v2\"/><rect x=\"5\" y=\"8\" width=\"14\" height=\"13\" rx=\"3.5\"/><circle cx=\"12\" cy=\"14.5\" r=\"2.6\"/>",
 "pincel": "<path d=\"m15.5 3 5.5 5.5-8.6 8.6-5.5-5.5z\"/><path d=\"M6.9 11.6 3 21l9.4-3.9\"/>",
 "espejo": "<circle cx=\"12\" cy=\"9\" r=\"6\"/><path d=\"M12 15v6M8.5 21h7\"/><path d=\"M9.4 7.2A3 3 0 0 1 12 5.6\"/>",
 "estrella": "<path d=\"m12 3.2 2.7 5.5 6.1.9-4.4 4.3 1 6.1L12 17.1 6.6 20l1-6.1-4.4-4.3 6.1-.9z\"/>",
 "corazon": "<path d=\"M12 20s-8-4.7-8-10.5A4.5 4.5 0 0 1 12 7a4.5 4.5 0 0 1 8 2.5C20 15.3 12 20 12 20z\"/>",
 "hoja": "<path d=\"M5 19.5C5 10.5 11 5 20 5c0 9-5.5 15-14.5 15\"/><path d=\"M5 19.5c3-4 6-7 10-9.5\"/>",
 "sol": "<circle cx=\"12\" cy=\"12\" r=\"4\"/><path d=\"M12 2.5v2M12 19.5v2M2.5 12h2M19.5 12h2M5.3 5.3l1.4 1.4M17.3 17.3l1.4 1.4M5.3 18.7l1.4-1.4M17.3 6.7l1.4-1.4\"/>",
 "girasol": "<path d=\"M12 2.6c1.5 1.7 1.5 3.7 0 5.4-1.5-1.7-1.5-3.7 0-5.4z\" transform=\"rotate(0 12 12)\"/><path d=\"M12 2.6c1.5 1.7 1.5 3.7 0 5.4-1.5-1.7-1.5-3.7 0-5.4z\" transform=\"rotate(45 12 12)\"/><path d=\"M12 2.6c1.5 1.7 1.5 3.7 0 5.4-1.5-1.7-1.5-3.7 0-5.4z\" transform=\"rotate(90 12 12)\"/><path d=\"M12 2.6c1.5 1.7 1.5 3.7 0 5.4-1.5-1.7-1.5-3.7 0-5.4z\" transform=\"rotate(135 12 12)\"/><path d=\"M12 2.6c1.5 1.7 1.5 3.7 0 5.4-1.5-1.7-1.5-3.7 0-5.4z\" transform=\"rotate(180 12 12)\"/><path d=\"M12 2.6c1.5 1.7 1.5 3.7 0 5.4-1.5-1.7-1.5-3.7 0-5.4z\" transform=\"rotate(225 12 12)\"/><path d=\"M12 2.6c1.5 1.7 1.5 3.7 0 5.4-1.5-1.7-1.5-3.7 0-5.4z\" transform=\"rotate(270 12 12)\"/><path d=\"M12 2.6c1.5 1.7 1.5 3.7 0 5.4-1.5-1.7-1.5-3.7 0-5.4z\" transform=\"rotate(315 12 12)\"/><circle cx=\"12\" cy=\"12\" r=\"3.3\"/>",
 "devolver": "<path d=\"M9 14 4 9l5-5\"/><path d=\"M4 9h10.5a5.5 5.5 0 0 1 0 11H11\"/>",
 "correo": "<rect x=\"3\" y=\"5\" width=\"18\" height=\"14\" rx=\"2.5\"/><path d=\"m3.5 7 8.5 6.5L20.5 7\"/>",
 "enviar": "<path d=\"M21 3 10 14\"/><path d=\"m21 3-7 18-4-7-7-4z\"/>",
 "chat": "<path d=\"M4 5h16a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1h-9l-5 4v-4H4a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1z\"/><path d=\"M8 10h8M8 13h5\"/>",
 "buzon": "<path d=\"M4 11a5 5 0 0 1 10 0v9H4z\"/><path d=\"M14 20h6v-9a5 5 0 0 0-5-5H9\"/><path d=\"M17 11V4h3\"/>"
};

function ico(nombre, clase = "") {
  const contenido = ICONOS[nombre] || ICONOS.estrella;
  return `<svg class="ico ${clase}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${contenido}</svg>`;
}

/** Íconos que se pueden elegir para categorías y avatares. */
const ICONOS_ELEGIBLES = ["labial", "brocha", "ojo", "gota", "esmalte", "perfume", "pincel", "espejo", "estrella", "corazon", "hoja", "sol", "girasol"];

/* ---------------------------------------------------------------------
   Utilidades
   --------------------------------------------------------------------- */
const $ = (selector, raiz = document) => raiz.querySelector(selector);
const $$ = (selector, raiz = document) => [...raiz.querySelectorAll(selector)];

const formatoCOP = new Intl.NumberFormat("es-CO", { style: "currency", currency: "COP", maximumFractionDigits: 0 });
const pesos = (valor) => formatoCOP.format(Number(valor) || 0);

/** Escapa texto antes de insertarlo como HTML (evita inyección). */
const esc = (texto) =>
  String(texto ?? "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));

const hexSeguro = (hex) => (/^#[0-9A-Fa-f]{6}$/.test(hex || "") ? hex : "#D97B93");

/** /uploads/x.jpg -> http://localhost:8081/uploads/x.jpg ; deja pasar https://... */
const imgUrl = (u) => {
  if (!u) return "";
  if (u.startsWith("/uploads/")) return SERVIDOR + u;
  return /^https?:\/\//i.test(u) ? u : "";
};

/**
 * Imágenes que no cargan (data-si-falla="quitar" | "quitar-padre"): se quitan para que se vea
 * el diseño sin foto. El evento "error" no burbujea, por eso se escucha en fase de captura.
 */
document.addEventListener(
  "error",
  (e) => {
    const img = e.target;
    if (!(img instanceof HTMLImageElement) || !img.dataset.siFalla) return;
    (img.dataset.siFalla === "quitar-padre" ? img.parentElement : img)?.remove();
  },
  true
);

/** Solo permite enlaces relativos o http(s) (nunca javascript:). */
const enlaceSeguro = (u) => {
  const t = String(u || "").trim();
  if (!t || /^\s*(javascript|data|vbscript):/i.test(t)) return "#";
  return t;
};

const fechaCorta = (valor) => {
  if (!valor) return "—";
  const d = new Date(valor);
  return isNaN(d) ? String(valor) : d.toLocaleString("es-CO", { dateStyle: "medium", timeStyle: "short" });
};

const fechaDia = (valor) => {
  const d = new Date(valor);
  return isNaN(d) ? "—" : d.toLocaleDateString("es-CO", { day: "numeric", month: "short", year: "numeric" });
};

function debounce(fn, ms = 300) {
  let t;
  return (...args) => {
    clearTimeout(t);
    t = setTimeout(() => fn(...args), ms);
  };
}

/** Almacenamiento seguro (localStorage / sessionStorage) con try/catch. */
function crearAlmacen(tipo) {
  const obtener = () => {
    try {
      return window[tipo];
    } catch {
      return null;
    }
  };
  return {
    leer(clave, porDefecto) {
      try {
        const v = obtener()?.getItem(clave);
        return v ? JSON.parse(v) : porDefecto;
      } catch {
        return porDefecto;
      }
    },
    guardar(clave, valor) {
      try {
        obtener()?.setItem(clave, JSON.stringify(valor));
      } catch {
        /* sin almacenamiento */
      }
    },
    borrar(clave) {
      try {
        obtener()?.removeItem(clave);
      } catch {
        /* nada */
      }
    },
  };
}
const almacen = crearAlmacen("localStorage");
const sesion = crearAlmacen("sessionStorage");

/* ---------------------------------------------------------------------
   API
   --------------------------------------------------------------------- */
/*
 * Tokens JWT (Authorization: Bearer <token>)
 *  - Admin: sessionStorage (se borra al cerrar la pestaña).
 *  - Clienta: localStorage, para seguir con sesión al pasar entre páginas (catálogo, carrito, Mi cuenta).
 * Nunca se guarda la contraseña. El token vence solo (exp); al vencer el servidor responde 401 y se borra.
 */
function tokenAdmin() {
  const a = sesion.leer(SS_ADMIN, null);
  return a ? a.token : null;
}

function tokenCliente() {
  return almacen.leer(LS_TOKEN, null);
}

/** Rutas de inicio/cierre de sesión: nunca llevan token (uno vencido haría fallar el login con 401). */
const RUTAS_SIN_TOKEN = ["/admin/login", "/admin/logout", "/clientes", "/clientes/login", "/clientes/primera-clave", "/clientes/logout"];

/** Rutas que usan el token de la clienta: su cuenta (obligatorio) y carrito/compra/buzón (opcional). */
const RUTAS_TOKEN_CLIENTE = ["/clientes/yo", "/carrito/resumen", "/compras", "/sugerencias"];

/**
 * Token que corresponde a la ruta: el del admin para /admin/** (y comprobantes desde el panel), el de la
 * clienta solo donde se usa. Las consultas públicas (catálogo, ofertas…) van sin token, así un token
 * vencido no las hace fallar.
 */
function tokenPara(ruta) {
  const base = ruta.split("?")[0];
  if (RUTAS_SIN_TOKEN.includes(base)) return null;
  if (base.startsWith("/admin")) return tokenAdmin();
  if (document.body.dataset.page === "admin") return base.startsWith("/ventas/") ? tokenAdmin() : null;
  return RUTAS_TOKEN_CLIENTE.some((r) => base === r || base.startsWith(r + "/")) ? tokenCliente() : null;
}

/* ---------------------------------------------------------------------
   Errores de la API (RFC 9457 · application/problem+json)
   El backend responde todos los errores así:
   { type, title, status, detail, instance: "urn:uuid:…", errors?: { campo: ["mensaje", …] } }
   --------------------------------------------------------------------- */
class ErrorApi extends Error {
  constructor(problema, status) {
    const p = problema && typeof problema === "object" ? problema : {};
    const errores = p.errors && typeof p.errors === "object" ? p.errors : {};
    // Mensajes de validación (400): uno por campo, sin repetir
    const mensajes = [...new Set(Object.values(errores).flat().filter((m) => typeof m === "string" && m))];
    const detalle = typeof p.detail === "string" ? p.detail : "";
    super(mensajes.length ? mensajes.join(" ") : detalle || (typeof p.title === "string" && p.title) || `Error ${status}`);
    this.name = "ErrorApi";
    this.status = status;
    this.tipo = typeof p.type === "string" ? p.type : ""; // p. ej. urn:glowlab:problema:requiere-crear-password
    this.problema = p; // cuerpo completo (propiedades extra como "codigo")
    this.titulo = typeof p.title === "string" ? p.title : "";
    this.detalle = detalle;
    this.errores = errores;
    this.instancia = typeof p.instance === "string" ? p.instance : null; // en los 500 es el código para soporte
  }
}

/** Lee el cuerpo según el Content-Type (application/json o application/problem+json). */
async function leerCuerpo(resp) {
  const tipo = resp.headers.get("content-type") || "";
  if (tipo.includes("json")) return resp.json().catch(() => null);
  return resp.text().catch(() => "");
}

async function api(ruta, opciones = {}) {
  const esJson = opciones.body && !(opciones.body instanceof FormData);
  const headers = { ...(esJson ? { "Content-Type": "application/json" } : {}), ...(opciones.headers || {}) };
  const token = tokenPara(ruta);
  if (token) headers.Authorization = `Bearer ${token}`;
  let resp;
  try {
    resp = await fetch(API_URL + ruta, { ...opciones, headers });
  } catch {
    throw new Error(`No hay conexión con el servidor. ¿Está corriendo Spring Boot en ${SERVIDOR}?`);
  }
  const datos = await leerCuerpo(resp);
  if (!resp.ok) {
    const error = new ErrorApi(datos, resp.status);
    // 401 con token enviado = la sesión venció o ya no es válida (cambio de contraseña, cuenta eliminada…)
    if (resp.status === 401 && token) {
      sesionVencida(ruta, error);
      error.yaAvisado = true;
    } else if (resp.status === 403) {
      toast(error.message, "aviso");
      error.yaAvisado = true;
    }
    throw error;
  }
  return datos;
}

/** Limpia el token vencido, avisa y lleva al inicio de sesión que corresponda (una sola vez por página). */
let sesionVencidaAvisada = false;
function sesionVencida(ruta, error) {
  const mensaje = error.message || "Tu sesión expiró. Ingresa de nuevo.";
  if (sesionVencidaAvisada) return; // varias peticiones pueden fallar a la vez: se avisa una sola vez
  sesionVencidaAvisada = true;
  setTimeout(() => (sesionVencidaAvisada = false), 3000);
  if (ruta.startsWith("/admin") || document.body.dataset.page === "admin") {
    sesion.borrar(SS_ADMIN);
    if (typeof mostrarLoginAdmin === "function") mostrarLoginAdmin();
    toast(mensaje, "info");
    return;
  }
  Estado.sesionExpirada(); // se borra el token, pero el carrito se conserva
  if (document.body.dataset.page === "cliente") {
    if (typeof pintarVistaCliente === "function") pintarVistaCliente();
    toast(mensaje, "info");
  } else {
    // El aviso se muestra al llegar a Mi cuenta (un toast no sobrevive al cambio de página)
    sesion.guardar(SS_AVISO, { mensaje, tipo: "info" });
    location.href = "cliente.html";
  }
}

/**
 * Aviso visual para un error de la API, con el tono según el código HTTP:
 *  400 datos (indica los campos) · 404 no existe · 409/422 conflicto o regla → advertencia;
 *  401 credenciales · 500 servidor (con código de soporte) · sin conexión → error.
 * Los 401 de sesión vencida y los 403 ya se avisaron en api() y no se repiten.
 */
function avisarError(e) {
  if (!e || e.yaAvisado) return;
  const tono = { 400: "aviso", 404: "aviso", 409: "aviso", 422: "aviso" }[e.status] || "error";
  toast(e.message || "Ocurrió un error.", tono);
}

/** Descarga un .txt generado por el backend (comprobantes y reportes). */
async function descargarTxt(ruta) {
  const token = tokenPara(ruta);
  const headers = token ? { Authorization: `Bearer ${token}` } : {};
  let resp;
  try {
    resp = await fetch(API_URL + ruta, { headers });
  } catch {
    throw new Error("No hay conexión con el servidor.");
  }
  if (!resp.ok) {
    const problema = await leerCuerpo(resp);
    const error = new ErrorApi(problema && problema.detail ? problema : { detail: "No se pudo generar el archivo." }, resp.status);
    if (resp.status === 401 && token) {
      sesionVencida(ruta, error);
      error.yaAvisado = true;
    }
    throw error;
  }
  const nombre = ((resp.headers.get("content-disposition") || "").match(/filename="?([^"]+)"?/) || [])[1] || "glowlab.txt";
  const url = URL.createObjectURL(await resp.blob());
  const a = document.createElement("a");
  a.href = url;
  a.download = nombre;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
  return nombre;
}

/**
 * Pinta un mensaje de error dentro de un contenedor usando textContent (nunca innerHTML),
 * así un texto que venga del servidor no puede inyectar HTML (XSS).
 * Con columnas > 0 lo pinta como una fila de tabla (<tr><td colspan>).
 */
function pintarError(contenedor, error, columnas = 0) {
  if (!contenedor) return;
  const texto = error && error.message ? error.message : String(error || "Ocurrió un error.");
  const celda = document.createElement(columnas ? "td" : "p");
  celda.className = "form-error";
  celda.textContent = texto;
  if (columnas) {
    celda.colSpan = columnas;
    const fila = document.createElement("tr");
    fila.appendChild(celda);
    contenedor.replaceChildren(fila);
  } else {
    contenedor.replaceChildren(celda);
  }
}

/* ---------------------------------------------------------------------
   Avisos (toasts): duran más, se pausan con el mouse y se cierran con ✕
   --------------------------------------------------------------------- */
function toast(mensaje, tipo = "", duracion) {
  let zona = $("#toast-zona");
  if (!zona) {
    zona = document.createElement("div");
    zona.id = "toast-zona";
    document.body.appendChild(zona);
  }
  // No repite un aviso idéntico que todavía está en pantalla
  if ([...zona.querySelectorAll(".toast__texto")].some((t) => t.textContent === mensaje)) return;
  const ms = duracion || (tipo === "error" ? 7000 : 5000);
  const icono = tipo === "ok" ? "check" : tipo === "error" || tipo === "aviso" ? "alerta" : "chispa";
  const t = document.createElement("div");
  t.className = `toast ${tipo ? "toast--" + tipo : ""}`;
  t.setAttribute("role", tipo === "error" || tipo === "aviso" ? "alert" : "status");
  t.innerHTML = `${ico(icono, "toast__icono")}<span class="toast__texto"></span>
    <button class="toast__cerrar" aria-label="Cerrar aviso">${ico("cerrar")}</button>
    <span class="toast__barra" style="animation-duration:${ms}ms"></span>`;
  t.querySelector(".toast__texto").textContent = mensaje; // texto plano: evita XSS
  zona.appendChild(t);
  let restante = ms;
  let inicio = Date.now();
  let temporizador = setTimeout(quitar, restante);
  function quitar() {
    t.classList.add("toast--saliendo");
    setTimeout(() => t.remove(), 300);
  }
  t.addEventListener("mouseenter", () => {
    clearTimeout(temporizador);
    restante -= Date.now() - inicio;
    t.classList.add("pausado");
  });
  t.addEventListener("mouseleave", () => {
    inicio = Date.now();
    temporizador = setTimeout(quitar, Math.max(restante, 1200));
    t.classList.remove("pausado");
  });
  t.querySelector(".toast__cerrar").addEventListener("click", () => {
    clearTimeout(temporizador);
    quitar();
  });
}

/* ---------------------------------------------------------------------
   Modales y capas (paneles de notificaciones y carrito)
   --------------------------------------------------------------------- */
function actualizarBloqueoScroll() {
  const abierto = $$(".modal:not(.oculto), .capa:not(.oculto)").length > 0;
  document.body.classList.toggle("sin-scroll", abierto);
}

function abrirModal(id) {
  document.getElementById(id)?.classList.remove("oculto");
  actualizarBloqueoScroll();
}

function cerrarModal(id) {
  document.getElementById(id)?.classList.add("oculto");
  if (id === "modal-compra") sesion.borrar(SS_COMPRA);
  actualizarBloqueoScroll();
}

function abrirCapa(id) {
  $$(".capa:not(.oculto)").forEach((c) => c.id !== id && cerrarCapa(c.id));
  document.getElementById(id)?.classList.remove("oculto");
  $(`[aria-controls="${id}"]`)?.setAttribute("aria-expanded", "true");
  actualizarBloqueoScroll();
}

function cerrarCapa(id) {
  document.getElementById(id)?.classList.add("oculto");
  $(`[aria-controls="${id}"]`)?.setAttribute("aria-expanded", "false");
  actualizarBloqueoScroll();
}

function activarModales() {
  document.addEventListener("click", (e) => {
    const boton = e.target.closest("[data-cerrar]");
    if (boton) cerrarModal(boton.dataset.cerrar);
    if (e.target.classList.contains("modal") && !e.target.hasAttribute("data-fijo")) cerrarModal(e.target.id);
    const capa = e.target.closest(".capa");
    if (capa && (e.target === capa || e.target.closest("[data-cerrar-capa]"))) cerrarCapa(capa.id);
  });
  document.addEventListener("keydown", (e) => {
    if (e.key !== "Escape") return;
    $$(".modal:not(.oculto)").forEach((m) => !m.hasAttribute("data-fijo") && cerrarModal(m.id));
    $$(".capa:not(.oculto)").forEach((c) => cerrarCapa(c.id));
  });
}

/** Ventana de confirmación propia (sin alert/confirm del navegador). */
function confirmar(titulo, mensaje, textoSi = "Sí, continuar") {
  return new Promise((resolver) => {
    let m = $("#modal-confirmar");
    if (!m) {
      m = document.createElement("div");
      m.className = "modal oculto";
      m.id = "modal-confirmar";
      m.setAttribute("role", "alertdialog");
      m.setAttribute("aria-modal", "true");
      document.body.appendChild(m);
    }
    m.innerHTML = `<div class="modal__caja modal__caja--peq">
        <div class="confirmar__icono">${ico("alerta")}</div>
        <h2 class="texto-centro">${esc(titulo)}</h2>
        <p class="texto-sec texto-centro mt-6">${esc(mensaje)}</p>
        <div class="acciones mt-20 justificar-centro">
          <button class="btn btn--borde" data-r="no">Cancelar</button>
          <button class="btn btn--peligro" data-r="si">${esc(textoSi)}</button>
        </div></div>`;
    abrirModal("modal-confirmar");
    const fin = (r) => {
      cerrarModal("modal-confirmar");
      resolver(r);
    };
    m.querySelector('[data-r="si"]').onclick = () => fin(true);
    m.querySelector('[data-r="no"]').onclick = () => fin(false);
    m.onclick = (e) => e.target === m && fin(false);
    m.querySelector('[data-r="no"]').focus();
  });
}

/* ---------------------------------------------------------------------
   Girasoles decorativos y lluvia de pétalos
   --------------------------------------------------------------------- */
/** Girasol detallado (v4): el dibujo se genera en build (girasol.py); cada copia recibe ids propios para sus degradados. */
const GIRASOL_INTERIOR = "<defs><radialGradient id=\"ga__ID__\" gradientUnits=\"userSpaceOnUse\" cx=\"32\" cy=\"32\" r=\"30\"><stop offset=\".3\" stop-color=\"#9C4A06\"/><stop offset=\".65\" stop-color=\"#D97706\"/><stop offset=\"1\" stop-color=\"#F29F16\"/></radialGradient><radialGradient id=\"gf__ID__\" gradientUnits=\"userSpaceOnUse\" cx=\"32\" cy=\"32\" r=\"29\"><stop offset=\".32\" stop-color=\"#E8870C\"/><stop offset=\".6\" stop-color=\"#FFC837\"/><stop offset=\".9\" stop-color=\"#FFDF7E\"/><stop offset=\"1\" stop-color=\"#FFF1C9\"/></radialGradient><radialGradient id=\"gc__ID__\" cx=\".42\" cy=\".38\" r=\".7\"><stop offset=\"0\" stop-color=\"#7A4B2C\"/><stop offset=\".55\" stop-color=\"#3B2314\"/><stop offset=\"1\" stop-color=\"#1E1008\"/></radialGradient></defs><g class=\"girasol__petalos\"><g class=\"girasol__capa-atras\" fill=\"url(#ga__ID__)\"><path d=\"M32 23.00C27.40 15.25 28.32 5.50 32 1.50C35.68 5.50 36.60 15.25 32 23.00Z\" transform=\"rotate(11.25 32 32)\"/><path d=\"M32 23.00C27.40 15.25 28.32 5.50 32 1.50C35.68 5.50 36.60 15.25 32 23.00Z\" transform=\"rotate(33.75 32 32)\"/><path d=\"M32 23.00C27.40 15.25 28.32 5.50 32 1.50C35.68 5.50 36.60 15.25 32 23.00Z\" transform=\"rotate(56.25 32 32)\"/><path d=\"M32 23.00C27.40 15.25 28.32 5.50 32 1.50C35.68 5.50 36.60 15.25 32 23.00Z\" transform=\"rotate(78.75 32 32)\"/><path d=\"M32 23.00C27.40 15.25 28.32 5.50 32 1.50C35.68 5.50 36.60 15.25 32 23.00Z\" transform=\"rotate(101.25 32 32)\"/><path d=\"M32 23.00C27.40 15.25 28.32 5.50 32 1.50C35.68 5.50 36.60 15.25 32 23.00Z\" transform=\"rotate(123.75 32 32)\"/><path d=\"M32 23.00C27.40 15.25 28.32 5.50 32 1.50C35.68 5.50 36.60 15.25 32 23.00Z\" transform=\"rotate(146.25 32 32)\"/><path d=\"M32 23.00C27.40 15.25 28.32 5.50 32 1.50C35.68 5.50 36.60 15.25 32 23.00Z\" transform=\"rotate(168.75 32 32)\"/><path d=\"M32 23.00C27.40 15.25 28.32 5.50 32 1.50C35.68 5.50 36.60 15.25 32 23.00Z\" transform=\"rotate(191.25 32 32)\"/><path d=\"M32 23.00C27.40 15.25 28.32 5.50 32 1.50C35.68 5.50 36.60 15.25 32 23.00Z\" transform=\"rotate(213.75 32 32)\"/><path d=\"M32 23.00C27.40 15.25 28.32 5.50 32 1.50C35.68 5.50 36.60 15.25 32 23.00Z\" transform=\"rotate(236.25 32 32)\"/><path d=\"M32 23.00C27.40 15.25 28.32 5.50 32 1.50C35.68 5.50 36.60 15.25 32 23.00Z\" transform=\"rotate(258.75 32 32)\"/><path d=\"M32 23.00C27.40 15.25 28.32 5.50 32 1.50C35.68 5.50 36.60 15.25 32 23.00Z\" transform=\"rotate(281.25 32 32)\"/><path d=\"M32 23.00C27.40 15.25 28.32 5.50 32 1.50C35.68 5.50 36.60 15.25 32 23.00Z\" transform=\"rotate(303.75 32 32)\"/><path d=\"M32 23.00C27.40 15.25 28.32 5.50 32 1.50C35.68 5.50 36.60 15.25 32 23.00Z\" transform=\"rotate(326.25 32 32)\"/><path d=\"M32 23.00C27.40 15.25 28.32 5.50 32 1.50C35.68 5.50 36.60 15.25 32 23.00Z\" transform=\"rotate(348.75 32 32)\"/></g><g class=\"girasol__capa-frente\" fill=\"url(#gf__ID__)\"><path d=\"M32 23.00C27.10 16.00 28.08 7.00 32 3.00C35.92 7.00 36.90 16.00 32 23.00Z\" transform=\"rotate(0.00 32 32)\"/><path d=\"M32 23.00C27.10 16.00 28.08 7.00 32 3.00C35.92 7.00 36.90 16.00 32 23.00Z\" transform=\"rotate(22.50 32 32)\"/><path d=\"M32 23.00C27.10 16.00 28.08 7.00 32 3.00C35.92 7.00 36.90 16.00 32 23.00Z\" transform=\"rotate(45.00 32 32)\"/><path d=\"M32 23.00C27.10 16.00 28.08 7.00 32 3.00C35.92 7.00 36.90 16.00 32 23.00Z\" transform=\"rotate(67.50 32 32)\"/><path d=\"M32 23.00C27.10 16.00 28.08 7.00 32 3.00C35.92 7.00 36.90 16.00 32 23.00Z\" transform=\"rotate(90.00 32 32)\"/><path d=\"M32 23.00C27.10 16.00 28.08 7.00 32 3.00C35.92 7.00 36.90 16.00 32 23.00Z\" transform=\"rotate(112.50 32 32)\"/><path d=\"M32 23.00C27.10 16.00 28.08 7.00 32 3.00C35.92 7.00 36.90 16.00 32 23.00Z\" transform=\"rotate(135.00 32 32)\"/><path d=\"M32 23.00C27.10 16.00 28.08 7.00 32 3.00C35.92 7.00 36.90 16.00 32 23.00Z\" transform=\"rotate(157.50 32 32)\"/><path d=\"M32 23.00C27.10 16.00 28.08 7.00 32 3.00C35.92 7.00 36.90 16.00 32 23.00Z\" transform=\"rotate(180.00 32 32)\"/><path d=\"M32 23.00C27.10 16.00 28.08 7.00 32 3.00C35.92 7.00 36.90 16.00 32 23.00Z\" transform=\"rotate(202.50 32 32)\"/><path d=\"M32 23.00C27.10 16.00 28.08 7.00 32 3.00C35.92 7.00 36.90 16.00 32 23.00Z\" transform=\"rotate(225.00 32 32)\"/><path d=\"M32 23.00C27.10 16.00 28.08 7.00 32 3.00C35.92 7.00 36.90 16.00 32 23.00Z\" transform=\"rotate(247.50 32 32)\"/><path d=\"M32 23.00C27.10 16.00 28.08 7.00 32 3.00C35.92 7.00 36.90 16.00 32 23.00Z\" transform=\"rotate(270.00 32 32)\"/><path d=\"M32 23.00C27.10 16.00 28.08 7.00 32 3.00C35.92 7.00 36.90 16.00 32 23.00Z\" transform=\"rotate(292.50 32 32)\"/><path d=\"M32 23.00C27.10 16.00 28.08 7.00 32 3.00C35.92 7.00 36.90 16.00 32 23.00Z\" transform=\"rotate(315.00 32 32)\"/><path d=\"M32 23.00C27.10 16.00 28.08 7.00 32 3.00C35.92 7.00 36.90 16.00 32 23.00Z\" transform=\"rotate(337.50 32 32)\"/></g><g class=\"girasol__venas\" fill=\"none\" stroke=\"#C26A06\" stroke-width=\".45\" stroke-linecap=\"round\" opacity=\".55\"><path d=\"M32 20L32 6M32 17l-1.6 -6M32 17l1.6 -6\" transform=\"rotate(0.0 32 32)\"/><path d=\"M32 20L32 6M32 17l-1.6 -6M32 17l1.6 -6\" transform=\"rotate(22.5 32 32)\"/><path d=\"M32 20L32 6M32 17l-1.6 -6M32 17l1.6 -6\" transform=\"rotate(45.0 32 32)\"/><path d=\"M32 20L32 6M32 17l-1.6 -6M32 17l1.6 -6\" transform=\"rotate(67.5 32 32)\"/><path d=\"M32 20L32 6M32 17l-1.6 -6M32 17l1.6 -6\" transform=\"rotate(90.0 32 32)\"/><path d=\"M32 20L32 6M32 17l-1.6 -6M32 17l1.6 -6\" transform=\"rotate(112.5 32 32)\"/><path d=\"M32 20L32 6M32 17l-1.6 -6M32 17l1.6 -6\" transform=\"rotate(135.0 32 32)\"/><path d=\"M32 20L32 6M32 17l-1.6 -6M32 17l1.6 -6\" transform=\"rotate(157.5 32 32)\"/><path d=\"M32 20L32 6M32 17l-1.6 -6M32 17l1.6 -6\" transform=\"rotate(180.0 32 32)\"/><path d=\"M32 20L32 6M32 17l-1.6 -6M32 17l1.6 -6\" transform=\"rotate(202.5 32 32)\"/><path d=\"M32 20L32 6M32 17l-1.6 -6M32 17l1.6 -6\" transform=\"rotate(225.0 32 32)\"/><path d=\"M32 20L32 6M32 17l-1.6 -6M32 17l1.6 -6\" transform=\"rotate(247.5 32 32)\"/><path d=\"M32 20L32 6M32 17l-1.6 -6M32 17l1.6 -6\" transform=\"rotate(270.0 32 32)\"/><path d=\"M32 20L32 6M32 17l-1.6 -6M32 17l1.6 -6\" transform=\"rotate(292.5 32 32)\"/><path d=\"M32 20L32 6M32 17l-1.6 -6M32 17l1.6 -6\" transform=\"rotate(315.0 32 32)\"/><path d=\"M32 20L32 6M32 17l-1.6 -6M32 17l1.6 -6\" transform=\"rotate(337.5 32 32)\"/></g></g><circle cx=\"32\" cy=\"32\" r=\"12.6\" fill=\"#B86A10\" opacity=\".55\"/><path class=\"girasol__floretes\" fill=\"#F7B52C\" d=\"M42.65 32.00a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M42.36 34.58a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M41.50 37.03a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M40.12 39.23a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M38.28 41.07a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M36.08 42.45a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M33.63 43.31a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M31.05 43.60a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M28.47 43.31a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M26.02 42.45a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M23.82 41.07a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M21.98 39.23a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M20.60 37.03a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M19.74 34.58a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M19.45 32.00a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M19.74 29.42a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M20.60 26.97a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M21.98 24.77a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M23.82 22.93a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M26.02 21.55a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M28.47 20.69a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M31.05 20.40a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M33.63 20.69a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M36.08 21.55a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M38.28 22.93a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M40.12 24.77a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M41.50 26.97a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0M42.36 29.42a0.95 0.95 0 1 0 1.90 0a0.95 0.95 0 1 0 -1.90 0\"/><circle class=\"girasol__centro\" cx=\"32\" cy=\"32\" r=\"10.8\" fill=\"url(#gc__ID__)\"/><path fill=\"#1A0D05\" d=\"M30.59 32.86a0.46 0.46 0 1 0 0.93 0a0.46 0.46 0 1 0 -0.93 0M32.85 33.76a0.50 0.50 0 1 0 1.00 0a0.50 0.50 0 1 0 -1.00 0M33.89 30.46a0.52 0.52 0 1 0 1.04 0a0.52 0.52 0 1 0 -1.04 0M29.90 28.99a0.54 0.54 0 1 0 1.08 0a0.54 0.54 0 1 0 -1.08 0M27.90 33.47a0.55 0.55 0 1 0 1.11 0a0.55 0.55 0 1 0 -1.11 0M32.70 36.05a0.57 0.57 0 1 0 1.14 0a0.57 0.57 0 1 0 -1.14 0M35.93 31.01a0.58 0.58 0 1 0 1.16 0a0.58 0.58 0 1 0 -1.16 0M30.77 27.08a0.59 0.59 0 1 0 1.19 0a0.59 0.59 0 1 0 -1.19 0M26.12 32.22a0.60 0.60 0 1 0 1.21 0a0.60 0.60 0 1 0 -1.21 0M31.13 37.57a0.62 0.62 0 1 0 1.23 0a0.62 0.62 0 1 0 -1.23 0M37.19 32.78a0.63 0.63 0 1 0 1.25 0a0.63 0.63 0 1 0 -1.25 0M32.71 26.01a0.63 0.63 0 1 0 1.27 0a0.63 0.63 0 1 0 -1.27 0M25.26 30.05a0.64 0.64 0 1 0 1.29 0a0.64 0.64 0 1 0 -1.29 0M28.78 38.14a0.65 0.65 0 1 0 1.31 0a0.65 0.65 0 1 0 -1.31 0M37.44 35.21a0.66 0.66 0 1 0 1.32 0a0.66 0.66 0 1 0 -1.32 0M35.19 26.01a0.67 0.67 0 1 0 1.34 0a0.67 0.67 0 1 0 -1.34 0M25.51 27.50a0.68 0.68 0 1 0 1.35 0a0.68 0.68 0 1 0 -1.35 0M26.17 37.56a0.69 0.69 0 1 0 1.37 0a0.69 0.69 0 1 0 -1.37 0M36.54 37.77a0.69 0.69 0 1 0 1.39 0a0.69 0.69 0 1 0 -1.39 0M37.67 27.17a0.70 0.70 0 1 0 1.40 0a0.70 0.70 0 1 0 -1.40 0M26.93 25.06a0.71 0.71 0 1 0 1.41 0a0.71 0.71 0 1 0 -1.41 0M23.82 35.83a0.71 0.71 0 1 0 1.43 0a0.71 0.71 0 1 0 -1.43 0M34.52 39.95a0.72 0.72 0 1 0 1.44 0a0.72 0.72 0 1 0 -1.44 0M39.66 29.42a0.73 0.73 0 1 0 1.45 0a0.73 0.73 0 1 0 -1.45 0M29.39 23.24a0.73 0.73 0 1 0 1.47 0a0.73 0.73 0 1 0 -1.47 0M22.19 33.13a0.74 0.74 0 1 0 1.48 0a0.74 0.74 0 1 0 -1.48 0M31.59 41.31a0.75 0.75 0 1 0 1.49 0a0.75 0.75 0 1 0 -1.49 0M40.73 32.49a0.75 0.75 0 1 0 1.50 0a0.75 0.75 0 1 0 -1.50 0M32.58 22.43a0.76 0.76 0 1 0 1.52 0a0.76 0.76 0 1 0 -1.52 0M21.65 29.79a0.76 0.76 0 1 0 1.53 0a0.76 0.76 0 1 0 -1.53 0M28.14 41.51a0.77 0.77 0 1 0 1.54 0a0.77 0.77 0 1 0 -1.54 0\"/><path fill=\"#8A5A36\" d=\"M31.67 30.20a0.48 0.48 0 1 0 0.97 0a0.48 0.48 0 1 0 -0.97 0M28.97 31.55a0.51 0.51 0 1 0 1.02 0a0.51 0.51 0 1 0 -1.02 0M30.66 35.03a0.53 0.53 0 1 0 1.06 0a0.53 0.53 0 1 0 -1.06 0M34.85 33.24a0.55 0.55 0 1 0 1.09 0a0.55 0.55 0 1 0 -1.09 0M33.15 28.33a0.56 0.56 0 1 0 1.12 0a0.56 0.56 0 1 0 -1.12 0M27.59 29.78a0.58 0.58 0 1 0 1.15 0a0.58 0.58 0 1 0 -1.15 0M28.66 35.92a0.59 0.59 0 1 0 1.18 0a0.59 0.59 0 1 0 -1.18 0M35.32 35.30a0.60 0.60 0 1 0 1.20 0a0.60 0.60 0 1 0 -1.20 0M35.24 28.17a0.61 0.61 0 1 0 1.22 0a0.61 0.61 0 1 0 -1.22 0M27.71 27.60a0.62 0.62 0 1 0 1.24 0a0.62 0.62 0 1 0 -1.24 0M26.44 35.43a0.63 0.63 0 1 0 1.26 0a0.63 0.63 0 1 0 -1.26 0M34.48 37.44a0.64 0.64 0 1 0 1.28 0a0.64 0.64 0 1 0 -1.28 0M37.28 29.26a0.65 0.65 0 1 0 1.30 0a0.65 0.65 0 1 0 -1.30 0M29.05 25.63a0.66 0.66 0 1 0 1.31 0a0.66 0.66 0 1 0 -1.31 0M24.56 33.79a0.67 0.67 0 1 0 1.33 0a0.67 0.67 0 1 0 -1.33 0M32.55 39.14a0.67 0.67 0 1 0 1.35 0a0.67 0.67 0 1 0 -1.35 0M38.76 31.38a0.68 0.68 0 1 0 1.36 0a0.68 0.68 0 1 0 -1.36 0M31.35 24.32a0.69 0.69 0 1 0 1.38 0a0.69 0.69 0 1 0 -1.38 0M23.45 31.27a0.70 0.70 0 1 0 1.39 0a0.70 0.70 0 1 0 -1.39 0M29.85 39.96a0.70 0.70 0 1 0 1.41 0a0.70 0.70 0 1 0 -1.41 0M39.29 34.19a0.71 0.71 0 1 0 1.42 0a0.71 0.71 0 1 0 -1.42 0M34.24 24.04a0.72 0.72 0 1 0 1.43 0a0.72 0.72 0 1 0 -1.43 0M23.43 28.28a0.72 0.72 0 1 0 1.45 0a0.72 0.72 0 1 0 -1.45 0M26.78 39.65a0.73 0.73 0 1 0 1.46 0a0.73 0.73 0 1 0 -1.46 0M38.64 37.24a0.74 0.74 0 1 0 1.47 0a0.74 0.74 0 1 0 -1.47 0M37.24 24.97a0.74 0.74 0 1 0 1.49 0a0.74 0.74 0 1 0 -1.49 0M24.65 25.30a0.75 0.75 0 1 0 1.50 0a0.75 0.75 0 1 0 -1.50 0M23.86 38.10a0.76 0.76 0 1 0 1.51 0a0.76 0.76 0 1 0 -1.51 0M36.77 40.03a0.76 0.76 0 1 0 1.52 0a0.76 0.76 0 1 0 -1.52 0M39.86 27.11a0.77 0.77 0 1 0 1.53 0a0.77 0.77 0 1 0 -1.53 0\"/><ellipse cx=\"28.8\" cy=\"28.4\" rx=\"4.2\" ry=\"2.6\" fill=\"#FFF1C9\" opacity=\".13\" transform=\"rotate(-30 28.8 28.4)\"/>";
let girasolesCreados = 0;
function girasolSVG(clase = "") {
  const id = `j${++girasolesCreados}`;
  return `<svg class="${clase}" viewBox="0 0 64 64" aria-hidden="true">${GIRASOL_INTERIOR.replaceAll("__ID__", id)}</svg>`;
}

function petalosFlotantes(cantidad = 8) {
  return `<div class="petalos-flotantes" aria-hidden="true">${Array.from(
    { length: cantidad },
    (_, i) =>
      `<span class="petalo" style="--x:${(i * 97) % 100}%;--d:${7 + (i % 4) * 1.6}s;--r:${(i * 47) % 360}deg;--retraso:${(i * 0.9).toFixed(1)}s;--s:${0.7 + (i % 3) * 0.25}"></span>`
  ).join("")}</div>`;
}

function lluviaPetalos(x, y) {
  if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;
  for (let i = 0; i < 12; i++) {
    const p = document.createElement("span");
    p.className = "petalo-burst";
    const angulo = (Math.PI * 2 * i) / 12 + Math.random() * 0.4;
    const distancia = 50 + Math.random() * 50;
    p.style.left = `${x}px`;
    p.style.top = `${y}px`;
    p.style.setProperty("--dx", `${Math.cos(angulo) * distancia}px`);
    p.style.setProperty("--dy", `${Math.sin(angulo) * distancia - 20}px`);
    p.style.setProperty("--rot", `${(angulo * 180) / Math.PI + 90}deg`);
    document.body.appendChild(p);
    setTimeout(() => p.remove(), 900);
  }
}

function estadoStockBadge(v) {
  if (v.stockActual <= 0) return `<span class="badge badge--agotado">Agotado</span>`;
  if (v.stockActual <= v.stockMinimo) return `<span class="badge badge--alerta">Últimas ${v.stockActual}</span>`;
  return `<span class="badge badge--ok">Disponible</span>`;
}

/* ---------------------------------------------------------------------
   Avatar de perfil: foto subida, ícono prediseñado o inicial
   --------------------------------------------------------------------- */
function htmlAvatar(c, clase = "") {
  const url = c && c.avatarUrl;
  if (url && url.startsWith("preset:")) {
    const icono = url.slice(7);
    return `<span class="avatar avatar--preset avatar--${esc(icono)} ${clase}">${ico(icono)}</span>`;
  }
  if (url && imgUrl(url)) {
    const inicial = esc(((c && c.nombre) || "?").charAt(0).toUpperCase());
    return `<span class="avatar ${clase}" data-inicial="${inicial}"><img src="${esc(imgUrl(url))}" alt="" loading="lazy" data-si-falla="quitar" /></span>`;
  }
  return `<span class="avatar avatar--inicial ${clase}">${esc(((c && c.nombre) || "?").charAt(0).toUpperCase())}</span>`;
}

/* ---------------------------------------------------------------------
   Estado compartido: cliente activo y carrito
   --------------------------------------------------------------------- */
const Estado = {
  cliente() {
    return almacen.leer(LS_CLIENTE, null);
  },
  guardarCliente(c) {
    if (!c) return;
    almacen.guardar(LS_CLIENTE, {
      codigoUnico: c.codigoUnico,
      nombre: c.nombre,
      contacto: c.contacto,
      email: c.email || "",
      alertasCorreo: !!c.alertasCorreo,
      avatarUrl: c.avatarUrl || null,
      nivel: c.nivel,
      puntos: c.puntos,
      porcentajeDescuento: c.porcentajeDescuento,
      siguienteNivel: c.siguienteNivel,
      puntosFaltantes: c.puntosFaltantes,
      progresoNivel: c.progresoNivel,
      fechaRegistro: c.fechaRegistro,
    });
    pintarChipCliente();
  },
  /** Guarda el JWT + cliente que devuelve el login o el registro (TokenResponse). */
  iniciarSesion(r) {
    almacen.guardar(LS_TOKEN, r.accessToken);
    this.guardarCliente(r.cliente);
    document.dispatchEvent(new CustomEvent("glowlab:sesion"));
  },
  /** Salir por voluntad propia: descarta el token (el servidor no guarda sesiones) y VACÍA el carrito. */
  async cerrarSesion() {
    if (tokenCliente()) await api("/clientes/logout", { method: "POST" }).catch(() => {});
    almacen.borrar(LS_TOKEN);
    almacen.borrar(LS_CLIENTE);
    this.guardarCarrito({ items: [], combo: null });
    pintarChipCliente();
    document.dispatchEvent(new CustomEvent("glowlab:sesion"));
  },
  sesionExpirada() {
    almacen.borrar(LS_TOKEN);
    almacen.borrar(LS_CLIENTE);
    pintarChipCliente();
  },
  carrito() {
    const c = almacen.leer(LS_CARRITO, null);
    return c && Array.isArray(c.items) ? c : { items: [], combo: null };
  },
  guardarCarrito(carrito) {
    almacen.guardar(LS_CARRITO, carrito);
    actualizarBadgeCarrito(true);
    if (!$("#panel-carrito")?.classList.contains("oculto")) renderCarrito();
  },
};

const contarItems = (carrito = Estado.carrito()) =>
  carrito.items.reduce((s, i) => s + i.cantidad, 0) + (carrito.combo ? carrito.combo.cantidad : 0);

const carritoVacio = (carrito = Estado.carrito()) => carrito.items.length === 0 && !carrito.combo;

function unidadesEnCarrito(idVariante, carrito = Estado.carrito()) {
  const suelta = carrito.items.find((i) => i.idVariante === idVariante);
  const enCombo = carrito.combo && carrito.combo.variantes.some((v) => v.idVariante === idVariante) ? carrito.combo.cantidad : 0;
  return (suelta ? suelta.cantidad : 0) + enCombo;
}

function stockConocido(idVariante, carrito) {
  const suelta = carrito.items.find((i) => i.idVariante === idVariante);
  if (suelta) return suelta.stockActual;
  const enCombo = carrito.combo && carrito.combo.variantes.find((v) => v.idVariante === idVariante);
  return enCombo ? enCombo.stockActual : Infinity;
}

function agregarAlCarrito(v, cantidad = 1) {
  const carrito = Estado.carrito();
  if (v.stockActual <= 0) {
    toast(`${v.producto} (${v.tono}) está agotado.`, "error");
    return false;
  }
  if (unidadesEnCarrito(v.idVariante, carrito) + cantidad > v.stockActual) {
    toast(`Solo hay ${v.stockActual} unidades de ${v.tono}. Ya tienes el máximo en tu carrito.`, "error");
    return false;
  }
  const existente = carrito.items.find((i) => i.idVariante === v.idVariante);
  if (existente) {
    existente.cantidad += cantidad;
    existente.stockActual = v.stockActual;
    existente.imagenUrl = v.imagenUrl || null;
  } else {
    carrito.items.push({
      idVariante: v.idVariante,
      cantidad,
      producto: v.producto,
      tono: v.tono,
      codigoHex: v.codigoHex,
      imagenUrl: v.imagenUrl || null,
      precio: v.precio,
      stockActual: v.stockActual,
    });
  }
  Estado.guardarCarrito(carrito);
  toast(`${v.producto} · ${v.tono} agregado al carrito`, "ok");
  return true;
}

function agregarCombo(combo) {
  if (!combo || !combo.variantes || combo.variantes.length === 0) {
    toast("El Kit Top Ventas no está disponible ahora.", "error");
    return false;
  }
  const carrito = Estado.carrito();
  const sinStock = combo.variantes.find((v) => unidadesEnCarrito(v.idVariante, carrito) + 1 > v.stockActual);
  if (sinStock) {
    toast(`No hay stock suficiente de ${sinStock.producto} (${sinStock.tono}) para otro kit.`, "error");
    return false;
  }
  carrito.combo = {
    cantidad: (carrito.combo ? carrito.combo.cantidad : 0) + 1,
    porcentaje: combo.porcentajeDescuento,
    precioNormal: combo.precioNormal,
    precioCombo: combo.precioCombo,
    variantes: combo.variantes.map((v) => ({
      idVariante: v.idVariante,
      producto: v.producto,
      tono: v.tono,
      codigoHex: v.codigoHex,
      imagenUrl: v.imagenUrl || null,
      precio: v.precio,
      stockActual: v.stockActual,
    })),
  };
  Estado.guardarCarrito(carrito);
  toast(`Kit Top Ventas agregado (-${combo.porcentajeDescuento}%)`, "ok");
  return true;
}

/* ---------------------------------------------------------------------
   Elementos comunes
   --------------------------------------------------------------------- */
function actualizarBadgeCarrito(animar = false) {
  const total = contarItems();
  $$(".js-badge-carrito").forEach((b) => {
    b.textContent = total;
    b.classList.toggle("oculto", total === 0);
    if (animar) {
      b.classList.remove("latido");
      void b.offsetWidth;
      b.classList.add("latido");
    }
  });
}

function pintarChipCliente() {
  const chip = $("#chip-cliente");
  if (!chip) return;
  const c = Estado.cliente();
  if (c) {
    chip.innerHTML = `${htmlAvatar(c, "avatar--chip")}<span class="chip-cliente__texto"><strong>${esc(c.nombre.split(" ")[0])}</strong><small>${esc(c.codigoUnico)}</small></span>`;
    chip.title = `${c.nombre} · ${c.puntos} pts · ${c.nivel}`;
    chip.classList.add("chip-cliente--activo");
  } else {
    chip.innerHTML = `${ico("usuario")}<span class="chip-cliente__texto">Ingresar</span>`;
    chip.title = "Ingresa con tu contraseña o crea tu cuenta";
    chip.classList.remove("chip-cliente--activo");
  }
}

function marcarNavActiva() {
  const pagina = document.body.dataset.page;
  $$(".nav-item[data-nav]").forEach((a) => a.classList.toggle("activo", a.dataset.nav === pagina));
  $(".btn-admin")?.classList.toggle("activo", pagina === "admin");
}

async function refrescarCliente() {
  if (!tokenCliente()) {
    if (Estado.cliente()) Estado.sesionExpirada(); // datos viejos sin token (versión anterior)
    return null;
  }
  try {
    const actualizado = await api("/clientes/yo");
    Estado.guardarCliente(actualizado);
    return actualizado;
  } catch {
    return Estado.cliente();
  }
}

function htmlFidelidad(c, compacta = false) {
  const siguiente = c.siguienteNivel
    ? `Te faltan <strong>${c.puntosFaltantes} pts</strong> para ${esc(c.siguienteNivel)}`
    : "¡Nivel máximo alcanzado!";
  const pct = Math.round(Number(c.porcentajeDescuento || 0) * 100);
  return `
    <div class="fidelidad">
      <div class="fidelidad__fila">
        <div>
          <p class="sobretitulo">${compacta ? "Tus puntos GlowLab" : "Puntos acumulados"}</p>
          <p class="fidelidad__puntos">${c.puntos}<span> pts</span></p>
        </div>
        <span class="badge nivel-${esc(c.nivel)}">${ico(c.nivel === "ORO" ? "corona" : c.nivel === "PLATA" ? "estrella" : "hoja")} ${esc(c.nivel)} · ${pct}%</span>
      </div>
      <div class="progreso" aria-label="Progreso de nivel"><div class="progreso__barra" data-progreso="${c.progresoNivel}"></div></div>
      <p class="texto-sec texto-peq">${siguiente}</p>
    </div>`;
}

function animarProgreso(raiz = document) {
  requestAnimationFrame(() => $$(".progreso__barra", raiz).forEach((b) => (b.style.width = `${b.dataset.progreso || 0}%`)));
}

function miniaturaVariante(v, clase = "") {
  const img = imgUrl(v.imagenUrl);
  return img
    ? `<img class="miniatura ${clase}" src="${esc(img)}" alt="" loading="lazy" style="--tono:${hexSeguro(v.codigoHex)}" />`
    : `<span class="miniatura miniatura--color ${clase}" style="--tono:${hexSeguro(v.codigoHex)}"></span>`;
}

/* ---------------------------------------------------------------------
   Seguimiento de pedidos: línea de tiempo
   --------------------------------------------------------------------- */
const ETIQUETAS_ESTADO = {
  RECIBIDO: "Recibido",
  PREPARANDO: "Preparando",
  ENVIADO: "En camino",
  ENTREGADO: "Entregado",
  CANCELADO: "Cancelado",
};

function etiquetaEstado(p) {
  if (p.estado === "ENVIADO" && p.tipoEntrega === "RECOGER") return "Listo para recoger";
  return ETIQUETAS_ESTADO[p.estado] || p.estado;
}

function pillEstado(p) {
  return `<span class="pill pill--${esc(p.estado.toLowerCase())}">${esc(etiquetaEstado(p))}</span>`;
}

function htmlTimeline(p) {
  if (p.estado === "CANCELADO") {
    return `<div class="timeline-cancelado">${ico("alerta")} Este pedido fue cancelado${p.estadoPago === "REEMBOLSADO" ? " y el pago fue reembolsado" : ""}.</div>`;
  }
  const recoger = p.tipoEntrega === "RECOGER";
  const pasos = [
    { icono: "check", texto: "Recibido" },
    { icono: "regalo", texto: "Preparando" },
    { icono: recoger ? "tienda" : "camion", texto: recoger ? "Listo para recoger" : "En camino" },
    { icono: "corazon", texto: "Entregado" },
  ];
  return `<ol class="timeline" style="--paso:${p.paso}">
    ${pasos
      .map(
        (s, i) => `<li class="timeline__paso ${i < p.paso ? "hecho" : ""} ${i === p.paso ? "actual" : ""}">
          <span class="timeline__punto">${ico(s.icono)}</span><span class="timeline__texto">${s.texto}</span></li>`
      )
      .join("")}
  </ol>`;
}

function htmlHistorial(p) {
  return `<ul class="historial">${[...(p.historial || [])]
    .reverse()
    .map((h) => `<li><span class="historial__fecha">${fechaCorta(h.fecha)}</span><span>${esc(h.nota || h.estado)}</span></li>`)
    .join("")}</ul>`;
}

function htmlTarjetaPedido(p, { abierto = false, publico = false } = {}) {
  const thumbs = (p.items || [])
    .slice(0, 4)
    .map((it) => miniaturaVariante({ imagenUrl: it.imagen_url, codigoHex: it.codigo_hex }, "miniatura--peq"))
    .join("");
  const entrega =
    p.tipoEntrega === "RECOGER" ? `${ico("tienda")} Recoger en tienda` : `${ico("pin")} ${esc(p.direccion || "")}${p.ciudad ? ", " + esc(p.ciudad) : ""}`;
  return `
    <details class="pedido" ${abierto ? "open" : ""}>
      <summary class="pedido__resumen">
        <div class="pedido__principal">
          <p class="pedido__codigo">${esc(p.codigoSeguimiento)} ${pillEstado(p)}</p>
          <p class="texto-peq texto-sec">${fechaDia(p.fechaPedido)} · ${p.cantidadArticulos} artículo(s) · <strong>${pesos(p.total)}</strong></p>
        </div>
        <div class="pedido__thumbs">${thumbs}</div>
        <span class="pedido__flecha">${ico("flecha")}</span>
      </summary>
      <div class="pedido__detalle">
        ${htmlTimeline(p)}
        <div class="pedido__datos">
          <p>${entrega}</p>
          <p>${ico(iconoPago(p.metodoPago))} ${esc(p.detallePago || "")} · <span class="pago-${esc((p.estadoPago || "").toLowerCase())}">${esc((p.estadoPago || "").toLowerCase())}</span></p>
          ${publico ? "" : `<p>${ico("chispa")} ${p.puntosGanados} puntos ganados</p>`}
        </div>
        <ul class="pedido__items">${(p.items || [])
          .map(
            (it) => `<li>${miniaturaVariante({ imagenUrl: it.imagen_url, codigoHex: it.codigo_hex }, "miniatura--peq")}
              <span>${esc(it.producto)} · ${esc(it.tono)} × ${it.cantidad}${Number(it.devuelto || 0) > 0 ? ` <em class="texto-sec">(${it.devuelto} en devolución)</em>` : ""}</span><strong>${pesos(it.subtotal)}</strong></li>`
          )
          .join("")}</ul>
        ${htmlHistorial(p)}
        ${!publico && p.estado === "ENTREGADO" && (p.items || []).some((it) => Number(it.devuelto || 0) < Number(it.cantidad))
          ? `<div class="acciones mt-12"><button class="btn btn--borde btn--peq" type="button" data-devolver="${p.idPedido}">${ico("devolver")} Solicitar devolución</button></div>`
          : ""}
      </div>
    </details>`;
}

const iconoPago = (m) =>
  ({ TARJETA: "tarjeta", PSE: "banco", NEQUI: "movil", DAVIPLATA: "movil", CONTRA_ENTREGA: "billete", PAGO_TIENDA: "tienda" }[m] || "billete");

/* ---------------------------------------------------------------------
   Notificaciones (campana): pedidos + ofertas
   --------------------------------------------------------------------- */
let ofertasCache = [];
let pedidosCache = [];

async function cargarNotificaciones() {
  // Los pedidos solo se piden si esta página envía el token de la clienta
  // (en el panel admin no se envía, y la llamada respondería 401)
  const conSesion = Estado.cliente() && tokenPara("/clientes/yo/pedidos");
  const [ofertas, pedidos] = await Promise.all([
    api("/ofertas").catch(() => []),
    conSesion ? api("/clientes/yo/pedidos").catch(() => []) : Promise.resolve([]),
  ]);
  ofertasCache = ofertas;
  pedidosCache = pedidos;
  actualizarBadgeNotif();
}

function novedades() {
  const vistas = almacen.leer(LS_OFERTAS_VISTAS, []);
  const pedidosVistos = almacen.leer(LS_PEDIDOS_VISTOS, {});
  const ofertas = ofertasCache.filter((o) => !vistas.includes(o.idOferta)).map((o) => o.idOferta);
  const pedidos = pedidosCache.filter((p) => pedidosVistos[p.codigoSeguimiento] !== p.estado).map((p) => p.codigoSeguimiento);
  return { ofertas, pedidos };
}

function actualizarBadgeNotif() {
  const n = novedades();
  const total = n.ofertas.length + n.pedidos.length;
  $$(".js-badge-notif").forEach((b) => {
    b.textContent = total;
    b.classList.toggle("oculto", total === 0);
  });
}

function abrirNotificaciones() {
  pintarNotificaciones();
  abrirCapa("panel-notif");
  almacen.guardar(LS_OFERTAS_VISTAS, ofertasCache.map((o) => o.idOferta));
  almacen.guardar(LS_PEDIDOS_VISTOS, Object.fromEntries(pedidosCache.map((p) => [p.codigoSeguimiento, p.estado])));
  actualizarBadgeNotif();
}

function pintarNotificaciones() {
  const n = novedades();
  const c = Estado.cliente();
  const activos = pedidosCache.filter((p) => p.activo || n.pedidos.includes(p.codigoSeguimiento)).slice(0, 3);
  const nueva = `<span class="badge badge--nueva">Nuevo</span>`;

  $("#notif-pedidos").innerHTML = activos.length
    ? `<h3 class="hoja__sub">${ico("camion")} Tus pedidos</h3><div class="lista">${activos
        .map(
          (p) => `<a class="notif__item" href="cliente.html#pedidos">
            <span class="notif__icono">${ico(p.estado === "ENTREGADO" ? "corazon" : p.estado === "CANCELADO" ? "alerta" : "paquete")}</span>
            <span class="notif__texto"><strong>${esc(p.codigoSeguimiento)} · ${esc(etiquetaEstado(p))} ${n.pedidos.includes(p.codigoSeguimiento) ? nueva : ""}</strong>
            <small>${esc((p.historial || []).slice(-1)[0]?.nota || "")}</small></span></a>`
        )
        .join("")}</div>`
    : "";

  const aviso =
    c && c.siguienteNivel
      ? `<div class="notif__item"><span class="notif__icono">${ico("estrella")}</span><span class="notif__texto">
        <strong>${esc(c.nombre.split(" ")[0])}, te faltan ${c.puntosFaltantes} pts para ${esc(c.siguienteNivel)}</strong>
        <small>Cada $1.000 de compra suma 1 punto.</small></span></div>`
      : "";

  $("#notif-ofertas").innerHTML =
    aviso +
    (ofertasCache.length
      ? ofertasCache
          .map(
            (o) => `<a class="notif__item notif__item--oferta" href="${esc(urlOferta(o))}" data-oferta="${o.idOferta}">
            <span class="notif__icono">${ico("cupon")}</span>
            <span class="notif__texto"><strong>${esc(o.titulo)} ${n.ofertas.includes(o.idOferta) ? nueva : ""}</strong><small>${esc(o.mensaje)}</small></span></a>`
          )
          .join("")
      : `<p class="texto-peq texto-sec">No hay ofertas por ahora.</p>`);
}

/* =====================================================================
   CARRITO GLOBAL (cajón) + CHECKOUT  (v4: pagar como cliente o sin registrarse)
   ===================================================================== */
let modoCompra = "cliente"; // "cliente" o "invitado" (solo cuando no hay sesión)

/** Beneficios reales de crear una cuenta (se muestran en el carrito, el checkout y el perfil). */
function htmlBeneficios(totalCompra = null, compacto = false) {
  const puntos = totalCompra ? Math.floor(Number(totalCompra) / 1000) : null;
  return `
    <div class="beneficios ${compacto ? "beneficios--compacto" : ""}">
      <p class="beneficios__titulo">${ico("girasol")} Crea un usuario y tendrás beneficios</p>
      <ul>
        <li>${ico("chispa")} <span>${puntos ? `Con esta compra ganarías <strong>${puntos} puntos</strong>` : "Puntos en cada compra"} y descuentos de PLATA (5%) y ORO (10%)</span></li>
        <li>${ico("campana")} <span>Alertas en tu correo cuando un <strong>producto exclusivo</strong> esté por agotarse</span></li>
        ${compacto ? "" : `<li>${ico("paquete")} <span>Historial y seguimiento de tus pedidos, y devoluciones fáciles</span></li>`}
      </ul>
      <a class="btn btn--girasol btn--peq" href="cliente.html#crear">${ico("usuario")} Crear mi cuenta gratis</a>
    </div>`;
}

function abrirCarrito() {
  renderCarrito();
  abrirCapa("panel-carrito");
}

function renderCarrito() {
  const carrito = Estado.carrito();
  const lista = $("#carrito-lista");
  $("#carrito-contador").textContent = contarItems(carrito);

  if (carritoVacio(carrito)) {
    lista.innerHTML = `<div class="vacio">${girasolSVG("vacio__girasol")}<p><strong>Tu carrito está vacío</strong></p>
      <p class="texto-peq texto-sec">Elige tus tonos favoritos o agrega el Kit Top Ventas.</p>
      <a class="btn btn--girasol btn--peq" href="catalogo.html">${ico("catalogo")} Ver catálogo</a></div>`;
  } else {
    const comboHtml = carrito.combo
      ? `<div class="carrito__item carrito__item--kit">
          <div class="carrito__kit-thumbs">${carrito.combo.variantes.map((v) => miniaturaVariante(v, "miniatura--peq")).join("")}</div>
          <div class="carrito__info">
            <p class="carrito__nombre">${ico("estrella")} Kit Top Ventas</p>
            <p class="texto-peq texto-sec">-${carrito.combo.porcentaje}% · ${pesos(carrito.combo.precioCombo)} c/u</p>
          </div>
          <div class="cantidad">
            <button class="btn-icono btn-icono--peq" data-accion="combo-menos" aria-label="Quitar un kit">${ico("menos")}</button>
            <span>${carrito.combo.cantidad}</span>
            <button class="btn-icono btn-icono--peq" data-accion="combo-mas" aria-label="Agregar un kit">${ico("mas")}</button>
          </div>
        </div>`
      : "";
    lista.innerHTML =
      comboHtml +
      carrito.items
        .map(
          (i) => `
        <div class="carrito__item">
          ${miniaturaVariante(i)}
          <div class="carrito__info">
            <p class="carrito__nombre">${esc(i.producto)}</p>
            <p class="texto-peq texto-sec">${esc(i.tono)} · ${pesos(i.precio)}</p>
          </div>
          <div class="cantidad">
            <button class="btn-icono btn-icono--peq" data-accion="menos" data-id="${i.idVariante}" aria-label="Quitar uno">${ico("menos")}</button>
            <span>${i.cantidad}</span>
            <button class="btn-icono btn-icono--peq" data-accion="mas" data-id="${i.idVariante}" aria-label="Agregar uno">${ico("mas")}</button>
          </div>
        </div>`
        )
        .join("");
  }
  pintarSesionCarrito();
  actualizarResumen();
}

function accionCarrito(e) {
  const boton = e.target.closest("[data-accion]");
  if (!boton) return;
  const carrito = Estado.carrito();
  const accion = boton.dataset.accion;
  const id = Number(boton.dataset.id);
  if (accion === "mas" || accion === "menos") {
    const item = carrito.items.find((i) => i.idVariante === id);
    if (!item) return;
    if (accion === "mas") {
      if (unidadesEnCarrito(id, carrito) + 1 > item.stockActual) return toast(`Solo hay ${item.stockActual} unidades de ${item.tono}.`, "error");
      item.cantidad++;
    } else {
      item.cantidad--;
      if (item.cantidad <= 0) carrito.items = carrito.items.filter((i) => i.idVariante !== id);
    }
  }
  if (accion === "combo-mas" && carrito.combo) {
    const falta = carrito.combo.variantes.find(
      (v) => unidadesEnCarrito(v.idVariante, carrito) + 1 > Math.min(v.stockActual, stockConocido(v.idVariante, carrito))
    );
    if (falta) return toast(`No hay stock de ${falta.tono} para otro kit.`, "error");
    carrito.combo.cantidad++;
  }
  if (accion === "combo-menos" && carrito.combo) {
    carrito.combo.cantidad--;
    if (carrito.combo.cantidad <= 0) carrito.combo = null;
  }
  Estado.guardarCarrito(carrito);
}

/** Caja de sesión del carrito: con cuenta muestra quién compra; sin cuenta invita a ingresar o crearla. */
function pintarSesionCarrito() {
  const c = Estado.cliente();
  const caja = $("#carrito-sesion");
  if (!caja) return;
  caja.innerHTML = c
    ? `<div class="carrito__cliente">${htmlAvatar(c, "avatar--peq")}<span class="texto-peq"><strong>${esc(c.nombre)}</strong> · ${c.puntos} pts</span>
         <span class="badge nivel-${esc(c.nivel)}">${esc(c.nivel)} · ${Math.round(Number(c.porcentajeDescuento || 0) * 100)}%</span></div>`
    : `<div class="carrito__invitado">
         <p class="texto-peq">${ico("usuario")} ¿Tienes cuenta? <a href="cliente.html">Ingresa</a> para usar tu descuento y sumar puntos. También puedes comprar sin registrarte.</p>
       </div>`;
}

function solicitudDesdeCarrito(pago = null, invitado = null) {
  const carrito = Estado.carrito();
  return {
    items: carrito.items.map((i) => ({ idVariante: i.idVariante, cantidad: i.cantidad })),
    cantidadCombos: carrito.combo ? carrito.combo.cantidad : 0,
    pago,
    invitado,
  };
}

let ultimoResumen = null;
let resumenPeticion = 0;

function htmlResumen(r) {
  const pctNivel = Math.round(Number(r.porcentajeNivel) * 100);
  const sinCuenta = !r.cliente;
  return `
    <div class="resumen__fila"><span>Subtotal</span><span>${pesos(r.subtotal)}</span></div>
    ${Number(r.descuentoCombo) > 0 ? `<div class="resumen__fila resumen__fila--desc"><span>Descuento kit</span><span>− ${pesos(r.descuentoCombo)}</span></div>` : ""}
    ${sinCuenta ? `<div class="resumen__fila texto-sec"><span>Descuento de nivel</span><span>Solo con cuenta</span></div>`
                : `<div class="resumen__fila ${pctNivel > 0 ? "resumen__fila--desc" : ""}"><span>Nivel ${esc(r.nivel)} (${pctNivel}%)</span><span>− ${pesos(r.descuentoNivel)}</span></div>`}
    <div class="resumen__total"><span>Total</span><span>${pesos(r.total)}</span></div>
    ${sinCuenta ? `<p class="resumen__puntos resumen__puntos--apagado">${ico("chispa")} <span>Con cuenta ganarías <strong>${Math.floor(Number(r.total) / 1000)} puntos</strong></span></p>`
                : `<p class="resumen__puntos">${ico("chispa")} <span>Ganarás <strong>${r.puntosGanados} puntos</strong></span></p>`}`;
}

async function actualizarResumen() {
  const caja = $("#carrito-resumen");
  const boton = $("#btn-checkout");
  if (carritoVacio()) {
    caja.innerHTML = "";
    boton.disabled = true;
    $("#carrito-ayuda").textContent = "";
    ultimoResumen = null;
    return;
  }
  const id = ++resumenPeticion;
  try {
    const r = await api("/carrito/resumen", { method: "POST", body: JSON.stringify(solicitudDesdeCarrito()) });
    if (id !== resumenPeticion) return;
    ultimoResumen = r;
    caja.innerHTML = htmlResumen(r) + (Estado.cliente() ? "" : htmlBeneficios(r.total, true));
    boton.disabled = false;
    $("#carrito-ayuda").textContent = "";
  } catch (e) {
    if (id !== resumenPeticion) return;
    ultimoResumen = null;
    pintarError(caja, e);
    boton.disabled = true;
    $("#carrito-ayuda").textContent = "Ajusta tu carrito para continuar.";
  }
}

/* ---------- Checkout en 4 pasos: Cliente · Entrega · Pago · Confirmar ---------- */
let opcionesCheckout = null;
let pasoCheckout = 1;

async function abrirCheckout() {
  if (carritoVacio()) return toast("Tu carrito está vacío.", "error");
  try {
    opcionesCheckout = opcionesCheckout || (await api("/checkout/opciones"));
  } catch (e) {
    return avisarError(e);
  }
  $("#checkout-tienda").textContent = opcionesCheckout.direccionTienda;
  $("#co-banco").innerHTML = `<option value="">Elige tu banco</option>` + opcionesCheckout.bancos.map((b) => `<option>${esc(b)}</option>`).join("");
  const c = Estado.cliente();
  if (c && /^\+?\d[\d\s-]{6,}$/.test(c.contacto || "") && !$("#co-telefono").value) $("#co-telefono").value = c.contacto;
  modoCompra = c ? "cliente" : modoCompra;
  pintarPasoCliente();
  pintarMetodosPago();
  irAPaso(1);
  cerrarCapa("panel-carrito");
  abrirModal("modal-checkout");
}

/** Paso 1: con sesión muestra la cuenta; sin sesión sugiere pagar como cliente o sin registrarse. */
function pintarPasoCliente() {
  const c = Estado.cliente();
  const caja = $("#checkout-cliente");
  if (c) {
    caja.innerHTML = `
      <div class="checkout-cuenta">
        ${htmlAvatar(c, "avatar--medio")}
        <div><p class="sobretitulo">Comprando como</p><p class="checkout-cuenta__nombre">${esc(c.nombre)} · ${esc(c.codigoUnico)}</p>
          <p class="texto-peq texto-sec">Nivel ${esc(c.nivel)}: ${Math.round(Number(c.porcentajeDescuento || 0) * 100)}% de descuento ·
          ganarás ${ultimoResumen ? ultimoResumen.puntosGanados : "—"} puntos</p></div>
      </div>`;
    return;
  }
  caja.innerHTML = `
    <div class="opciones opciones--2" role="radiogroup" aria-label="¿Cómo quieres comprar?">
      <label class="opcion"><input type="radio" name="modoCompra" value="cliente" ${modoCompra === "cliente" ? "checked" : ""} />
        <span class="opcion__icono">${ico("usuario")}</span><span class="opcion__texto"><strong>Pagar como cliente</strong><small>Usa tu descuento y suma puntos</small></span></label>
      <label class="opcion"><input type="radio" name="modoCompra" value="invitado" ${modoCompra === "invitado" ? "checked" : ""} />
        <span class="opcion__icono">${ico("bolsa")}</span><span class="opcion__texto"><strong>Comprar sin registrarme</strong><small>Rápido, solo con tu correo</small></span></label>
    </div>
    <div id="checkout-modo-cliente" class="${modoCompra === "cliente" ? "" : "oculto"}">
      <div class="form-grid form-grid--2">
        <div class="campo"><label for="co-identificador">Código o correo</label><input class="input" id="co-identificador" autocomplete="username" placeholder="GLOW-1042 o tu correo" /></div>
        <div class="campo"><label for="co-clave">Contraseña</label><input class="input" id="co-clave" type="password" autocomplete="current-password" /></div>
        <div class="campo campo--ancho oculto" id="co-clave-nueva-campo"><label for="co-clave-nueva">Crea tu contraseña (primera vez)</label>
          <input class="input" id="co-clave-nueva" type="password" autocomplete="new-password" placeholder="Mínimo 8 caracteres, letras y números" /></div>
      </div>
      <button class="btn btn--primario btn--peq mt-10" type="button" id="btn-co-ingresar">${ico("candado")} Ingresar y continuar</button>
    </div>
    <div id="checkout-modo-invitado" class="${modoCompra === "invitado" ? "" : "oculto"}">
      <div class="form-grid form-grid--2">
        <div class="campo"><label for="inv-nombre">Nombre *</label><input class="input" id="inv-nombre" autocomplete="name" maxlength="100" /></div>
        <div class="campo"><label for="inv-email">Correo * (para el seguimiento)</label><input class="input" id="inv-email" type="email" autocomplete="email" maxlength="120" /></div>
      </div>
    </div>
    ${htmlBeneficios(ultimoResumen ? ultimoResumen.total : null)}`;
}

async function ingresarEnCheckout() {
  const identificador = $("#co-identificador").value.trim();
  const password = $("#co-clave").value;
  const nueva = $("#co-clave-nueva");
  const error = $("#checkout-error");
  error.textContent = "";
  try {
    let r;
    if (!$("#co-clave-nueva-campo").classList.contains("oculto")) {
      r = await api("/clientes/primera-clave", { method: "POST", body: JSON.stringify({ codigo: identificador, password: nueva.value }) });
    } else {
      r = await api("/clientes/login", { method: "POST", body: JSON.stringify({ usuario: identificador, password }) });
    }
    Estado.iniciarSesion(r);
    toast(`¡Hola, ${r.cliente.nombre.split(" ")[0]}! Tu descuento ya está aplicado.`, "ok");
    await actualizarResumen();
    pintarPasoCliente();
    cargarNotificaciones();
    irAPaso(2);
  } catch (e) {
    if (e.tipo === TIPO_REQUIERE_CLAVE) {
      $("#co-clave-nueva-campo").classList.remove("oculto");
      $("#co-identificador").value = e.problema.codigo;
      error.textContent = "Tu cuenta aún no tiene contraseña: créala para continuar.";
      return;
    }
    error.textContent = e.message;
    avisarError(e);
  }
}

function tipoEntregaElegido() {
  return ($('#form-checkout input[name="tipoEntrega"]:checked') || {}).value || "DOMICILIO";
}

function pintarMetodosPago() {
  const entrega = tipoEntregaElegido();
  const actual = ($('#form-checkout input[name="metodoPago"]:checked') || {}).value;
  const metodos = Object.entries(opcionesCheckout.metodosPago).filter(
    ([k]) => !(k === "CONTRA_ENTREGA" && entrega !== "DOMICILIO") && !(k === "PAGO_TIENDA" && entrega !== "RECOGER")
  );
  $("#metodos-pago").innerHTML = metodos
    .map(
      ([k, texto]) => `<label class="opcion opcion--compacta"><input type="radio" name="metodoPago" value="${k}" ${k === actual ? "checked" : ""} />
        <span class="opcion__icono">${ico(iconoPago(k))}</span><span class="opcion__texto"><strong>${esc(texto)}</strong></span></label>`
    )
    .join("");
  mostrarExtraPago();
}

function mostrarExtraPago() {
  const metodo = ($('#form-checkout input[name="metodoPago"]:checked') || {}).value || "";
  $$(".pago-extra").forEach((x) => x.classList.toggle("oculto", !x.dataset.extra.split(" ").includes(metodo)));
}

function irAPaso(n) {
  pasoCheckout = n;
  $$("#form-checkout .paso").forEach((f) => f.classList.toggle("oculto", Number(f.dataset.paso) !== n));
  $$("#checkout-pasos li").forEach((li) => {
    const p = Number(li.dataset.paso);
    li.classList.toggle("activo", p === n);
    li.classList.toggle("hecho", p < n);
  });
  $("#btn-paso-atras").classList.toggle("invisible", n === 1);
  $("#btn-paso-siguiente").classList.toggle("oculto", n === 4);
  $("#btn-pagar").classList.toggle("oculto", n !== 4);
  $("#checkout-error").textContent = "";
  $("#campos-domicilio").classList.toggle("oculto", tipoEntregaElegido() !== "DOMICILIO");
  if (n === 4) pintarResumenCheckout();
}

function datosInvitado() {
  if (Estado.cliente() || modoCompra !== "invitado") return null;
  return { nombre: ($("#inv-nombre")?.value || "").trim(), email: ($("#inv-email")?.value || "").trim(), telefono: $("#co-telefono").value.trim() };
}

function datosPago() {
  const f = $("#form-checkout");
  const val = (n) => (f.elements[n] ? String(f.elements[n].value || "").trim() : "");
  return {
    tipoEntrega: tipoEntregaElegido(),
    direccion: val("direccion"),
    ciudad: val("ciudad"),
    telefono: val("telefono"),
    notas: val("notas"),
    metodoPago: ($('#form-checkout input[name="metodoPago"]:checked') || {}).value || "",
    telefonoPago: val("telefonoPago"),
    banco: val("banco"),
  };
}

/** Validación en el navegador (el backend vuelve a validar todo). */
function validarPaso(n) {
  const d = datosPago();
  const digitos = (s) => s.replace(/\D/g, "");
  if (n === 1 && !Estado.cliente()) {
    if (modoCompra === "cliente") return "Ingresa con tu contraseña o elige “Comprar sin registrarme”.";
    const inv = datosInvitado();
    if (!inv.nombre) return "Escribe tu nombre.";
    if (!/^[\w.+-]+@[\w-]+(\.[\w-]+)+$/.test(inv.email)) return "Escribe un correo válido para enviarte el seguimiento.";
  }
  if (n === 2) {
    if (d.tipoEntrega === "DOMICILIO" && (!d.direccion || !d.ciudad)) return "Escribe la dirección y la ciudad de entrega.";
    if (digitos(d.telefono).length < 7) return "Escribe un teléfono de contacto válido.";
  }
  if (n === 3) {
    if (!d.metodoPago) return "Elige una forma de pago.";
    if ((d.metodoPago === "NEQUI" || d.metodoPago === "DAVIPLATA") && !/^3\d{9}$/.test(digitos(d.telefonoPago)))
      return "Escribe el celular de la billetera (10 dígitos, empieza por 3).";
    if (d.metodoPago === "PSE" && !d.banco) return "Elige tu banco para pagar por PSE.";
  }
  return "";
}

function pintarResumenCheckout() {
  const d = datosPago();
  const c = Estado.cliente();
  const inv = datosInvitado();
  const carrito = Estado.carrito();
  const lineas = [
    ...(carrito.combo ? [{ nombre: `Kit Top Ventas × ${carrito.combo.cantidad}`, v: carrito.combo.variantes[0] }] : []),
    ...carrito.items.map((i) => ({ nombre: `${i.producto} · ${i.tono} × ${i.cantidad}`, v: i })),
  ];
  const metodoTexto = opcionesCheckout.metodosPago[d.metodoPago] || "";
  $("#checkout-resumen").innerHTML = `
    <div class="checkout-resumen">
      <div class="checkout-resumen__bloque">
        <p class="sobretitulo">Productos</p>
        <ul class="pedido__items">${lineas.map((l) => `<li>${miniaturaVariante(l.v, "miniatura--peq")}<span>${esc(l.nombre)}</span></li>`).join("")}</ul>
        <p class="sobretitulo mt-12">Comprador</p>
        <p>${ico("usuario")} ${c ? `${esc(c.nombre)} · ${esc(c.codigoUnico)}` : `${esc(inv.nombre)} · sin cuenta`}</p>
        <p class="texto-peq texto-sec">${esc(c ? c.email || "" : inv.email)}</p>
      </div>
      <div class="checkout-resumen__bloque">
        <p class="sobretitulo">Entrega</p>
        <p>${d.tipoEntrega === "RECOGER" ? `${ico("tienda")} Recoger en ${esc(opcionesCheckout.direccionTienda)}` : `${ico("pin")} ${esc(d.direccion)}, ${esc(d.ciudad)}`}</p>
        <p class="texto-peq texto-sec">${ico("telefono")} ${esc(d.telefono)}${d.notas ? " · " + esc(d.notas) : ""}</p>
        <p class="sobretitulo mt-12">Pago</p>
        <p>${ico(iconoPago(d.metodoPago))} ${esc(metodoTexto)}${d.metodoPago === "PSE" ? " · " + esc(d.banco) : ""}</p>
      </div>
      <div class="checkout-resumen__bloque resumen">${ultimoResumen ? htmlResumen(ultimoResumen) : ""}</div>
    </div>`;
}

async function pagarPedido(e) {
  e.preventDefault();
  const error = validarPaso(1) || validarPaso(2) || validarPaso(3);
  if (error) return ($("#checkout-error").textContent = error);
  const cliente = Estado.cliente();
  const boton = $("#btn-pagar");
  boton.disabled = true;
  boton.innerHTML = `<span class="spinner"></span> Procesando pago...`;
  try {
    const r = await api("/compras", { method: "POST", body: JSON.stringify(solicitudDesdeCarrito(datosPago(), datosInvitado())) });
    const datos = {
      idVenta: r.idVenta,
      pedido: r.pedido,
      subtotal: r.resumen.subtotal,
      descuento: r.resumen.descuentoTotal,
      total: r.resumen.total,
      puntosGanados: r.resumen.puntosGanados,
      invitado: !r.clienteActualizado,
      puntos: r.clienteActualizado ? r.clienteActualizado.puntos : 0,
      nivel: r.clienteActualizado ? r.clienteActualizado.nivel : null,
      subioNivel: !!(r.clienteActualizado && cliente && r.clienteActualizado.nivel !== cliente.nivel),
    };
    sesion.guardar(SS_COMPRA, datos); // sobrevive a una recarga de la página
    if (r.clienteActualizado) Estado.guardarCliente(r.clienteActualizado);
    Estado.guardarCarrito({ items: [], combo: null });
    $("#form-checkout").reset();
    cerrarModal("modal-checkout");
    mostrarModalCompra(datos);
    lluviaPetalos(innerWidth / 2, innerHeight / 3);
    cargarNotificaciones();
    document.dispatchEvent(new CustomEvent("glowlab:compra"));
  } catch (err) {
    $("#checkout-error").textContent = err.message;
    avisarError(err);
  } finally {
    boton.disabled = false;
    boton.innerHTML = `${ico("candado")} Confirmar y pagar`;
  }
}

function mostrarModalCompra(d) {
  const p = d.pedido;
  $("#compra-detalle").innerHTML = `
    <div class="compra-exito">
      <div class="compra-exito__check">${ico("check")}</div>
      <div>
        <p class="texto-sec">Venta #${d.idVenta} · ${p ? esc(p.detallePago) : ""}</p>
        ${p ? `<p class="codigo-seguimiento">Código de seguimiento: <strong>${esc(p.codigoSeguimiento)}</strong>
          <button class="btn-icono btn-icono--peq" type="button" data-copiar="${esc(p.codigoSeguimiento)}" aria-label="Copiar código">${ico("copiar")}</button></p>` : ""}
        ${p && p.emailContacto ? `<p class="texto-peq texto-sec">${ico("campana")} Te enviamos la confirmación a ${esc(p.emailContacto)}</p>` : ""}
      </div>
    </div>
    ${p ? htmlTimeline(p) : ""}
    <div class="resumen">
      <div class="resumen__fila"><span>Subtotal</span><span>${pesos(d.subtotal)}</span></div>
      <div class="resumen__fila resumen__fila--desc"><span>Descuentos</span><span>− ${pesos(d.descuento)}</span></div>
      <div class="resumen__total"><span>${p && p.estadoPago === "PENDIENTE" ? "A pagar" : "Pagado"}</span><span>${pesos(d.total)}</span></div>
    </div>
    ${d.invitado
      ? `<div class="mt-14">${htmlBeneficios(d.total)}</div>
         <p class="texto-peq texto-sec mt-8">Guarda tu código de seguimiento: con él puedes rastrear tu pedido en “Mi cuenta”.</p>`
      : `<div class="tarjeta tarjeta--crema mt-14">
          <p>${ico("chispa", "ico--acento")} Ganaste <strong>${d.puntosGanados} puntos</strong>. Ahora tienes <strong>${d.puntos} pts</strong>.</p>
          ${d.subioNivel ? `<p class="mt-6">${ico("corona", "ico--acento")} ¡Subiste a nivel <strong>${esc(d.nivel)}</strong>!</p>` : ""}
        </div>`}`;
  $("#btn-descargar-comprobante").dataset.venta = d.idVenta;
  $("#btn-descargar-comprobante").dataset.codigo = p ? p.codigoSeguimiento : "";
  $("#btn-ver-pedidos").classList.toggle("oculto", !!d.invitado);
  abrirModal("modal-compra");
}

function activarCarritoYCheckout() {
  $("#btn-carrito").addEventListener("click", abrirCarrito);
  $("#btn-notif").addEventListener("click", () => ($("#panel-notif").classList.contains("oculto") ? abrirNotificaciones() : cerrarCapa("panel-notif")));
  $("#carrito-lista").addEventListener("click", accionCarrito);
  $("#btn-vaciar").addEventListener("click", async () => {
    if (carritoVacio()) return;
    if (!(await confirmar("¿Vaciar el carrito?", "Se quitarán todos los productos y kits.", "Sí, vaciar"))) return;
    Estado.guardarCarrito({ items: [], combo: null });
  });
  $("#btn-checkout").addEventListener("click", abrirCheckout);
  $("#form-checkout").addEventListener("change", (e) => {
    if (e.target.name === "tipoEntrega") {
      $("#campos-domicilio").classList.toggle("oculto", tipoEntregaElegido() !== "DOMICILIO");
      pintarMetodosPago();
    }
    if (e.target.name === "metodoPago") mostrarExtraPago();
    if (e.target.name === "modoCompra") {
      modoCompra = e.target.value;
      $("#checkout-modo-cliente").classList.toggle("oculto", modoCompra !== "cliente");
      $("#checkout-modo-invitado").classList.toggle("oculto", modoCompra !== "invitado");
      $("#checkout-error").textContent = "";
    }
  });
  $("#form-checkout").addEventListener("click", (e) => {
    if (e.target.closest("#btn-co-ingresar")) ingresarEnCheckout();
  });
  $("#form-checkout").addEventListener("keydown", (e) => {
    if (e.key === "Enter" && e.target.closest("#checkout-modo-cliente input")) {
      e.preventDefault();
      ingresarEnCheckout();
    }
  });
  $("#btn-paso-siguiente").addEventListener("click", () => {
    const error = validarPaso(pasoCheckout);
    if (error) return ($("#checkout-error").textContent = error);
    if (pasoCheckout === 1 && !Estado.cliente()) {
      const inv = datosInvitado();
      if (inv && !$("#co-telefono").value) $("#co-telefono").value = "";
    }
    irAPaso(pasoCheckout + 1);
  });
  $("#btn-paso-atras").addEventListener("click", () => irAPaso(Math.max(1, pasoCheckout - 1)));
  $("#form-checkout").addEventListener("submit", pagarPedido);
  $("#btn-descargar-comprobante").addEventListener("click", async (e) => {
    try {
      const b = e.currentTarget;
      const nombre = await descargarTxt(`/ventas/${b.dataset.venta}/comprobante?codigo=${encodeURIComponent(b.dataset.codigo || "")}`);
      toast(`Descargado ${nombre}`, "ok");
    } catch (err) {
      avisarError(err);
    }
  });
  document.addEventListener("click", async (e) => {
    const b = e.target.closest("[data-copiar]");
    if (!b) return;
    await copiarTexto(b.dataset.copiar);
    toast(`${b.dataset.copiar} copiado`, "ok");
  });
  const ultima = sesion.leer(SS_COMPRA, null);
  if (ultima) mostrarModalCompra(ultima);
  if (location.hash === "#carrito") setTimeout(abrirCarrito, 250);
}

async function copiarTexto(texto) {
  try {
    await navigator.clipboard.writeText(texto);
  } catch {
    const area = document.createElement("textarea");
    area.value = texto;
    document.body.appendChild(area);
    area.select();
    document.execCommand("copy");
    area.remove();
  }
}

/* =====================================================================
   FICHA DEL PRODUCTO (banner con frase + información al oprimirlo)
   ===================================================================== */
const FRASES_POR_CATEGORIA = {
  labios: "¿Quieres unos labios hidratados y con color? Este es tu labial indicado",
  rostro: "Para una piel más suave y luminosa, este producto es perfecto",
  ojos: "Una mirada intensa que brilla todo el día",
  skincare: "Hidratación profunda para una piel radiante",
  "uñas": "Uñas con color y brillo que duran más",
};

function fraseProducto(v) {
  return v.frase || FRASES_POR_CATEGORIA[(v.categoria || "").toLowerCase()] || "Un toque de brillo girasol para tu rutina diaria";
}

const lineas = (texto) => String(texto || "").split(/\r?\n/).map((l) => l.trim()).filter(Boolean);

function abrirInfoProducto(prod) {
  const v = prod.variantes[prod.seleccion];
  const img = imgUrl(v.imagenUrl);
  const beneficios = lineas(v.beneficios);
  const pasos = lineas(v.modoUso);
  const agotado = v.stockActual <= 0;
  $("#info-contenido").innerHTML = `
    <button class="btn-icono info__cerrar" type="button" data-cerrar="modal-info" aria-label="Cerrar">${ico("cerrar")}</button>
    <div class="info">
      <div class="info__visual producto__visual" style="--tono:${hexSeguro(v.codigoHex)}">
        <span class="producto__semillas" aria-hidden="true"></span>
        ${girasolSVG("producto__girasol info__girasol")}
        <span class="producto__gota"></span>
        ${img ? `<img class="producto__img" src="${esc(img)}" alt="${esc(v.producto)} tono ${esc(v.tono)}" data-si-falla="quitar" />` : ""}
        <span class="producto__tono-flotante">${esc(v.tono)}</span>
        ${v.exclusivo ? `<span class="badge-exclusivo">${ico("corona")} Exclusivo</span>` : ""}
      </div>
      <div class="info__texto">
        <p class="producto__marca">${esc(v.marca)} · ${esc(v.categoria)}</p>
        <h2 id="info-nombre" class="info__nombre">${esc(v.producto)}</h2>
        <blockquote class="info__frase"><span class="info__comillas">${ico("chispa")}</span><span class="texto-luz">${esc(fraseProducto(v))}</span></blockquote>
        ${v.descripcion ? `<p class="texto-sec">${esc(v.descripcion)}</p>` : ""}
        ${beneficios.length ? `<h3 class="info__sub">${ico("girasol")} Beneficios</h3><ul class="info__beneficios">${beneficios.map((b) => `<li>${ico("check")} ${esc(b)}</li>`).join("")}</ul>` : ""}
        ${pasos.length ? `<h3 class="info__sub">${ico("pincel")} Cómo usarlo</h3><ol class="info__pasos">${pasos.map((pz) => `<li>${esc(pz)}</li>`).join("")}</ol>` : ""}
        <h3 class="info__sub">Tonos · ${esc(v.tono)} <span class="texto-sec">(${esc(v.acabado)})</span></h3>
        <div class="swatches">${prod.variantes
          .map((x, i) => `<button class="swatch ${i === prod.seleccion ? "activo" : ""} ${x.stockActual <= 0 ? "agotado" : ""}" type="button" data-info-swatch="${i}"
              style="background:${hexSeguro(x.codigoHex)}" aria-label="${esc(x.tono)}" title="${esc(x.tono)}"></button>`)
          .join("")}</div>
        ${v.exclusivo ? `<p class="aviso-exclusivo">${ico("campana")} Producto exclusivo: con tu cuenta te avisamos por correo cuando esté por agotarse.</p>` : ""}
        <div class="info__pie">
          <div><p class="precio">${pesos(v.precio)}</p><p class="texto-peq texto-sec">${agotado ? "Sin unidades" : `${v.stockActual} disponibles`}</p></div>
          <button class="btn btn--primario" type="button" data-info-agregar ${agotado ? "disabled" : ""}>${ico("bolsa")} ${agotado ? "Agotado" : "Agregar al carrito"}</button>
        </div>
      </div>
    </div>`;
  const modal = $("#modal-info");
  modal.dataset.producto = prod.info.idProducto;
  abrirModal("modal-info");
  const r = $(".info__frase", modal).getBoundingClientRect();
  lanzarParticulas(r.left + 30, r.top + 12, { forma: "chispa", cantidad: 8, colores: ["#FFFFFF", "#FFE08A", hexSeguro(v.codigoHex)], distancia: 50, tam: 12, duracion: 800 });
}

function activarInfoProducto() {
  const modal = $("#modal-info");
  if (!modal) return;
  modal.addEventListener("click", (e) => {
    const prod = productosEnPantalla.get(Number(modal.dataset.producto));
    if (!prod) return;
    const sw = e.target.closest("[data-info-swatch]");
    if (sw) {
      prod.seleccion = Number(sw.dataset.infoSwatch);
      abrirInfoProducto(prod);
      const tarjeta = $(`.producto[data-producto="${prod.info.idProducto}"]`);
      if (tarjeta) tarjeta.outerHTML = htmlProducto(prod, Number(tarjeta.dataset.indice), true);
    }
    if (e.target.closest("[data-info-agregar]") && agregarAlCarrito(prod.variantes[prod.seleccion])) lluviaPetalos(e.clientX, e.clientY);
  });
}

/* =====================================================================
   TARJETAS DE PRODUCTO EN CASCADA (catálogo e inicio)
   ===================================================================== */
const productosEnPantalla = new Map(); // idProducto -> { info, variantes, seleccion }
const ALTURAS = [190, 240, 210, 260, 200, 230];

function agruparPorProducto(variantes) {
  const mapa = new Map();
  variantes.forEach((v) => {
    if (!mapa.has(v.idProducto)) mapa.set(v.idProducto, { info: v, variantes: [], seleccion: 0 });
    mapa.get(v.idProducto).variantes.push(v);
  });
  mapa.forEach((p) => {
    const disponible = p.variantes.findIndex((v) => v.stockActual > 0);
    p.seleccion = disponible >= 0 ? disponible : 0;
  });
  return mapa;
}

/** Tarjeta de producto. La imagen y los colores cambian según el tono elegido. */
function htmlProducto(p, indice = 0, cambioTono = false) {
  const v = p.variantes[p.seleccion];
  const agotado = v.stockActual <= 0;
  const img = imgUrl(v.imagenUrl);
  const alto = ALTURAS[indice % ALTURAS.length];
  return `
    <article class="producto ${cambioTono ? "" : "producto--entrada"}" data-producto="${p.info.idProducto}" data-indice="${indice}"
             style="--tono:${hexSeguro(v.codigoHex)};--i:${indice};--alto:${alto}px">
      <div class="producto__visual ${cambioTono ? "cambio-tono" : ""}">
        <span class="producto__semillas" aria-hidden="true"></span>
        ${girasolSVG("producto__girasol")}
        <span class="producto__gota"></span>
        ${img ? `<img class="producto__img" src="${esc(img)}" alt="${esc(v.producto)} tono ${esc(v.tono)}" loading="lazy" data-si-falla="quitar" />` : ""}
        <span class="producto__estado">${estadoStockBadge(v)}</span>
        <span class="producto__tono-flotante">${esc(v.tono)}</span>
        ${v.exclusivo ? `<span class="badge-exclusivo">${ico("corona")} Exclusivo</span>` : ""}
      </div>
      <button class="producto__frase js-info" type="button" aria-label="Ver información de ${esc(v.producto)}">
        <span class="producto__frase-ico">${ico("chispa")}</span>
        <span class="producto__frase-texto">${esc(fraseProducto(v))}</span>
        <span class="producto__frase-mas">Ver más ${ico("flecha")}</span>
      </button>
      <div class="producto__cuerpo">
        <p class="producto__marca">${esc(v.marca)} · ${esc(v.categoria)}</p>
        <h3 class="producto__nombre">${esc(v.producto)}</h3>
        ${v.descripcion ? `<p class="producto__desc">${esc(v.descripcion)}</p>` : ""}
        <p class="producto__tono">${esc(v.tono)} <span>· ${esc(v.acabado)}</span></p>
        <div class="swatches" role="radiogroup" aria-label="Tonos de ${esc(v.producto)}">
          ${p.variantes
            .map(
              (x, i) => `<button class="swatch ${i === p.seleccion ? "activo" : ""} ${x.stockActual <= 0 ? "agotado" : ""}"
                data-swatch="${i}" style="background:${hexSeguro(x.codigoHex)}" role="radio"
                aria-checked="${i === p.seleccion}" aria-label="${esc(x.tono)}" title="${esc(x.tono)} · ${esc(x.acabado)}${x.stockActual <= 0 ? " (agotado)" : ""}"></button>`
            )
            .join("")}
        </div>
        <div class="producto__pie">
          <div>
            <p class="precio">${pesos(v.precio)}</p>
            <p class="texto-peq texto-sec">${agotado ? "Sin unidades" : `${v.stockActual} disponibles`}</p>
          </div>
          <button class="btn btn--primario btn--peq js-agregar" ${agotado ? "disabled" : ""}>${agotado ? "Agotado" : `${ico("bolsa")} Agregar`}</button>
        </div>
      </div>
    </article>`;
}

function pintarCascada(contenedor, mapa, limite = Infinity) {
  [...mapa.entries()].forEach(([id, p]) => productosEnPantalla.set(id, p));
  const lista = [...mapa.values()].slice(0, limite);
  contenedor.innerHTML = lista.map((p, i) => htmlProducto(p, i)).join("");
  mapa.forEach((p) => p.variantes.forEach((v) => v.imagenUrl && (new Image().src = imgUrl(v.imagenUrl))));
  return lista.length;
}

function activarTarjetas(contenedor) {
  contenedor.addEventListener("click", (e) => {
    const tarjeta = e.target.closest(".producto");
    if (!tarjeta) return;
    const prod = productosEnPantalla.get(Number(tarjeta.dataset.producto));
    const swatch = e.target.closest("[data-swatch]");
    let tarjetaActual = tarjeta;
    if (swatch && Number(swatch.dataset.swatch) !== prod.seleccion) {
      prod.seleccion = Number(swatch.dataset.swatch);
      tarjeta.outerHTML = htmlProducto(prod, Number(tarjeta.dataset.indice), true);
      tarjetaActual = $(`.producto[data-producto="${prod.info.idProducto}"]`, contenedor);
      $(".swatch.activo", tarjetaActual)?.focus();
    }
    brilloProducto(tarjetaActual, e.clientX, e.clientY, swatch ? hexSeguro(prod.variantes[prod.seleccion].codigoHex) : null);
    if (e.target.closest(".js-info")) return abrirInfoProducto(prod);
    if (e.target.closest(".js-agregar") && agregarAlCarrito(prod.variantes[prod.seleccion])) lluviaPetalos(e.clientX, e.clientY);
  });
}

function htmlCategoria(c, activa = false, href = null) {
  const icono = c.icono || "estrella";
  const contenido = `<span class="categoria__icono">${icoCategoria(icono)}</span><span class="categoria__nombre">${esc(c.nombre)}</span>`;
  return href
    ? `<a class="categoria ${activa ? "activa" : ""}" href="${href}" data-icono="${esc(icono)}">${contenido}</a>`
    : `<button class="categoria ${activa ? "activa" : ""}" type="button" data-valor="${esc(c.nombre)}" data-icono="${esc(icono)}">${contenido}</button>`;
}


/* =====================================================================
   COMPARTIDO ENTRE PÁGINAS (banner y saludo: inicio, cliente y vista previa del admin;
   etiquetas de devoluciones y buzón: cliente y admin)
   ===================================================================== */
function saludoSegunHora(nombre) {
  const h = new Date().getHours();
  const base = h < 12 ? "Buenos días" : h < 19 ? "Buenas tardes" : "Buenas noches";
  return `${base}${nombre ? ", " + nombre : ""}`;
}

/** Banner de bienvenida (también es la vista previa del admin). */
function htmlBanner(b, saludo = "") {
  const img = imgUrl(b.imagenUrl);
  return `
    ${petalosFlotantes(9)}
    ${girasolSVG("banner__girasol banner__girasol--grande")}
    ${girasolSVG("banner__girasol banner__girasol--peq")}
    <span class="banner__brillo" aria-hidden="true"></span>
    <div class="banner__contenido">
      ${b.etiqueta ? `<span class="banner__etiqueta">${ico("sol")} ${esc(b.etiqueta)}</span>` : ""}
      ${saludo ? `<p class="banner__saludo">${esc(saludo)}</p>` : ""}
      <h1 class="banner__titulo"><span class="texto-luz">${esc(b.titulo || "Bienvenida a GlowLab")}</span></h1>
      ${b.subtitulo ? `<p class="banner__sub">${esc(b.subtitulo)}</p>` : ""}
      ${b.textoBoton ? `<a class="btn btn--primario btn--grande banner__boton" href="${esc(enlaceSeguro(b.enlaceBoton || "catalogo.html"))}">${esc(b.textoBoton)} ${ico("flecha")}</a>` : ""}
    </div>
    ${img ? `<div class="banner__imagen"><img src="${esc(img)}" alt="" loading="lazy" data-si-falla="quitar-padre" /></div>` : ""}`;
}

const ETIQUETAS_DEVOLUCION = { SOLICITADA: "En revisión", APROBADA: "Aprobada", REEMBOLSADA: "Reembolsada", RECHAZADA: "Rechazada" };
const ETIQUETAS_SUGERENCIA = { SUGERENCIA: "Sugerencia", FELICITACION: "Felicitación", QUEJA: "Queja", IDEA_PRODUCTO: "Idea de producto" };
const ETIQUETAS_BUZON = { NUEVA: "Recibido", EN_REVISION: "En revisión", RESPONDIDA: "Respondido", ARCHIVADA: "Cerrado" };


/* =====================================================================
   EFECTOS v3.1: íconos de categoría animados, partículas, brillos,
   fondo que cambia según la sección y ofertas con destino automático
   ===================================================================== */

/** Íconos de categoría con partes separadas para poder animarlas. */
const ICONOS_CATEGORIA = {
  labial: `<g class="cat-parte lab-barra"><path d="M9.6 14V9.4L14.4 4.6V14"/><path d="M11.2 12.4h1.8" opacity=".5"/></g>
           <g class="cat-parte lab-tubo"><path d="M8.5 14h7v7h-7z"/><path d="M8.5 17h7"/></g>`,
  ojo: `<g class="cat-parte ojo-globo"><path d="M2.5 14s3.5-5.5 9.5-5.5S21.5 14 21.5 14 18 19.5 12 19.5 2.5 14 2.5 14z"/>
          <circle cx="12" cy="14" r="2.6"/><circle cx="12.9" cy="13.1" r=".7" fill="currentColor" stroke="none"/></g>
        <g class="cat-parte ojo-pestanas"><path d="M4.4 11.3 2.6 8.9M7.2 9.6 6 6.6M10.3 8.7 9.9 5.4M13.7 8.7l.4-3.3M16.8 9.6 18 6.6M19.6 11.3l1.8-2.4"/></g>`,
  brocha: `<g class="cat-parte bro-todo"><path d="M3.5 20.5 10 14"/><path d="m10 14-1.6-1.6 4.2-4.2a4 4 0 0 1 5.7 0 4 4 0 0 1 0 5.7l-4.2 4.2z"/><path d="m12.3 16.3 3-3"/></g>`,
  gota: `<g class="cat-parte gota-todo"><path d="M12 3s6 6.4 6 11a6 6 0 0 1-12 0c0-4.6 6-11 6-11z"/><path d="M9.3 14.3A2.7 2.7 0 0 0 12 17"/></g>`,
  esmalte: `<g class="cat-parte esm-tapa"><path d="M10 3h4v5h-4z"/></g>
            <g class="cat-parte esm-frasco"><path d="M8.2 8h7.6l1.2 3v8a2 2 0 0 1-2 2H9a2 2 0 0 1-2-2v-8z"/><path d="M7 14.5h10"/></g>`,
  perfume: `<g class="cat-parte per-tapa"><path d="M10 3h4v3h-4zM12 6v2"/></g>
            <g class="cat-parte per-frasco"><rect x="5" y="8" width="14" height="13" rx="3.5"/><circle cx="12" cy="14.5" r="2.6"/></g>`,
  pincel: `<g class="cat-parte pin-todo"><path d="m15.5 3 5.5 5.5-8.6 8.6-5.5-5.5z"/><path d="M6.9 11.6 3 21l9.4-3.9"/></g>`,
  espejo: `<g class="cat-parte esp-todo"><circle cx="12" cy="9" r="6"/><path d="M12 15v6M8.5 21h7"/></g><path class="cat-parte esp-brillo" d="M9.4 7.2A3 3 0 0 1 12 5.6"/>`,
  estrella: `<g class="cat-parte est-todo"><path d="m12 3.2 2.7 5.5 6.1.9-4.4 4.3 1 6.1L12 17.1 6.6 20l1-6.1-4.4-4.3 6.1-.9z"/></g>`,
  corazon: `<g class="cat-parte cor-todo"><path d="M12 20s-8-4.7-8-10.5A4.5 4.5 0 0 1 12 7a4.5 4.5 0 0 1 8 2.5C20 15.3 12 20 12 20z"/></g>`,
  hoja: `<g class="cat-parte hoja-todo"><path d="M5 19.5C5 10.5 11 5 20 5c0 9-5.5 15-14.5 15"/><path d="M5 19.5c3-4 6-7 10-9.5"/></g>`,
  sol: `<circle cx="12" cy="12" r="4"/><g class="cat-parte sol-rayos"><path d="M12 2.5v2M12 19.5v2M2.5 12h2M19.5 12h2M5.3 5.3l1.4 1.4M17.3 17.3l1.4 1.4M5.3 18.7l1.4-1.4M17.3 6.7l1.4-1.4"/></g>`,
  girasol: `<g class="cat-parte gir-petalos">${Array.from({ length: 8 }, (_, i) => `<path d="M12 2.6c1.5 1.7 1.5 3.7 0 5.4-1.5-1.7-1.5-3.7 0-5.4z" transform="rotate(${i * 45} 12 12)"/>`).join("")}</g><circle cx="12" cy="12" r="3.3"/>`,
};

function icoCategoria(nombre, clase = "") {
  const icono = ICONOS_CATEGORIA[nombre] ? nombre : "estrella";
  return `<svg class="ico cat-ico cat-ico--${icono} ${clase}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${ICONOS_CATEGORIA[icono]}</svg>`;
}

/* ---------- Motor de partículas ---------- */
const FORMAS = {
  chispa: `<svg viewBox="0 0 24 24"><path d="M12 1.5c.7 5.6 2.9 8.6 10.5 10.5-7.6 1.9-9.8 4.9-10.5 10.5-.7-5.6-2.9-8.6-10.5-10.5C9.1 10.1 11.3 7.1 12 1.5z" fill="currentColor"/></svg>`,
  corazon: `<svg viewBox="0 0 24 24"><path d="M12 21s-9-5.3-9-11.8A5 5 0 0 1 12 6a5 5 0 0 1 9 3.2C21 15.7 12 21 12 21z" fill="currentColor"/></svg>`,
  beso: `<svg viewBox="0 0 32 20"><path d="M1 9c3-5 8-8 11.5-6.5 1.4.6 2.6.6 3.5 0C19.5.5 25 3.5 31 9c-4 6-9 10-15 10S5 15 1 9z" fill="#B3263A"/><path d="M3.5 9.4c4 1.3 8.3 1.5 12.5.3 4.2 1.2 8.5 1 12.5-.3" stroke="#6E1424" stroke-width="1.4" fill="none" stroke-linecap="round"/><path d="M9 5.5c1.5-.8 3-.9 4-.4" stroke="#fff" stroke-opacity=".6" stroke-width="1.2" fill="none" stroke-linecap="round"/></svg>`,
  hoja: `<svg viewBox="0 0 24 24"><path d="M4 20C4 10 10 4 20 4c0 10-6 16-16 16z" fill="currentColor"/><path d="M4 20c4-5 8-9 12-12" stroke="#fff" stroke-opacity=".5" stroke-width="1.2" fill="none"/></svg>`,
  gota: `<svg viewBox="0 0 24 24"><path d="M12 2s7 7.5 7 12.5a7 7 0 0 1-14 0C5 9.5 12 2 12 2z" fill="currentColor"/><path d="M9 14a3 3 0 0 0 3 3" stroke="#fff" stroke-opacity=".6" stroke-width="1.5" fill="none" stroke-linecap="round"/></svg>`,
  punto: "",
  petalo: "",
};

const sinMovimiento = () => window.matchMedia("(prefers-reduced-motion: reduce)").matches;

/**
 * Lanza partículas desde un punto de la pantalla.
 * opciones: forma, cantidad, colores, distancia, tam, duracion, angulo (dirección central en grados), apertura, gravedad
 */
function lanzarParticulas(x, y, o = {}) {
  if (sinMovimiento()) return;
  const cfg = { forma: "chispa", cantidad: 10, colores: ["#FFC837"], distancia: 70, tam: 14, duracion: 900, angulo: -90, apertura: 360, gravedad: 0, clase: "", ...o };
  for (let i = 0; i < cfg.cantidad; i++) {
    const p = document.createElement("span");
    const ang = ((cfg.angulo + (Math.random() - 0.5) * cfg.apertura) * Math.PI) / 180;
    const dist = cfg.distancia * (0.55 + Math.random() * 0.6);
    const tam = cfg.tam * (0.6 + Math.random() * 0.7);
    p.className = `particula particula--${cfg.forma} ${cfg.clase}`;
    p.innerHTML = FORMAS[cfg.forma] || "";
    p.style.cssText = `left:${x}px;top:${y}px;--dx:${(Math.cos(ang) * dist).toFixed(1)}px;--dy:${(Math.sin(ang) * dist + cfg.gravedad).toFixed(1)}px;
      --rot:${Math.round((Math.random() - 0.5) * 540)}deg;--tam:${tam.toFixed(1)}px;--dur:${cfg.duracion + Math.random() * 300}ms;
      --color:${cfg.colores[i % cfg.colores.length]};--retraso:${Math.round(Math.random() * 120)}ms`;
    document.body.appendChild(p);
    setTimeout(() => p.remove(), cfg.duracion + 600);
  }
}

/** Onda circular (para gotas, sol y espejo). */
function lanzarOnda(x, y, color = "rgba(255,200,55,.7)", veces = 2) {
  if (sinMovimiento()) return;
  for (let i = 0; i < veces; i++) {
    const o = document.createElement("span");
    o.className = "onda";
    o.style.cssText = `left:${x}px;top:${y}px;--color:${color};animation-delay:${i * 180}ms`;
    document.body.appendChild(o);
    setTimeout(() => o.remove(), 1200 + i * 180);
  }
}

/** Un beso que sale volando desde el labial 💋 */
function lanzarBeso(x, y) {
  if (sinMovimiento()) return;
  const b = document.createElement("span");
  b.className = "particula-beso";
  b.innerHTML = FORMAS.beso;
  b.style.cssText = `left:${x}px;top:${y}px`;
  document.body.appendChild(b);
  setTimeout(() => b.remove(), 1500);
  lanzarParticulas(x, y - 10, { forma: "corazon", cantidad: 5, colores: ["#E05A6B", "#F7A1AB", "#B3263A"], distancia: 60, tam: 11, angulo: -90, apertura: 120, duracion: 1100 });
}

/** Efecto al oprimir cada ícono de categoría. */
const EFECTOS_CATEGORIA = {
  labial: (x, y) => lanzarBeso(x, y - 6),
  ojo: (x, y) => lanzarParticulas(x + 14, y - 12, { forma: "chispa", cantidad: 4, colores: ["#FFFFFF", "#FFE08A"], distancia: 26, tam: 10, angulo: -45, apertura: 90, duracion: 700 }),
  brocha: (x, y) => lanzarParticulas(x + 6, y - 6, { forma: "punto", cantidad: 18, colores: ["#F4A6A0", "#E58A7A", "#F7C6C2", "#FFD6CF"], distancia: 55, tam: 7, angulo: -45, apertura: 130, duracion: 1100, clase: "particula--polvo" }),
  gota: (x, y) => {
    lanzarOnda(x, y, "rgba(141,182,94,.55)", 3);
    lanzarParticulas(x, y, { forma: "gota", cantidad: 7, colores: ["#F4CF6D", "#FFE08A", "#8DB65E"], distancia: 55, tam: 11, angulo: -90, apertura: 160, gravedad: 30, duracion: 900 });
  },
  esmalte: (x, y) => lanzarParticulas(x, y + 6, { forma: "gota", cantidad: 6, colores: ["#B3263A", "#E86A4F", "#C97A82", "#F29F16"], distancia: 48, tam: 10, angulo: 90, apertura: 110, gravedad: 26, duracion: 950 }),
  perfume: (x, y) => lanzarParticulas(x - 6, y - 14, { forma: "punto", cantidad: 22, colores: ["rgba(255,255,255,.95)", "rgba(255,224,138,.9)", "rgba(242,159,22,.6)"], distancia: 70, tam: 6, angulo: -120, apertura: 60, duracion: 1200, clase: "particula--niebla" }),
  pincel: (x, y) => lanzarParticulas(x, y, { forma: "punto", cantidad: 12, colores: ["#D97706", "#C97A82", "#4A732B", "#FFC837"], distancia: 60, tam: 8, duracion: 850 }),
  espejo: (x, y) => {
    lanzarOnda(x, y - 4, "rgba(255,255,255,.9)", 1);
    lanzarParticulas(x, y - 4, { forma: "chispa", cantidad: 8, colores: ["#FFFFFF", "#FFE08A"], distancia: 50, tam: 12, duracion: 800 });
  },
  estrella: (x, y) => lanzarParticulas(x, y, { forma: "chispa", cantidad: 12, colores: ["#FFC837", "#F29F16", "#FFFFFF"], distancia: 75, tam: 13, duracion: 900 }),
  corazon: (x, y) => lanzarParticulas(x, y, { forma: "corazon", cantidad: 8, colores: ["#E05A6B", "#F7A1AB", "#B3263A"], distancia: 70, tam: 13, angulo: -90, apertura: 150, duracion: 1200 }),
  hoja: (x, y) => lanzarParticulas(x, y, { forma: "hoja", cantidad: 7, colores: ["#4A732B", "#8DB65E", "#B9D68F"], distancia: 60, tam: 13, angulo: -90, apertura: 200, gravedad: 50, duracion: 1300, clase: "particula--hoja" }),
  sol: (x, y) => {
    lanzarOnda(x, y, "rgba(255,200,55,.75)", 3);
    lanzarParticulas(x, y, { forma: "chispa", cantidad: 8, colores: ["#FFC837", "#FFFFFF"], distancia: 60, tam: 10, duracion: 800 });
  },
  girasol: (x, y) => lluviaPetalos(x, y),
};

function efectoCategoria(el, x, y) {
  const icono = el.dataset.icono || "estrella";
  const svg = $(".cat-ico", el);
  if (svg) {
    svg.classList.remove("activar");
    void svg.getBoundingClientRect();
    svg.classList.add("activar");
    setTimeout(() => svg.classList.remove("activar"), 1300);
  }
  const r = (svg || el).getBoundingClientRect();
  const cx = x ?? r.left + r.width / 2;
  const cy = y ?? r.top + r.height / 2;
  (EFECTOS_CATEGORIA[icono] || EFECTOS_CATEGORIA.estrella)(r.left + r.width / 2 || cx, r.top + r.height / 2 || cy);
}

/** Activa los efectos en categorías (inicio) y chips (catálogo). En los enlaces espera un instante antes de navegar. */
function activarEfectosCategoria() {
  document.addEventListener("click", (e) => {
    const el = e.target.closest("[data-icono]");
    if (!el || !el.closest(".categorias, .chips")) return;
    efectoCategoria(el, e.clientX, e.clientY);
    if (el.tagName === "A" && !e.metaKey && !e.ctrlKey && !e.shiftKey && e.button === 0 && !sinMovimiento()) {
      e.preventDefault();
      setTimeout(() => (location.href = el.href), 650);
    }
  });
}

/* ---------- Brillo al oprimir un producto ---------- */
function brilloProducto(tarjeta, x, y, colorTono = null) {
  if (!tarjeta) return;
  tarjeta.classList.remove("producto--entrada", "producto--brillo");
  void tarjeta.offsetWidth;
  tarjeta.classList.add("producto--brillo");
  setTimeout(() => tarjeta.classList.remove("producto--brillo"), 1000);
  lanzarParticulas(x, y, { forma: "chispa", cantidad: 9, colores: ["#FFFFFF", "#FFE08A", colorTono || "#FFC837"], distancia: 60, tam: 13, duracion: 750 });
  lanzarOnda(x, y, "rgba(255,236,170,.8)", 1);
}

/* ---------- Fondo que cambia según la sección visible ---------- */
const TEMA_POR_ICONO = { labial: "rosa", esmalte: "rosa", corazon: "rosa", brocha: "durazno", pincel: "durazno", ojo: "moca", espejo: "moca", perfume: "moca", gota: "hoja", hoja: "hoja", sol: "sol", girasol: "sol", estrella: "ambar" };
let observadorFondo = null;
const visiblesFondo = new Map();

function actualizarFondo() {
  let mejor = null;
  let mejorRatio = 0;
  visiblesFondo.forEach((ratio, el) => {
    if (ratio > mejorRatio && el.isConnected && el.offsetParent !== null) {
      mejor = el;
      mejorRatio = ratio;
    }
  });
  const tema = (mejor && mejor.dataset.fondo) || document.body.dataset.fondoBase || "sol";
  if (document.body.dataset.fondo !== tema) document.body.dataset.fondo = tema;
}

/** Movimiento ligero del fondo: sigue un poco al mouse (escritorio) y al scroll. */
function activarParallaxFondo() {
  const fondo = $(".fondo");
  if (!fondo || sinMovimiento()) return;
  let pendiente = false;
  let mx = 0;
  let my = 0;
  const aplicar = () => {
    pendiente = false;
    fondo.style.setProperty("--px", `${(mx * 14).toFixed(1)}px`);
    fondo.style.setProperty("--py", `${(my * 10 - Math.min(scrollY, 3000) * 0.015).toFixed(1)}px`);
  };
  const pedir = () => {
    if (!pendiente) {
      pendiente = true;
      requestAnimationFrame(aplicar);
    }
  };
  if (window.matchMedia("(pointer: fine)").matches) {
    addEventListener("pointermove", (e) => {
      mx = e.clientX / innerWidth - 0.5;
      my = e.clientY / innerHeight - 0.5;
      pedir();
    }, { passive: true });
  }
  addEventListener("scroll", pedir, { passive: true });
  aplicar();
}

function activarFondoDinamico() {
  activarParallaxFondo();
  document.body.dataset.fondo = document.body.dataset.fondoBase || "sol";
  if (!("IntersectionObserver" in window)) return;
  const umbrales = Array.from({ length: 11 }, (_, i) => i / 10);
  observadorFondo = new IntersectionObserver(
    (entradas) => {
      entradas.forEach((en) => visiblesFondo.set(en.target, en.isIntersecting ? en.intersectionRect.height : 0));
      actualizarFondo();
    },
    { rootMargin: "-30% 0px -30% 0px", threshold: umbrales }
  );
  $$("[data-fondo]").forEach((el) => el !== document.body && observadorFondo.observe(el));
}

/* ---------- Ofertas: enlace directo y resaltado al llegar ---------- */
/** URL de la oferta con ?oferta=ID para que la página de destino la muestre y resalte. */
function urlOferta(o) {
  const base = enlaceSeguro(o.enlace || "catalogo.html");
  if (base === "#") return `catalogo.html?oferta=${o.idOferta}`;
  if (/^https?:\/\//i.test(base)) return base;
  const [sinHash, hash] = base.split("#");
  return `${sinHash}${sinHash.includes("?") ? "&" : "?"}oferta=${o.idOferta}${hash ? "#" + hash : ""}`;
}

function esperarElemento(selector, ms = 6000) {
  return new Promise((resolver) => {
    const inicio = Date.now();
    (function revisar() {
      const el = $(selector);
      if (el) return resolver(el);
      if (Date.now() - inicio > ms) return resolver(null);
      setTimeout(revisar, 120);
    })();
  });
}

async function resaltar(el) {
  if (!el) return;
  el.scrollIntoView({ behavior: sinMovimiento() ? "auto" : "smooth", block: "center" });
  await new Promise((r) => setTimeout(r, 650));
  el.classList.remove("producto--entrada");
  el.classList.add("resaltado");
  const r = el.getBoundingClientRect();
  lanzarParticulas(r.left + r.width / 2, r.top + r.height / 3, { forma: "chispa", cantidad: 14, colores: ["#FFFFFF", "#FFE08A", "#FFC837"], distancia: 110, tam: 15, duracion: 1000 });
  setTimeout(() => el.classList.remove("resaltado"), 4200);
}

async function procesarOfertaEnPagina() {
  const params = new URLSearchParams(location.search);
  const idOferta = Number(params.get("oferta"));
  const idProducto = params.get("producto");
  if (!idOferta && !idProducto) return;

  if (idOferta) {
    let oferta = ofertasCache.find((o) => o.idOferta === idOferta);
    if (!oferta) {
      try {
        oferta = (await api("/ofertas")).find((o) => o.idOferta === idOferta);
      } catch {
        oferta = null;
      }
    }
    if (oferta) {
      const vistas = almacen.leer(LS_OFERTAS_VISTAS, []);
      if (!vistas.includes(idOferta)) almacen.guardar(LS_OFERTAS_VISTAS, [...vistas, idOferta]);
      actualizarBadgeNotif();
      const aviso = document.createElement("section");
      aviso.className = "oferta-destacada";
      aviso.setAttribute("role", "status");
      aviso.innerHTML = `${petalosFlotantes(5)}
        <span class="oferta-destacada__icono">${ico("cupon")}</span>
        <div class="oferta-destacada__texto">
          <p class="sobretitulo">Oferta especial para ti</p>
          <h2><span class="texto-luz">${esc(oferta.titulo)}</span></h2>
          <p>${esc(oferta.mensaje)}</p>
        </div>
        <button class="btn-icono" type="button" aria-label="Cerrar oferta">${ico("cerrar")}</button>`;
      $("main.contenedor").prepend(aviso);
      aviso.querySelector("button").addEventListener("click", () => aviso.remove());
      const r = aviso.getBoundingClientRect();
      setTimeout(() => lluviaPetalos(r.left + 40, r.top + 40), 300);
    } else {
      toast("Esta oferta ya terminó, pero mira lo que tenemos para ti.", "", 6000);
    }
  }

  // Lleva la vista al objetivo de la oferta y lo resalta
  if (location.hash === "#kit") return resaltar(await esperarElemento("#kit #btn-agregar-kit").then((b) => b && $("#kit")));
  if (idProducto) return resaltar(await esperarElemento(`#productos .producto[data-producto="${CSS.escape(idProducto)}"]`));
  if (params.get("categoria")) return resaltar(await esperarElemento("#chips-categoria .chip.activo"));
}

/* =====================================================================
   Arranque: utilidades comunes y luego la función de la página
   (cada js/<página>.js se registra con registrarPagina)
   ===================================================================== */
const paginas = {};
function registrarPagina(nombre, init) {
  paginas[nombre] = init;
}

document.addEventListener("DOMContentLoaded", () => {
  pintarChipCliente();
  actualizarBadgeCarrito();
  marcarNavActiva();
  activarModales();
  activarCarritoYCheckout();
  activarInfoProducto();
  cargarNotificaciones();

  activarFondoDinamico();
  activarEfectosCategoria();

  paginas[document.body.dataset.page]?.();
  procesarOfertaEnPagina();

  const aviso = sesion.leer(SS_AVISO, null); // p. ej. "Tu sesión expiró" al venir de otra página
  if (aviso) {
    sesion.borrar(SS_AVISO);
    toast(aviso.mensaje, aviso.tipo);
  }
});
