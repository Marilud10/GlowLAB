/* =====================================================================
   GlowLab · js/admin.js
   Panel del administrador (admin.html): login, resumen, productos, categorías, pedidos, clientes, alertas, banner, ofertas, devoluciones, buzón y archivos.
   Usa las utilidades comunes de js/app.js (se carga antes que este archivo).
   ===================================================================== */
const adminEstado = {
  seccion: "productos",
  estadoAlertas: "pendientes",
  estadoPedidos: "activos",
  estadoDevoluciones: "SOLICITADA",
  estadoBuzon: "NUEVA",
  devoluciones: [],
  inventario: [],
  clientes: [],
  ofertas: [],
  categorias: [],
  marcas: [],
  pedidos: [],
  filtroTexto: "",
  soloBajo: false,
  filtroClientes: "",
};

function mostrarLoginAdmin() {
  $("#admin-app")?.classList.add("oculto");
  $("#admin-login")?.classList.remove("oculto");
  $("#login-usuario")?.focus();
}

function initAdmin() {
  $("#form-login").addEventListener("submit", loginAdmin);
  $("#btn-logout").addEventListener("click", logoutAdmin);
  $("#tabs-admin").addEventListener("click", (e) => {
    const tab = e.target.closest("[data-seccion]");
    if (tab) cambiarSeccion(tab.dataset.seccion);
  });

  // Alertas
  $("#tabs-alertas").addEventListener("click", (e) => {
    const tab = e.target.closest(".tab");
    if (!tab) return;
    adminEstado.estadoAlertas = tab.dataset.estado;
    $$("#tabs-alertas .tab").forEach((t) => t.classList.toggle("activo", t === tab));
    cargarAlertas();
  });
  $("#lista-alertas").addEventListener("click", async (e) => {
    const b = e.target.closest("[data-atender]");
    if (!b) return;
    try {
      await api(`/admin/alertas/${b.dataset.atender}/atender`, { method: "PUT" });
      toast("Alerta marcada como atendida", "ok");
      cargarAlertas();
      cargarResumenAdmin();
    } catch (err) {
      avisarError(err);
    }
  });

  // Devoluciones y buzón
  $("#tabs-devoluciones").addEventListener("click", (e) => {
    const tab = e.target.closest(".tab");
    if (!tab) return;
    adminEstado.estadoDevoluciones = tab.dataset.estado;
    $$("#tabs-devoluciones .tab").forEach((t) => t.classList.toggle("activo", t === tab));
    cargarDevolucionesAdmin();
  });
  $("#lista-devoluciones-admin").addEventListener("click", accionDevolucionAdmin);
  $("#tabs-buzon").addEventListener("click", (e) => {
    const tab = e.target.closest(".tab");
    if (!tab) return;
    adminEstado.estadoBuzon = tab.dataset.estado;
    $$("#tabs-buzon .tab").forEach((t) => t.classList.toggle("activo", t === tab));
    cargarBuzonAdmin();
  });
  $("#lista-buzon-admin").addEventListener("click", accionBuzonAdmin);

  // Pedidos
  $("#tabs-pedidos").addEventListener("click", (e) => {
    const tab = e.target.closest(".tab");
    if (!tab) return;
    adminEstado.estadoPedidos = tab.dataset.estado;
    $$("#tabs-pedidos .tab").forEach((t) => t.classList.toggle("activo", t === tab));
    cargarPedidosAdmin();
  });
  $("#lista-pedidos-admin").addEventListener("click", accionPedidosAdmin);

  // Productos
  $("#inv-buscar").addEventListener("input", (e) => {
    adminEstado.filtroTexto = e.target.value.trim().toLowerCase();
    pintarInventario();
  });
  $("#inv-solo-bajo").addEventListener("change", (e) => {
    adminEstado.soloBajo = e.target.checked;
    pintarInventario();
  });
  $("#tabla-inventario").addEventListener("click", accionInventario);
  $("#btn-nuevo-producto").addEventListener("click", () => abrirFormProducto());
  $("#form-producto").addEventListener("submit", guardarProducto);
  $("#prod-archivo").addEventListener("change", (e) => subirImagenCampo(e.target, "#prod-imagen", actualizarPreviewProducto));
  ["#prod-imagen", "#prod-color", "#prod-tono"].forEach((s) => $(s).addEventListener("input", actualizarPreviewProducto));
  ["#prod-frase", "#prod-categoria", "#prod-exclusivo"].forEach((s) => $(s).addEventListener("input", previewFraseAdmin));
  $("#prod-categoria").addEventListener("change", mostrarCodigoProducto);
  $("#btn-ir-marcas").addEventListener("click", () => {
    cerrarModal("modal-producto");
    cambiarSeccion("categorias");
    setTimeout(() => $("#marca-nombre").focus(), 50);
  });
  $("#btn-quitar-imagen").addEventListener("click", () => {
    $("#prod-imagen").value = "";
    actualizarPreviewProducto();
  });
  $("#btn-prod-visibilidad").addEventListener("click", alternarVisibilidadProducto);
  $("#btn-prod-eliminar-tono").addEventListener("click", eliminarTonoActual);
  $("#btn-prod-eliminar-producto").addEventListener("click", eliminarProductoActual);

  // Clientes
  $("#cli-buscar").addEventListener("input", (e) => {
    adminEstado.filtroClientes = e.target.value.trim().toLowerCase();
    pintarClientes();
  });
  $("#tabla-clientes").addEventListener("click", accionClientes);
  $("#form-cliente").addEventListener("submit", guardarCliente);

  // Categorías
  $("#cat-iconos").innerHTML = ICONOS_ELEGIBLES.map(
    (k, i) => `<label class="selector-iconos__opcion" title="${k}"><input type="radio" name="icono" value="${k}" ${i === 0 ? "checked" : ""} /><span>${ico(k)}</span></label>`
  ).join("");
  $("#form-categoria").addEventListener("submit", guardarCategoria);
  $("#btn-cat-cancelar").addEventListener("click", limpiarFormCategoria);
  $("#lista-categorias-admin").addEventListener("click", accionCategorias);
  ["#cat-nombre", "#cat-prefijo"].forEach((s) => $(s).addEventListener("input", previewPrefijoCategoria));

  // Marcas
  $("#form-marca").addEventListener("submit", guardarMarca);
  $("#btn-marca-cancelar").addEventListener("click", limpiarFormMarca);
  $("#lista-marcas-admin").addEventListener("click", accionMarcas);

  // Banner y ofertas
  $("#form-banner").addEventListener("input", previewBanner);
  $("#form-banner").addEventListener("submit", guardarBanner);
  $("#banner-archivo").addEventListener("change", (e) => subirImagenCampo(e.target, "#banner-imagen", previewBanner));
  $("#btn-banner-sin-imagen").addEventListener("click", () => {
    $("#banner-imagen").value = "";
    previewBanner();
  });
  $("#form-oferta").addEventListener("submit", guardarOferta);
  $("#oferta-destino").addEventListener("change", mostrarCampoDestino);
  mostrarCampoDestino();
  $("#btn-oferta-cancelar").addEventListener("click", limpiarFormOferta);
  $("#lista-ofertas-admin").addEventListener("click", accionOfertas);

  // Archivos y cuenta
  $("#btn-importar-archivo").addEventListener("click", () => importarTxt(true));
  $("#btn-importar-inicial").addEventListener("click", () => importarTxt(false));
  $$("[data-exportar]").forEach((b) =>
    b.addEventListener("click", async () => {
      try {
        const nombre = await descargarTxt(`/admin/exportar/${b.dataset.exportar}`);
        mostrarResultadoTxt(`Archivo generado y descargado: <strong>${esc(nombre)}</strong> (también quedó en la carpeta <em>glowlab-reportes</em> de tu usuario).`);
      } catch (err) {
        mostrarErrorTxt(err);
      }
    })
  );
  $("#form-comprobante").addEventListener("submit", async (e) => {
    e.preventDefault();
    const id = $("#comprobante-id").value.trim();
    if (!id) return toast("Escribe el número de venta.", "error");
    try {
      const nombre = await descargarTxt(`/ventas/${encodeURIComponent(id)}/comprobante`);
      mostrarResultadoTxt(`Comprobante descargado: <strong>${esc(nombre)}</strong>`);
    } catch (err) {
      mostrarErrorTxt(err);
    }
  });
  $("#form-password").addEventListener("submit", cambiarPassword);

  if (tokenAdmin()) entrarPanel();
  else mostrarLoginAdmin();
}

async function loginAdmin(e) {
  e.preventDefault();
  const error = $("#login-error");
  error.textContent = "";
  const boton = $("#form-login button[type=submit]");
  boton.disabled = true;
  try {
    const r = await api("/admin/login", {
      method: "POST",
      body: JSON.stringify({ usuario: $("#login-usuario").value.trim(), password: $("#login-password").value }),
    });
    sesion.guardar(SS_ADMIN, { token: r.accessToken, nombre: r.nombre, usuario: r.usuario });
    $("#login-password").value = "";
    entrarPanel();
    toast(`Bienvenida, ${r.nombre}`, "ok");
  } catch (err) {
    // 401: usuario o contraseña incorrectos (sin decir cuál) · 400: campo faltante
    error.textContent = err.message;
    avisarError(err);
  } finally {
    boton.disabled = false;
  }
}

async function logoutAdmin() {
  try {
    await api("/admin/logout", { method: "POST" });
  } catch {
    /* igual cerramos */
  }
  sesion.borrar(SS_ADMIN); // el servidor no guarda sesiones: basta con descartar el token
  mostrarLoginAdmin();
  toast("Cerraste la sesión de administrador.", "ok");
}

function entrarPanel() {
  $("#admin-nombre").textContent = sesion.leer(SS_ADMIN, {}).nombre || "Admin";
  $("#admin-login").classList.add("oculto");
  $("#admin-app").classList.remove("oculto");
  cargarResumenAdmin();
  cargarSugerenciasFormulario();
  cambiarSeccion(adminEstado.seccion);
}

function cambiarSeccion(seccion) {
  adminEstado.seccion = seccion;
  $$("#tabs-admin [data-seccion]").forEach((t) => {
    t.classList.toggle("activo", t.dataset.seccion === seccion);
    t.setAttribute("aria-selected", t.dataset.seccion === seccion);
  });
  $$(".admin-seccion").forEach((s) => s.classList.toggle("oculto", s.dataset.seccion !== seccion));
  const cargas = {
    productos: cargarInventario,
    pedidos: cargarPedidosAdmin,
    clientes: cargarClientes,
    categorias: () => (cargarCategoriasAdmin(), cargarMarcasAdmin()),
    alertas: () => (cargarAlertas(), cargarCorreosAdmin()),
    banner: cargarBannerAdmin,
    devoluciones: cargarDevolucionesAdmin,
    buzon: cargarBuzonAdmin,
  };
  cargas[seccion]?.();
}

async function cargarResumenAdmin() {
  try {
    const r = await api("/admin/resumen");
    const tiles = [
      { valor: r.pedidosActivos, etiqueta: "Pedidos por gestionar", icono: "camion", clase: "stat--destacado" },
      { valor: r.alertasPendientes, etiqueta: "Alertas sin atender", icono: "alerta", clase: r.alertasPendientes > 0 ? "stat--alerta pulso" : "" },
      { valor: r.devolucionesPendientes || 0, etiqueta: "Devoluciones por revisar", icono: "devolver", clase: r.devolucionesPendientes > 0 ? "stat--alerta" : "" },
      { valor: r.sugerenciasNuevas || 0, etiqueta: "Mensajes nuevos en el buzón", icono: "chat", clase: r.sugerenciasNuevas > 0 ? "stat--destacado" : "" },
      { valor: r.variantesStockBajo, etiqueta: "Tonos con stock bajo", icono: "paquete" },
      { valor: r.totalVariantes, etiqueta: "Tonos en inventario", icono: "catalogo" },
      { valor: r.cantidadVentas, etiqueta: "Ventas registradas", icono: "bolsa" },
      { valor: pesos(r.totalVendido), etiqueta: "Total vendido", icono: "grafico" },
      { valor: pesos(r.ticketPromedio), etiqueta: "Ticket promedio", icono: "cupon" },
      { valor: pesos(r.valorInventario), etiqueta: "Valor del inventario", icono: "billete" },
    ];
    $("#stats").innerHTML = tiles
      .map((t) => `<div class="stat ${t.clase || ""}"><span class="stat__icono">${ico(t.icono)}</span><p class="stat__valor">${t.valor}</p><p class="stat__etiqueta">${t.etiqueta}</p></div>`)
      .join("");
    const contadores = {
      ".js-contador-alertas": r.alertasPendientes,
      ".js-contador-pedidos": r.pedidosActivos,
      ".js-contador-devoluciones": r.devolucionesPendientes,
      ".js-contador-buzon": r.sugerenciasNuevas,
    };
    Object.entries(contadores).forEach(([sel, n]) =>
      $$(sel).forEach((el) => {
        el.textContent = n;
        el.classList.toggle("oculto", !n);
      })
    );
  } catch (e) {
    const tarjeta = document.createElement("div");
    tarjeta.className = "tarjeta columna-completa";
    pintarError(tarjeta, e);
    $("#stats").replaceChildren(tarjeta);
  }
}

/* ---------- Pedidos ---------- */
const SIGUIENTES = { RECIBIDO: ["PREPARANDO", "CANCELADO"], PREPARANDO: ["ENVIADO", "CANCELADO"], ENVIADO: ["ENTREGADO"] };

function textoAccionPedido(estado, p) {
  if (estado === "PREPARANDO") return `${ico("regalo")} Preparar`;
  if (estado === "ENVIADO") return p.tipoEntrega === "RECOGER" ? `${ico("tienda")} Listo para recoger` : `${ico("camion")} Enviar`;
  if (estado === "ENTREGADO") return `${ico("check")} Entregado`;
  return `${ico("cerrar")} Cancelar`;
}

async function cargarPedidosAdmin() {
  const caja = $("#lista-pedidos-admin");
  caja.innerHTML = `<div class="cargando alto-min-90"></div>`;
  try {
    adminEstado.pedidos = await api(`/admin/pedidos?estado=${encodeURIComponent(adminEstado.estadoPedidos)}`);
    caja.innerHTML = adminEstado.pedidos.length
      ? adminEstado.pedidos
          .map(
            (p) => `
        <div class="pedido-admin" data-pedido="${p.idPedido}">
          <div class="pedido-admin__cabecera">
            <div>
              <p class="pedido__codigo">${esc(p.codigoSeguimiento)} ${pillEstado(p)}</p>
              <p class="texto-peq texto-sec">Venta #${p.idVenta} · ${fechaCorta(p.fechaPedido)} · ${p.invitado
                ? `${esc(p.nombreContacto || "Invitada")} <span class="badge badge--invitado">sin cuenta</span>`
                : `${esc(p.nombreCliente)} (${esc(p.codigoCliente)})`}${p.emailContacto ? ` · ${ico("correo")} ${esc(p.emailContacto)}` : ""}</p>
            </div>
            <p class="pedido-admin__total">${pesos(p.total)}<small>${p.cantidadArticulos} art.</small></p>
          </div>
          <div class="pedido-admin__datos">
            <span>${p.tipoEntrega === "RECOGER" ? `${ico("tienda")} Recoger en tienda` : `${ico("pin")} ${esc(p.direccion)}, ${esc(p.ciudad)}`}</span>
            <span>${ico("telefono")} ${esc(p.telefono || "—")}</span>
            <span>${ico(iconoPago(p.metodoPago))} ${esc(p.detallePago)} · <b class="pago-${esc(p.estadoPago.toLowerCase())}">${esc(p.estadoPago.toLowerCase())}</b></span>
            ${p.notas ? `<span>${ico("editar")} ${esc(p.notas)}</span>` : ""}
          </div>
          <div class="acciones">
            ${(SIGUIENTES[p.estado] || [])
              .map((s) => `<button class="btn ${s === "CANCELADO" ? "btn--texto btn--texto-peligro" : "btn--primario"} btn--peq" data-estado-nuevo="${s}">${textoAccionPedido(s, p)}</button>`)
              .join("")}
            <button class="btn btn--borde btn--peq" data-ver-pedido>${ico("ver")} Detalle</button>
          </div>
          <div class="pedido-admin__detalle oculto"></div>
        </div>`
          )
          .join("")
      : `<div class="vacio">${girasolSVG("vacio__girasol")}<p class="texto-peq">No hay pedidos en esta vista.</p></div>`;
  } catch (e) {
    pintarError(caja, e);
  }
}

async function accionPedidosAdmin(e) {
  const tarjeta = e.target.closest("[data-pedido]");
  if (!tarjeta) return;
  const id = tarjeta.dataset.pedido;
  const ver = e.target.closest("[data-ver-pedido]");
  const cambio = e.target.closest("[data-estado-nuevo]");
  if (ver) {
    const caja = $(".pedido-admin__detalle", tarjeta);
    if (!caja.classList.contains("oculto")) return caja.classList.add("oculto");
    try {
      const p = await api(`/admin/pedidos/${id}`);
      caja.innerHTML = `${htmlTimeline(p)}<ul class="pedido__items">${p.items
        .map((it) => `<li>${miniaturaVariante({ imagenUrl: it.imagen_url, codigoHex: it.codigo_hex }, "miniatura--peq")}<span>${esc(it.producto)} · ${esc(it.tono)} × ${it.cantidad}</span><strong>${pesos(it.subtotal)}</strong></li>`)
        .join("")}</ul>${htmlHistorial(p)}`;
      caja.classList.remove("oculto");
    } catch (err) {
      avisarError(err);
    }
  }
  if (cambio) {
    const estado = cambio.dataset.estadoNuevo;
    if (estado === "CANCELADO" && !(await confirmar("¿Cancelar este pedido?", "Se devolverá el stock, se descontarán los puntos ganados y, si estaba pagado, se marcará como reembolsado.", "Sí, cancelar pedido")))
      return;
    try {
      const p = await api(`/admin/pedidos/${id}/estado`, { method: "PUT", body: JSON.stringify({ estado }) });
      toast(`${p.codigoSeguimiento}: ${etiquetaEstado(p)}`, "ok");
      cargarPedidosAdmin();
      cargarResumenAdmin();
    } catch (err) {
      avisarError(err);
    }
  }
}

/* ---------- Categorías ---------- */
async function cargarCategoriasAdmin() {
  try {
    adminEstado.categorias = await api("/categorias");
    $("#lista-categorias-admin").innerHTML = adminEstado.categorias
      .map(
        (c) => `<div class="categoria categoria--admin">
          <span class="categoria__icono">${ico(c.icono)}</span>
          <span class="categoria__nombre">${esc(c.nombre)}</span>
          <span class="texto-peq texto-sec">${c.totalProductos} producto(s)</span>
          ${c.prefijo ? `<span class="categoria__codigo" title="Código de sus productos">GL-${esc(c.prefijo)}-01…</span>` : ""}
          <div class="acciones acciones--centro">
            <button class="btn-icono btn-icono--peq" data-editar-cat="${c.idCategoria}" aria-label="Editar ${esc(c.nombre)}">${ico("editar")}</button>
            <button class="btn-icono btn-icono--peq btn-icono--peligro" data-eliminar-cat="${c.idCategoria}" aria-label="Eliminar ${esc(c.nombre)}">${ico("papelera")}</button>
          </div></div>`
      )
      .join("");
  } catch (e) {
    pintarError($("#lista-categorias-admin"), e);
  }
}

function limpiarFormCategoria() {
  const f = $("#form-categoria");
  f.reset();
  f.dataset.id = "";
  $("#cat-titulo-form").textContent = "Nueva categoría";
  $("#btn-cat-cancelar").classList.add("oculto");
  $("#cat-error").textContent = "";
  previewPrefijoCategoria();
}

/** Letras del código como las calcula el backend: "Uñas" → UNA (sin tildes ni ñ, 3 primeras letras). */
function letrasCodigo(nombre) {
  const letras = (nombre || "").normalize("NFD").replace(/\p{M}/gu, "").toUpperCase().replace(/[^A-Z]/g, "");
  return letras.length < 2 ? "" : letras.slice(0, 3);
}

function previewPrefijoCategoria() {
  const f = $("#form-categoria");
  const escrito = f.prefijo.value.trim().toUpperCase();
  const prefijo = escrito || letrasCodigo(f.nombre.value) || "UNA";
  $("#cat-prefijo-vista").textContent = f.dataset.id
    ? `Los productos nuevos de esta categoría recibirán GL-${prefijo}-…  (los que ya existen conservan su código).`
    : `Los productos de esta categoría recibirán su código solo: GL-${prefijo}-01, GL-${prefijo}-02…`;
}

async function guardarCategoria(e) {
  e.preventDefault();
  const f = e.target;
  const datos = {
    nombre: f.nombre.value.trim(),
    icono: (f.querySelector('input[name="icono"]:checked') || {}).value,
    prefijo: f.prefijo.value.trim().toUpperCase() || null,
  };
  try {
    await api(f.dataset.id ? `/admin/categorias/${f.dataset.id}` : "/admin/categorias", { method: f.dataset.id ? "PUT" : "POST", body: JSON.stringify(datos) });
    toast(f.dataset.id ? "Categoría actualizada" : `Categoría ${datos.nombre} creada`, "ok");
    limpiarFormCategoria();
    cargarCategoriasAdmin();
    cargarSugerenciasFormulario();
  } catch (err) {
    $("#cat-error").textContent = err.message;
    avisarError(err);
  }
}

async function accionCategorias(e) {
  const editar = e.target.closest("[data-editar-cat]");
  const eliminar = e.target.closest("[data-eliminar-cat]");
  const buscar = (id) => adminEstado.categorias.find((c) => c.idCategoria === Number(id));
  if (editar) {
    const c = buscar(editar.dataset.editarCat);
    const f = $("#form-categoria");
    f.dataset.id = c.idCategoria;
    f.nombre.value = c.nombre;
    f.prefijo.value = c.prefijo || "";
    const radio = f.querySelector(`input[name="icono"][value="${c.icono}"]`);
    if (radio) radio.checked = true;
    $("#cat-titulo-form").textContent = `Editar ${c.nombre}`;
    $("#btn-cat-cancelar").classList.remove("oculto");
    previewPrefijoCategoria();
    f.nombre.focus();
  }
  if (eliminar) {
    const c = buscar(eliminar.dataset.eliminarCat);
    if (!(await confirmar(`¿Eliminar la categoría ${c.nombre}?`, "Solo se puede eliminar si no tiene productos.", "Sí, eliminar"))) return;
    try {
      await api(`/admin/categorias/${c.idCategoria}`, { method: "DELETE" });
      toast("Categoría eliminada", "ok");
      cargarCategoriasAdmin();
      cargarSugerenciasFormulario();
    } catch (err) {
      toast(err.message, "error", 8000);
    }
  }
}

/* ---------- Marcas ---------- */
async function cargarMarcasAdmin() {
  try {
    adminEstado.marcas = await api("/admin/marcas");
    $("#lista-marcas-admin").innerHTML = adminEstado.marcas.length
      ? adminEstado.marcas
          .map(
            (m) => `<div class="marca-admin">
          <span class="marca-admin__nombre">${esc(m.nombre)}</span>
          <span class="texto-peq texto-sec">${m.totalProductos} producto(s)</span>
          <button class="btn-icono btn-icono--peq" data-editar-marca="${m.idMarca}" aria-label="Editar ${esc(m.nombre)}">${ico("editar")}</button>
          <button class="btn-icono btn-icono--peq btn-icono--peligro" data-eliminar-marca="${m.idMarca}" aria-label="Eliminar ${esc(m.nombre)}">${ico("papelera")}</button>
        </div>`
          )
          .join("")
      : `<p class="texto-sec">Aún no hay marcas. Crea la primera con el formulario.</p>`;
  } catch (e) {
    pintarError($("#lista-marcas-admin"), e);
  }
}

function limpiarFormMarca() {
  const f = $("#form-marca");
  f.reset();
  f.dataset.id = "";
  $("#marca-titulo-form").textContent = "Nueva marca";
  $("#btn-marca-cancelar").classList.add("oculto");
  $("#marca-error").textContent = "";
}

async function guardarMarca(e) {
  e.preventDefault();
  const f = e.target;
  const datos = { nombre: f.nombre.value.trim() };
  const editar = !!f.dataset.id;
  try {
    await api(editar ? `/admin/marcas/${f.dataset.id}` : "/admin/marcas", { method: editar ? "PUT" : "POST", body: JSON.stringify(datos) });
    toast(editar ? "Marca actualizada" : `Marca ${datos.nombre} creada`, "ok");
    limpiarFormMarca();
    cargarMarcasAdmin();
    cargarSugerenciasFormulario();
    if (editar) cargarInventario();
  } catch (err) {
    $("#marca-error").textContent = err.message;
    avisarError(err);
  }
}

async function accionMarcas(e) {
  const editar = e.target.closest("[data-editar-marca]");
  const eliminar = e.target.closest("[data-eliminar-marca]");
  const buscar = (id) => adminEstado.marcas.find((m) => m.idMarca === Number(id));
  if (editar) {
    const m = buscar(editar.dataset.editarMarca);
    const f = $("#form-marca");
    f.dataset.id = m.idMarca;
    f.nombre.value = m.nombre;
    $("#marca-titulo-form").textContent = `Editar ${m.nombre}`;
    $("#btn-marca-cancelar").classList.remove("oculto");
    $("#marca-error").textContent = "";
    f.nombre.focus();
  }
  if (eliminar) {
    const m = buscar(eliminar.dataset.eliminarMarca);
    if (!(await confirmar(`¿Eliminar la marca ${m.nombre}?`, "Solo se puede eliminar si no tiene productos.", "Sí, eliminar"))) return;
    try {
      await api(`/admin/marcas/${m.idMarca}`, { method: "DELETE" });
      toast("Marca eliminada", "ok");
      cargarMarcasAdmin();
      cargarSugerenciasFormulario();
    } catch (err) {
      toast(err.message, "error", 8000);
    }
  }
}

/* ---------- Alertas ---------- */
async function cargarAlertas() {
  const caja = $("#lista-alertas");
  caja.innerHTML = `<div class="cargando alto-min-70"></div>`;
  try {
    const alertas = await api(`/admin/alertas?estado=${adminEstado.estadoAlertas}`);
    caja.innerHTML = alertas.length
      ? alertas
          .map(
            (a) => `
        <div class="alerta-item ${a.atendida ? "atendida" : ""}">
          <span class="alerta-item__icono">${ico(a.atendida ? "check" : "alerta")}</span>
          <div class="alerta-item__info">
            <p class="alerta-item__msg">${esc(a.mensaje)}</p>
            <p class="texto-peq texto-sec">${esc(a.producto)} · stock ${a.stockActual} / mín ${a.stockMinimo} · ${fechaCorta(a.fechaAlerta)}</p>
          </div>
          ${a.atendida ? `<span class="badge badge--ok">Atendida</span>` : `<button class="btn btn--hoja btn--peq" data-atender="${a.idAlerta}">${ico("check")} Atender</button>`}
        </div>`
          )
          .join("")
      : `<div class="vacio">${girasolSVG("vacio__girasol")}<p class="texto-peq">No hay alertas en esta vista.</p></div>`;
  } catch (e) {
    pintarError(caja, e);
  }
}

/* ---------- Productos ---------- */
async function cargarInventario() {
  try {
    adminEstado.inventario = await api("/admin/inventario");
    pintarInventario();
  } catch (e) {
    pintarError($("#tabla-inventario tbody"), e, 9);
  }
}

function pintarInventario() {
  const t = adminEstado.filtroTexto;
  const filas = adminEstado.inventario
    .filter((v) => !adminEstado.soloBajo || v.stockActual <= v.stockMinimo)
    .filter((v) => !t || `${v.codigoSku} ${v.producto} ${v.tono} ${v.marca}`.toLowerCase().includes(t));
  $("#inv-contador").textContent = `${filas.length} de ${adminEstado.inventario.length}`;
  $("#tabla-inventario tbody").innerHTML = filas.length
    ? filas
        .map(
          (v) => `
      <tr class="${v.stockActual <= v.stockMinimo ? "bajo" : ""} ${v.activo ? "" : "inactivo"}">
        <td>${miniaturaVariante(v, "miniatura--tabla")}</td>
        <td><strong>${esc(v.codigoSku)}</strong>${v.activo ? "" : '<br><span class="badge badge--agotado">Oculto</span>'}</td>
        <td>${esc(v.producto)}<br><span class="texto-peq texto-sec">${esc(v.marca)} · ${esc(v.categoria)}</span></td>
        <td>${esc(v.tono)}<br><span class="texto-peq texto-sec">${esc(v.acabado)}</span></td>
        <td>${pesos(v.precio)}</td>
        <td>${estadoStockBadge(v)}<br><span class="texto-peq">${v.stockActual} / mín ${v.stockMinimo}</span></td>
        <td>${esc(v.fechaVencimiento)}</td>
        <td><div class="reponer">
          <input class="input" type="number" min="1" value="10" aria-label="Cantidad a reponer" data-cant="${v.idVariante}" />
          <button class="btn btn--girasol btn--peq" data-reponer="${v.idVariante}">${ico("mas")} Stock</button></div></td>
        <td><div class="acciones acciones--tabla">
          <button class="btn btn--borde btn--peq" data-editar="${v.idVariante}">${ico("editar")} Editar</button>
          <button class="btn btn--borde btn--peq" data-tono="${v.idVariante}" title="Agregar otro tono a este producto">${ico("mas")} Tono</button>
          <button class="btn-icono btn-icono--peq btn-icono--peligro" data-eliminar="${v.idVariante}" aria-label="Eliminar tono ${esc(v.tono)}" title="Eliminar tono">${ico("papelera")}</button>
        </div></td>
      </tr>`
        )
        .join("")
    : `<tr><td colspan="9" class="texto-sec">Sin resultados.</td></tr>`;
}

async function accionInventario(e) {
  const reponer = e.target.closest("[data-reponer]");
  const editar = e.target.closest("[data-editar]");
  const tono = e.target.closest("[data-tono]");
  const eliminar = e.target.closest("[data-eliminar]");
  const buscar = (id) => adminEstado.inventario.find((x) => x.idVariante === Number(id));
  if (reponer) {
    const id = reponer.dataset.reponer;
    const cantidad = Number($(`[data-cant="${id}"]`).value);
    if (!cantidad || cantidad <= 0) return toast("La cantidad debe ser mayor que 0.", "error");
    try {
      const v = await api(`/admin/variantes/${id}/reponer`, { method: "PUT", body: JSON.stringify({ cantidad }) });
      toast(`${v.codigoSku}: stock ahora ${v.stockActual}`, "ok");
      cargarInventario();
      cargarResumenAdmin();
    } catch (err) {
      avisarError(err);
    }
  }
  if (editar) abrirFormProducto(buscar(editar.dataset.editar), "editar");
  if (tono) abrirFormProducto(buscar(tono.dataset.tono), "tono");
  if (eliminar) {
    const v = buscar(eliminar.dataset.eliminar);
    if (v && (await confirmar(`¿Eliminar el tono ${v.tono}?`, `${v.producto} · ${v.codigoSku}. Si ya tiene ventas no se podrá borrar.`, "Sí, eliminar"))) {
      try {
        const r = await api(`/admin/variantes/${v.idVariante}`, { method: "DELETE" });
        toast(r.mensaje, "ok");
        cargarInventario();
        cargarResumenAdmin();
      } catch (err) {
        toast(err.message, "error", 9000);
      }
    }
  }
}

/** modo: "nuevo" | "editar" | "tono" (nuevo tono para un producto existente) */
function abrirFormProducto(v = null, modo = "nuevo") {
  const f = $("#form-producto");
  f.reset();
  f.dataset.modo = modo;
  f.dataset.id = v && modo === "editar" ? v.idVariante : "";
  f.dataset.producto = v ? v.idProducto : "";
  $("#prod-error").textContent = "";
  $("#prod-archivo").value = "";
  $("#prod-titulo").textContent = { nuevo: "Nuevo producto", editar: "Editar producto y tono", tono: "Agregar tono" }[modo];
  $("#prod-subtitulo").textContent = v ? `${v.producto} · ${v.marca}` : "Si el producto no existe, se crea solo. El código se genera con la categoría.";
  f.marca.value = v ? v.marca : "";
  f.categoria.value = v ? v.categoria : f.categoria.options[0]?.value || "";
  f.producto.value = v ? v.producto : "";
  f.descripcion.value = v ? v.descripcion || "" : "";
  $("#prod-sku").value = modo === "editar" ? v.codigoSku : "";
  f.tono.value = modo === "editar" ? v.tono : "";
  f.codigoHex.value = modo === "editar" ? hexSeguro(v.codigoHex) : "#D97B93";
  f.imagenUrl.value = modo === "editar" ? v.imagenUrl || "" : "";
  f.acabado.value = v ? v.acabado : "";
  f.precio.value = v ? v.precio : "";
  f.stockActual.value = modo === "editar" ? v.stockActual : 10;
  f.stockMinimo.value = v ? v.stockMinimo : 5;
  f.fechaVencimiento.value = modo === "editar" ? v.fechaVencimiento : "";
  f.frase.value = v ? v.frase || "" : "";
  f.beneficios.value = v ? v.beneficios || "" : "";
  f.modoUso.value = v ? v.modoUso || "" : "";
  f.exclusivo.checked = !!(v && v.exclusivo);
  previewFraseAdmin();
  $("#prod-zona-peligro").classList.toggle("oculto", modo !== "editar");
  if (modo === "editar") {
    $("#btn-prod-visibilidad").innerHTML = v.activo ? `${ico("ocultar")} Ocultar de la tienda` : `${ico("ver")} Mostrar en la tienda`;
    $("#btn-prod-visibilidad").dataset.activo = v.activo;
  }
  actualizarPreviewProducto();
  abrirModal("modal-producto");
  mostrarCodigoProducto();
  setTimeout(() => (modo === "tono" ? f.tono : f.marca).focus(), 50);
}

/**
 * Muestra el código que recibirá el tono. Al crear es una vista previa (el número definitivo lo asigna
 * la base de datos al guardar); al editar es el código real y no cambia.
 */
async function mostrarCodigoProducto() {
  const f = $("#form-producto");
  const campo = $("#prod-sku");
  if (f.dataset.modo === "editar") {
    $("#prod-sku-ayuda").textContent = "(no cambia)";
    return;
  }
  $("#prod-sku-ayuda").textContent = "(automático)";
  const categoria = f.categoria.value;
  campo.value = "";
  if (!categoria) return;
  try {
    const r = await api(`/admin/categorias/siguiente-codigo?categoria=${encodeURIComponent(categoria)}`);
    if (f.categoria.value === categoria && f.dataset.modo !== "editar") campo.value = r.codigo;
  } catch {
    campo.placeholder = "Se genera al guardar";
  }
}

function actualizarPreviewProducto() {
  const img = imgUrl($("#prod-imagen").value.trim());
  const caja = $("#prod-preview");
  caja.style.setProperty("--tono", hexSeguro($("#prod-color").value));
  caja.innerHTML = `<span class="producto__semillas"></span>${girasolSVG("producto__girasol")}<span class="producto__gota"></span>
    ${img ? `<img class="producto__img" src="${esc(img)}" alt="Vista previa" data-si-falla="quitar" />` : ""}
    <span class="producto__tono-flotante">${esc($("#prod-tono").value || "Tono")}</span>`;
  $("#btn-quitar-imagen").classList.toggle("oculto", !img);
}

async function subirImagenCampo(input, selectorCampo, alTerminar) {
  const archivo = input.files[0];
  if (!archivo) return;
  if (!/^image\/(jpeg|png|webp|gif)$/.test(archivo.type)) {
    input.value = "";
    return toast("Usa una imagen JPG, PNG, WEBP o GIF.", "error");
  }
  if (archivo.size > 3 * 1024 * 1024) {
    input.value = "";
    return toast("La imagen pesa más de 3 MB.", "error");
  }
  const datos = new FormData();
  datos.append("imagen", archivo);
  try {
    const r = await api("/admin/imagenes", { method: "POST", body: datos });
    $(selectorCampo).value = r.url;
    alTerminar?.();
    toast("Imagen lista", "ok");
  } catch (err) {
    avisarError(err);
  }
}

async function guardarProducto(e) {
  e.preventDefault();
  const f = e.target;
  const datos = Object.fromEntries(new FormData(f).entries());
  ["precio", "stockActual", "stockMinimo"].forEach((k) => (datos[k] = datos[k] === "" ? null : Number(datos[k])));
  datos.exclusivo = f.exclusivo.checked;
  const editar = f.dataset.modo === "editar";
  try {
    const v = await api(editar ? `/admin/variantes/${f.dataset.id}` : "/admin/variantes", { method: editar ? "PUT" : "POST", body: JSON.stringify(datos) });
    cerrarModal("modal-producto");
    toast(editar ? `${v.codigoSku} actualizado` : `${v.codigoSku} creado (${v.producto} · ${v.tono})`, "ok");
    cargarInventario();
    cargarResumenAdmin();
    cargarSugerenciasFormulario();
  } catch (err) {
    $("#prod-error").textContent = err.message;
    avisarError(err);
  }
}

/** Vista previa del banner del producto tal como lo verá la clienta. */
function previewFraseAdmin() {
  const f = $("#form-producto");
  const v = { frase: f.frase.value.trim(), categoria: f.categoria.value };
  $("#prod-frase-vista").innerHTML = `<span class="texto-peq texto-sec">Así se verá:</span>
    <span class="producto__frase producto__frase--vista"><span class="producto__frase-ico">${ico("chispa")}</span>
    <span class="producto__frase-texto">${esc(fraseProducto(v))}</span><span class="producto__frase-mas">Ver más ${ico("flecha")}</span></span>
    ${f.exclusivo.checked ? `<span class="badge-exclusivo badge-exclusivo--estatico">${ico("corona")} Exclusivo</span>` : ""}
    ${v.frase ? "" : `<small class="texto-sec">Sin frase propia se usa la de la categoría.</small>`}`;
}

async function alternarVisibilidadProducto() {
  const f = $("#form-producto");
  const activo = $("#btn-prod-visibilidad").dataset.activo === "true";
  try {
    const r = await api(`/admin/productos/${f.dataset.producto}/visibilidad`, { method: "PUT", body: JSON.stringify({ activo: !activo }) });
    toast(r.mensaje, "ok");
    cerrarModal("modal-producto");
    cargarInventario();
  } catch (err) {
    $("#prod-error").textContent = err.message;
    avisarError(err);
  }
}

async function eliminarTonoActual() {
  const f = $("#form-producto");
  if (!(await confirmar("¿Eliminar este tono?", `Se borrará ${$("#prod-sku").value}. Si ya se vendió no se podrá borrar.`, "Sí, eliminar"))) return;
  try {
    const r = await api(`/admin/variantes/${f.dataset.id}`, { method: "DELETE" });
    toast(r.mensaje, "ok");
    cerrarModal("modal-producto");
    cargarInventario();
    cargarResumenAdmin();
  } catch (err) {
    $("#prod-error").textContent = err.message;
    avisarError(err);
  }
}

async function eliminarProductoActual() {
  const f = $("#form-producto");
  if (!(await confirmar("¿Eliminar el producto completo?", `Se borrará "${f.producto.value}" con todos sus tonos. Si tiene ventas, se ocultará en vez de borrarse.`, "Sí, eliminar producto"))) return;
  try {
    const r = await api(`/admin/productos/${f.dataset.producto}`, { method: "DELETE" });
    toast(r.mensaje, r.eliminado ? "ok" : "", 8000);
    cerrarModal("modal-producto");
    cargarInventario();
    cargarResumenAdmin();
  } catch (err) {
    $("#prod-error").textContent = err.message;
    avisarError(err);
  }
}

async function cargarSugerenciasFormulario() {
  try {
    const f = await api("/filtros");
    const marcaActual = $("#prod-marca").value;
    $("#prod-marca").innerHTML =
      `<option value="" disabled ${marcaActual ? "" : "selected"}>Elige la marca</option>` +
      f.marcas.map((m) => `<option value="${esc(m)}">${esc(m)}</option>`).join("");
    if (marcaActual) $("#prod-marca").value = marcaActual;
    $("#lista-acabados").innerHTML = f.acabados.map((a) => `<option value="${esc(a)}">`).join("");
    $("#prod-categoria").innerHTML = (f.categoriasInfo || []).map((c) => `<option value="${esc(c.nombre)}">${esc(c.nombre)}</option>`).join("");
  } catch {
    /* sin sugerencias */
  }
}

/* ---------- Clientes ---------- */
async function cargarClientes() {
  try {
    adminEstado.clientes = await api("/admin/clientes");
    pintarClientes();
  } catch (e) {
    pintarError($("#tabla-clientes tbody"), e, 8);
  }
}

function pintarClientes() {
  const t = adminEstado.filtroClientes;
  const filas = adminEstado.clientes.filter((c) => !t || `${c.codigoUnico} ${c.nombre} ${c.contacto || ""} ${c.email || ""}`.toLowerCase().includes(t));
  $("#cli-contador").textContent = `${filas.length} de ${adminEstado.clientes.length}`;
  $("#tabla-clientes tbody").innerHTML = filas.length
    ? filas
        .map(
          (c) => `
      <tr>
        <td><div class="celda-cliente">${htmlAvatar(c, "avatar--peq")}<strong>${esc(c.nombre)}</strong></div></td>
        <td>${esc(c.codigoUnico)}</td>
        <td>${c.email ? `${esc(c.email)}<br>` : ""}<small class="texto-sec">${esc(c.contacto || (c.email ? "" : "—"))}</small>
          ${c.tienePassword ? "" : `<br><span class="badge badge--aviso">sin contraseña</span>`}${c.alertasCorreo ? ` <span title="Recibe alertas de exclusivos">${ico("campana")}</span>` : ""}</td>
        <td><span class="badge nivel-${esc(c.nivel)}">${esc(c.nivel)}</span></td>
        <td>${c.puntos}</td>
        <td>${c.cantidadCompras}</td>
        <td>${fechaDia(c.fechaRegistro)}</td>
        <td><div class="acciones acciones--tabla">
          <button class="btn btn--borde btn--peq" data-editar-cliente="${c.idCliente}">${ico("editar")} Editar</button>
          <button class="btn-icono btn-icono--peq btn-icono--peligro" data-eliminar-cliente="${c.idCliente}" aria-label="Eliminar ${esc(c.nombre)}">${ico("papelera")}</button>
        </div></td>
      </tr>`
        )
        .join("")
    : `<tr><td colspan="8" class="texto-sec">Sin resultados.</td></tr>`;
}

async function accionClientes(e) {
  const editar = e.target.closest("[data-editar-cliente]");
  const eliminar = e.target.closest("[data-eliminar-cliente]");
  const buscar = (id) => adminEstado.clientes.find((c) => c.idCliente === Number(id));
  if (editar) {
    const c = buscar(editar.dataset.editarCliente);
    const f = $("#form-cliente");
    f.dataset.id = c.idCliente;
    $("#cli-titulo").textContent = `${c.nombre} · ${c.codigoUnico}`;
    f.nombre.value = c.nombre;
    f.contacto.value = c.contacto || "";
    f.email.value = c.email || "";
    f.nuevaPassword.value = "";
    f.puntos.value = c.puntos;
    $("#cli-error").textContent = "";
    abrirModal("modal-cliente");
  }
  if (eliminar) {
    const c = buscar(eliminar.dataset.eliminarCliente);
    const extra = c.cantidadCompras > 0 ? ` También se borrarán sus ${c.cantidadCompras} compras y pedidos.` : "";
    if (!(await confirmar(`¿Eliminar a ${c.nombre}?`, `Su código ${c.codigoUnico} dejará de funcionar.${extra} No se puede deshacer.`, "Sí, eliminar cliente"))) return;
    try {
      const r = await api(`/admin/clientes/${c.idCliente}`, { method: "DELETE" });
      toast(r.mensaje, "ok");
      cargarClientes();
      cargarResumenAdmin();
    } catch (err) {
      avisarError(err);
    }
  }
}

async function guardarCliente(e) {
  e.preventDefault();
  const f = e.target;
  try {
    const c = await api(`/admin/clientes/${f.dataset.id}`, {
      method: "PUT",
      body: JSON.stringify({
        nombre: f.nombre.value.trim(),
        contacto: f.contacto.value.trim(),
        email: f.email.value.trim(),
        puntos: Number(f.puntos.value),
        nuevaPassword: f.nuevaPassword.value.trim() || null,
      }),
    });
    cerrarModal("modal-cliente");
    toast(`${c.codigoUnico} actualizado · nivel ${c.nivel}`, "ok");
    cargarClientes();
  } catch (err) {
    $("#cli-error").textContent = err.message;
    avisarError(err);
  }
}

/* ---------- Devoluciones (admin) ---------- */
async function cargarDevolucionesAdmin() {
  const caja = $("#lista-devoluciones-admin");
  caja.innerHTML = `<div class="cargando alto-min-90"></div>`;
  try {
    adminEstado.devoluciones = await api(`/admin/devoluciones?estado=${encodeURIComponent(adminEstado.estadoDevoluciones)}`);
    caja.innerHTML = adminEstado.devoluciones.length
      ? adminEstado.devoluciones.map(htmlDevolucionAdmin).join("")
      : `<div class="vacio">${girasolSVG("vacio__girasol")}<p class="texto-peq">No hay devoluciones en esta vista.</p></div>`;
  } catch (e) {
    pintarError(caja, e);
  }
}

function htmlDevolucionAdmin(d) {
  const estado = d.estado.toLowerCase();
  return `
    <div class="pedido-admin devolucion-admin" data-devolucion="${d.idDevolucion}">
      <div class="pedido-admin__cabecera">
        <div>
          <p class="pedido__codigo">Devolución #${d.idDevolucion} · ${esc(d.codigoSeguimiento)}
            <span class="pill pill--dev-${esc(estado)}">${esc(ETIQUETAS_DEVOLUCION[d.estado] || d.estado)}</span></p>
          <p class="texto-peq texto-sec">${fechaCorta(d.fechaSolicitud)} · ${esc(d.nombreCliente)} (${esc(d.codigoCliente)})</p>
        </div>
        <p class="pedido-admin__total">${pesos(d.monto)}<small>reembolso</small></p>
      </div>
      <ul class="pedido__items">${(d.items || [])
        .map((it) => `<li>${miniaturaVariante({ imagenUrl: it.imagen_url, codigoHex: it.codigo_hex }, "miniatura--peq")}<span>${esc(it.producto)} · ${esc(it.tono)} × ${it.cantidad}</span></li>`)
        .join("")}</ul>
      <p class="texto-peq"><strong>${esc(d.motivo)}</strong>${d.comentario ? ` · “${esc(d.comentario)}”` : ""}</p>
      ${d.respuesta ? `<p class="respuesta">${ico("chat")} <span>${esc(d.respuesta)}</span></p>` : ""}
      ${d.reingresado ? `<p class="texto-peq texto-sec">${ico("paquete")} Unidades devueltas al inventario</p>` : ""}
      ${d.estado === "SOLICITADA"
        ? `<div class="form-grid mt-10">
            <input class="input" data-respuesta placeholder="Mensaje para la clienta (obligatorio si rechazas)" maxlength="500" />
            <label class="check"><input type="checkbox" data-reingresar checked /> <span>Devolver las unidades al inventario (si el producto está en buen estado)</span></label>
            <div class="acciones">
              <button class="btn btn--primario btn--peq" data-accion-dev="APROBAR">${ico("check")} Aprobar</button>
              <button class="btn btn--texto btn--texto-peligro btn--peq" data-accion-dev="RECHAZAR">${ico("cerrar")} Rechazar</button>
            </div></div>`
        : d.estado === "APROBADA"
          ? `<div class="acciones mt-10"><button class="btn btn--girasol btn--peq" data-accion-dev="REEMBOLSAR">${ico("billete")} Marcar reembolsada (${pesos(d.monto)})</button></div>`
          : ""}
    </div>`;
}

async function accionDevolucionAdmin(e) {
  const b = e.target.closest("[data-accion-dev]");
  if (!b) return;
  const tarjeta = b.closest("[data-devolucion]");
  const accion = b.dataset.accionDev;
  const respuesta = $("[data-respuesta]", tarjeta)?.value.trim() || "";
  const reingresar = !!$("[data-reingresar]", tarjeta)?.checked;
  if (accion === "RECHAZAR" && !respuesta) return toast("Escribe el motivo del rechazo para la clienta.", "error");
  if (accion === "REEMBOLSAR" && !(await confirmar("¿Marcar como reembolsada?", "Se descontarán los puntos de esas unidades y se avisará a la clienta por correo.", "Sí, reembolsar"))) return;
  b.disabled = true;
  try {
    await api(`/admin/devoluciones/${tarjeta.dataset.devolucion}`, { method: "PUT", body: JSON.stringify({ accion, respuesta, reingresar }) });
    toast({ APROBAR: "Devolución aprobada", RECHAZAR: "Devolución rechazada", REEMBOLSAR: "Reembolso registrado" }[accion], "ok");
    cargarDevolucionesAdmin();
    cargarResumenAdmin();
  } catch (err) {
    avisarError(err);
    b.disabled = false;
  }
}

/* ---------- Buzón de sugerencias (admin) ---------- */
async function cargarBuzonAdmin() {
  const caja = $("#lista-buzon-admin");
  caja.innerHTML = `<div class="cargando alto-min-90"></div>`;
  try {
    const lista = await api(`/admin/sugerencias?estado=${encodeURIComponent(adminEstado.estadoBuzon)}`);
    caja.innerHTML = lista.length
      ? lista
          .map(
            (s) => `
        <div class="pedido-admin mensaje-admin mensaje-admin--${esc(s.tipo.toLowerCase())}" data-sugerencia="${s.idSugerencia}">
          <div class="pedido-admin__cabecera">
            <div>
              <p class="pedido__codigo">${ico({ QUEJA: "alerta", FELICITACION: "corazon", IDEA_PRODUCTO: "chispa" }[s.tipo] || "chat")} ${esc(ETIQUETAS_SUGERENCIA[s.tipo] || s.tipo)}
                <span class="pill pill--buzon-${esc(s.estado.toLowerCase())}">${esc(ETIQUETAS_BUZON[s.estado] || s.estado)}</span>
                ${s.calificacion ? `<span class="mini-estrellas">${"★".repeat(s.calificacion)}${"☆".repeat(5 - s.calificacion)}</span>` : ""}</p>
              <p class="texto-peq texto-sec">${fechaCorta(s.fecha)} · ${esc(s.nombre || "Anónimo")}${s.idCliente ? ` <span class="badge">cliente</span>` : ""}${s.email ? ` · ${esc(s.email)}` : ""}</p>
            </div>
          </div>
          <p>${esc(s.mensaje)}</p>
          ${s.respuesta ? `<p class="respuesta">${ico("chat")} <span><strong>Respuesta:</strong> ${esc(s.respuesta)}</span></p>` : ""}
          ${s.estado === "ARCHIVADA"
            ? `<div class="acciones"><button class="btn btn--texto btn--peq" data-estado-buzon="EN_REVISION">${ico("recarga")} Reabrir</button></div>`
            : `<div class="form-grid mt-8">
                <textarea class="input" rows="2" data-respuesta-buzon maxlength="1000" placeholder="${s.email ? "Escribe la respuesta (se envía por correo)" : "Respuesta (visible para la clienta en su cuenta)"}">${esc(s.respuesta || "")}</textarea>
                <div class="acciones">
                  <button class="btn btn--primario btn--peq" data-estado-buzon="RESPONDIDA">${ico("enviar")} Responder</button>
                  ${s.estado === "NUEVA" ? `<button class="btn btn--borde btn--peq" data-estado-buzon="EN_REVISION">${ico("reloj")} En revisión</button>` : ""}
                  <button class="btn btn--texto btn--peq" data-estado-buzon="ARCHIVADA">${ico("archivo")} Archivar</button>
                </div></div>`}
        </div>`
          )
          .join("")
      : `<div class="vacio">${girasolSVG("vacio__girasol")}<p class="texto-peq">No hay mensajes en esta vista.</p></div>`;
  } catch (e) {
    pintarError(caja, e);
  }
}

async function accionBuzonAdmin(e) {
  const b = e.target.closest("[data-estado-buzon]");
  if (!b) return;
  const tarjeta = b.closest("[data-sugerencia]");
  const estado = b.dataset.estadoBuzon;
  const respuesta = $("[data-respuesta-buzon]", tarjeta)?.value.trim() || "";
  if (estado === "RESPONDIDA" && !respuesta) return toast("Escribe la respuesta.", "error");
  b.disabled = true;
  try {
    await api(`/admin/sugerencias/${tarjeta.dataset.sugerencia}`, { method: "PUT", body: JSON.stringify({ estado, respuesta }) });
    toast(estado === "RESPONDIDA" ? "Respuesta enviada" : "Mensaje actualizado", "ok");
    cargarBuzonAdmin();
    cargarResumenAdmin();
  } catch (err) {
    avisarError(err);
    b.disabled = false;
  }
}

async function cargarCorreosAdmin() {
  const caja = $("#lista-correos-admin");
  try {
    const lista = await api("/admin/correos");
    caja.innerHTML = lista.length
      ? lista
          .map(
            (m) => `<div class="correo-admin">
          <span class="correo__ico">${ico({ ALERTA_EXCLUSIVO: "corona", CONFIRMACION: "bolsa", SEGUIMIENTO: "camion", DEVOLUCION: "devolver", BUZON: "chat", BIENVENIDA: "girasol" }[m.tipo] || "correo")}</span>
          <div><p class="texto-peq"><strong>${esc(m.asunto)}</strong></p>
            <p class="texto-peq texto-sec">${esc(m.cliente || "Invitada")} · ${esc(m.destinatario)} · ${fechaCorta(m.fecha)}</p></div>
          <span class="pill ${m.estado === "ENVIADO" ? "pill--entregado" : "pill--preparando"}">${esc(String(m.estado).toLowerCase())}</span>
        </div>`
          )
          .join("")
      : `<p class="texto-peq texto-sec">Aún no se han enviado correos.</p>`;
  } catch (e) {
    pintarError(caja, e);
  }
}

/* ---------- Banner y ofertas ---------- */
async function cargarBannerAdmin() {
  try {
    const b = await api("/banner");
    const f = $("#form-banner");
    f.etiqueta.value = b.etiqueta || "";
    f.titulo.value = b.titulo || "";
    f.subtitulo.value = b.subtitulo || "";
    f.textoBoton.value = b.textoBoton || "";
    f.enlaceBoton.value = b.enlaceBoton || "";
    f.imagenUrl.value = b.imagenUrl || "";
    f.activo.checked = b.activo !== false;
    previewBanner();
  } catch (e) {
    avisarError(e);
  }
  cargarOfertasAdmin();
}

function datosBanner() {
  const f = $("#form-banner");
  return {
    etiqueta: f.etiqueta.value.trim(),
    titulo: f.titulo.value.trim(),
    subtitulo: f.subtitulo.value.trim(),
    textoBoton: f.textoBoton.value.trim(),
    enlaceBoton: f.enlaceBoton.value.trim(),
    imagenUrl: f.imagenUrl.value.trim(),
    activo: f.activo.checked,
  };
}

function previewBanner() {
  const b = datosBanner();
  const caja = $("#banner-preview");
  caja.className = `banner ${imgUrl(b.imagenUrl) ? "banner--con-imagen" : ""} ${b.activo ? "" : "banner--apagado"}`;
  caja.innerHTML = htmlBanner(b, saludoSegunHora("Camila"));
  $("#btn-banner-sin-imagen").classList.toggle("oculto", !b.imagenUrl);
}

async function guardarBanner(e) {
  e.preventDefault();
  try {
    await api("/admin/banner", { method: "PUT", body: JSON.stringify(datosBanner()) });
    toast("Banner actualizado. Ya se ve en el inicio.", "ok");
  } catch (err) {
    avisarError(err);
  }
}

/** Arma el enlace de la oferta según el destino elegido en el formulario. */
function enlaceDesdeDestino() {
  const destino = $("#oferta-destino").value;
  if (destino === "kit") return "index.html#kit";
  if (destino === "categoria") return `catalogo.html?categoria=${encodeURIComponent($("#oferta-categoria").value)}`;
  if (destino === "producto") return `catalogo.html?producto=${encodeURIComponent($("#oferta-producto").value)}`;
  if (destino === "personalizado") return $("#oferta-enlace").value.trim();
  return "catalogo.html";
}

/** Lee un enlace guardado y devuelve el destino correspondiente. */
function destinoDesdeEnlace(enlace) {
  const e = enlace || "";
  const params = new URLSearchParams((e.split("?")[1] || "").split("#")[0]);
  if (e.includes("#kit")) return { destino: "kit" };
  if (params.get("producto")) return { destino: "producto", valor: params.get("producto") };
  if (params.get("categoria")) return { destino: "categoria", valor: params.get("categoria") };
  if (!e || e === "catalogo.html") return { destino: "catalogo" };
  return { destino: "personalizado", valor: e };
}

function mostrarCampoDestino() {
  const destino = $("#oferta-destino").value;
  $$(".destino-extra").forEach((c) => c.classList.toggle("oculto", c.dataset.destino !== destino));
}

function textoDestino(enlace) {
  const d = destinoDesdeEnlace(enlace);
  if (d.destino === "kit") return "Kit Top Ventas";
  if (d.destino === "categoria") return `Categoría ${d.valor}`;
  if (d.destino === "producto") {
    const prod = adminEstado.inventario.find((v) => String(v.idProducto) === String(d.valor));
    return `Producto ${prod ? prod.producto : "#" + d.valor}`;
  }
  if (d.destino === "catalogo") return "Catálogo";
  return d.valor;
}

async function cargarOpcionesDestino() {
  try {
    const [cats, inventario] = await Promise.all([api("/categorias"), adminEstado.inventario.length ? adminEstado.inventario : api("/admin/inventario")]);
    adminEstado.inventario = inventario;
    const catActual = $("#oferta-categoria").value;
    const prodActual = $("#oferta-producto").value;
    $("#oferta-categoria").innerHTML = cats.map((c) => `<option value="${esc(c.nombre)}">${esc(c.nombre)}</option>`).join("");
    const productos = [...new Map(inventario.filter((v) => v.activo).map((v) => [v.idProducto, v])).values()];
    $("#oferta-producto").innerHTML = productos.map((v) => `<option value="${v.idProducto}">${esc(v.producto)} · ${esc(v.marca)}</option>`).join("");
    if (catActual) $("#oferta-categoria").value = catActual;
    if (prodActual) $("#oferta-producto").value = prodActual;
  } catch {
    /* sin opciones */
  }
}

async function cargarOfertasAdmin() {
  await cargarOpcionesDestino();
  try {
    adminEstado.ofertas = await api("/admin/ofertas");
    $("#lista-ofertas-admin").innerHTML = adminEstado.ofertas.length
      ? adminEstado.ofertas
          .map(
            (o) => `
        <div class="alerta-item alerta-item--oferta ${o.activa ? "" : "atendida"}">
          <span class="alerta-item__icono">${ico("cupon")}</span>
          <div class="alerta-item__info">
            <p class="alerta-item__msg">${esc(o.titulo)} ${o.activa ? '<span class="badge badge--ok">Activa</span>' : '<span class="badge badge--agotado">Pausada</span>'}</p>
            <p class="texto-peq texto-sec">${esc(o.mensaje)}</p>
            <p class="texto-peq texto-sec">${ico("flecha")} Lleva a: <strong>${esc(textoDestino(o.enlace))}</strong> · ${fechaCorta(o.fechaCreacion)}</p>
          </div>
          <div class="acciones acciones--tabla">
            <button class="btn-icono btn-icono--peq" data-editar-oferta="${o.idOferta}" aria-label="Editar oferta">${ico("editar")}</button>
            <button class="btn-icono btn-icono--peq" data-alternar-oferta="${o.idOferta}" aria-label="${o.activa ? "Pausar" : "Activar"} oferta" title="${o.activa ? "Pausar" : "Activar"}">${ico(o.activa ? "ocultar" : "ver")}</button>
            <button class="btn-icono btn-icono--peq btn-icono--peligro" data-eliminar-oferta="${o.idOferta}" aria-label="Eliminar oferta">${ico("papelera")}</button>
          </div>
        </div>`
          )
          .join("")
      : `<p class="texto-peq texto-sec">Aún no hay ofertas. Crea la primera arriba.</p>`;
  } catch (e) {
    pintarError($("#lista-ofertas-admin"), e);
  }
}

function limpiarFormOferta() {
  const f = $("#form-oferta");
  f.reset();
  f.activa.checked = true;
  f.dataset.id = "";
  $("#oferta-destino").value = "kit";
  mostrarCampoDestino();
  $("#oferta-titulo-form").textContent = "Nueva oferta / notificación";
  $("#btn-oferta-cancelar").classList.add("oculto");
}

async function guardarOferta(e) {
  e.preventDefault();
  const f = e.target;
  const enlace = enlaceDesdeDestino();
  if ($("#oferta-destino").value === "personalizado" && !enlace) return toast("Escribe el enlace al que debe llevar la oferta.", "error");
  const datos = { titulo: f.titulo.value.trim(), mensaje: f.mensaje.value.trim(), enlace, activa: f.activa.checked };
  try {
    const r = await api(f.dataset.id ? `/admin/ofertas/${f.dataset.id}` : "/admin/ofertas", { method: f.dataset.id ? "PUT" : "POST", body: JSON.stringify(datos) });
    toast(r.mensaje, "ok");
    limpiarFormOferta();
    cargarOfertasAdmin();
  } catch (err) {
    avisarError(err);
  }
}

async function accionOfertas(e) {
  const editar = e.target.closest("[data-editar-oferta]");
  const alternar = e.target.closest("[data-alternar-oferta]");
  const eliminar = e.target.closest("[data-eliminar-oferta]");
  const buscar = (id) => adminEstado.ofertas.find((o) => o.idOferta === Number(id));
  if (editar) {
    const o = buscar(editar.dataset.editarOferta);
    const f = $("#form-oferta");
    f.dataset.id = o.idOferta;
    f.titulo.value = o.titulo;
    f.mensaje.value = o.mensaje;
    const d = destinoDesdeEnlace(o.enlace);
    $("#oferta-destino").value = d.destino;
    if (d.destino === "categoria") $("#oferta-categoria").value = d.valor;
    if (d.destino === "producto") $("#oferta-producto").value = d.valor;
    $("#oferta-enlace").value = d.destino === "personalizado" ? d.valor : "";
    mostrarCampoDestino();
    f.activa.checked = o.activa;
    $("#oferta-titulo-form").textContent = "Editar oferta";
    $("#btn-oferta-cancelar").classList.remove("oculto");
    f.titulo.focus();
  }
  if (alternar) {
    const o = buscar(alternar.dataset.alternarOferta);
    try {
      await api(`/admin/ofertas/${o.idOferta}`, { method: "PUT", body: JSON.stringify({ ...o, activa: !o.activa }) });
      cargarOfertasAdmin();
    } catch (err) {
      avisarError(err);
    }
  }
  if (eliminar) {
    const o = buscar(eliminar.dataset.eliminarOferta);
    if (!(await confirmar("¿Eliminar esta oferta?", o.titulo, "Sí, eliminar"))) return;
    try {
      await api(`/admin/ofertas/${o.idOferta}`, { method: "DELETE" });
      toast("Oferta eliminada", "ok");
      cargarOfertasAdmin();
    } catch (err) {
      avisarError(err);
    }
  }
}

/* ---------- Archivos y cuenta ---------- */
async function importarTxt(conArchivo) {
  const datos = new FormData();
  if (conArchivo) {
    const archivo = $("#archivo-txt").files[0];
    if (!archivo) return toast("Selecciona un archivo .txt primero.", "error");
    if (!archivo.name.toLowerCase().endsWith(".txt")) return toast("El archivo debe ser .txt", "error");
    datos.append("archivo", archivo);
  }
  try {
    const r = await api("/admin/importar", { method: "POST", body: datos });
    const detalle = [...r.omitidosDetalle.map((o) => `<li>Omitido: ${esc(o)}</li>`), ...r.errores.map((er) => `<li>Error: ${esc(er)}</li>`)].join("");
    mostrarResultadoTxt(
      `Importación terminada · Líneas leídas: <strong>${r.leidos}</strong> · Cargadas: <strong>${r.cargados}</strong> · Omitidas (ya existían): <strong>${r.omitidos}</strong> · Errores: <strong>${r.errores.length}</strong>${detalle ? `<ul>${detalle}</ul>` : ""}`,
      r.cargados === 0 && r.errores.length > 0
    );
    cargarResumenAdmin();
    cargarSugerenciasFormulario();
  } catch (err) {
    mostrarErrorTxt(err);
  }
}

/** Error de importar/exportar: el texto va con textContent (nunca como HTML) y además se avisa. */
function mostrarErrorTxt(err) {
  const caja = $("#resultado-txt");
  caja.textContent = err.message;
  caja.classList.add("error");
  caja.classList.remove("oculto");
  avisarError(err);
}

function mostrarResultadoTxt(html, esError = false) {
  const caja = $("#resultado-txt");
  caja.innerHTML = html;
  caja.classList.toggle("error", esError);
  caja.classList.remove("oculto");
}

async function cambiarPassword(e) {
  e.preventDefault();
  const f = e.target;
  const error = $("#pass-error");
  error.textContent = "";
  if (f.nueva.value !== f.confirmacion.value) return (error.textContent = "La nueva contraseña y su confirmación no coinciden.");
  try {
    const r = await api("/admin/password", { method: "PUT", body: JSON.stringify({ actual: f.actual.value, nueva: f.nueva.value }) });
    sesion.guardar(SS_ADMIN, { ...sesion.leer(SS_ADMIN, {}), token: r.token.accessToken }); // token nuevo
    f.reset();
    toast("Contraseña actualizada", "ok");
  } catch (err) {
    error.textContent = err.message;
    avisarError(err);
  }
}

registrarPagina("admin", initAdmin);
