/* =====================================================================
   GlowLab · js/cliente.js
   Página Mi cuenta (cliente.html): acceso con contraseña, registro, perfil, beneficios, pedidos, devoluciones y buzón.
   Usa las utilidades comunes de js/app.js (se carga antes que este archivo).
   ===================================================================== */
let opcionesPostventa = null;
let pedidosCliente = [];
let calificacionBuzon = 0;

const claveValida = (c) => c.length >= 8 && /[A-Za-zÁÉÍÓÚáéíóúÑñ]/.test(c) && /\d/.test(c);
const correoValido = (c) => /^[\w.+-]+@[\w-]+(\.[\w-]+)+$/.test(c);

function initCliente() {
  // Pestañas Ingresar / Crear cuenta
  const elegirPestana = (crear) => {
    $("#tab-ingresar").classList.toggle("activa", !crear);
    $("#tab-crear").classList.toggle("activa", crear);
    $("#tab-ingresar").setAttribute("aria-selected", !crear);
    $("#tab-crear").setAttribute("aria-selected", crear);
    $("#panel-ingresar").classList.toggle("oculto", crear);
    $("#panel-crear").classList.toggle("oculto", !crear);
  };
  $("#tab-ingresar").addEventListener("click", () => elegirPestana(false));
  $("#tab-crear").addEventListener("click", () => elegirPestana(true));
  if (location.hash === "#crear") elegirPestana(true);

  $("#form-login").addEventListener("submit", ingresarCliente);
  $("#form-primera-clave").addEventListener("submit", crearPrimeraClave);
  $("#btn-pc-cancelar").addEventListener("click", () => {
    $("#form-primera-clave").classList.add("oculto");
    $("#form-login").classList.remove("oculto");
  });
  $("#form-registro").addEventListener("submit", registrarCliente);
  $("#reg-clave").addEventListener("input", (e) => pintarFuerza(e.target.value));
  document.addEventListener("click", (e) => {
    const b = e.target.closest("[data-ver-clave]");
    if (!b) return;
    const input = document.getElementById(b.dataset.verClave);
    input.type = input.type === "password" ? "text" : "password";
    b.innerHTML = ico(input.type === "password" ? "ojo" : "ocultar");
  });
  $("#btn-copiar-codigo").addEventListener("click", async () => {
    await copiarTexto($("#codigo-generado").textContent);
    toast(`Código ${$("#codigo-generado").textContent} copiado`, "ok");
  });

  $$(".form-rastrear").forEach((f) => f.addEventListener("submit", rastrearPedido));
  $("#form-perfil").addEventListener("submit", guardarPerfil);
  $("#form-clave").addEventListener("submit", cambiarClave);
  $("#avatares-preset").addEventListener("click", (e) => {
    const b = e.target.closest("[data-avatar]");
    if (!b) return;
    $("#perfil-avatar-url").value = b.dataset.avatar;
    pintarEditorAvatar();
  });
  $("#perfil-foto").addEventListener("change", subirFotoPerfil);
  $("#btn-quitar-avatar").addEventListener("click", () => {
    $("#perfil-avatar-url").value = "";
    pintarEditorAvatar();
  });

  // Beneficios, devoluciones y buzón
  $("#chk-alertas").addEventListener("change", cambiarAlertasCorreo);
  $("#lista-pedidos").addEventListener("click", (e) => {
    const b = e.target.closest("[data-devolver]");
    if (b) abrirDevolucion(Number(b.dataset.devolver));
  });
  $("#form-devolucion").addEventListener("submit", enviarDevolucion);
  $("#form-devolucion").addEventListener("input", estimarDevolucion);
  $("#form-buzon").addEventListener("submit", enviarBuzon);
  $("#bz-estrellas").addEventListener("click", (e) => {
    const b = e.target.closest("[data-valor]");
    if (!b) return;
    const v = Number(b.dataset.valor);
    calificacionBuzon = calificacionBuzon === v ? 0 : v;
    pintarEstrellas();
    if (calificacionBuzon) lanzarParticulas(e.clientX, e.clientY, { forma: "chispa", cantidad: 6, colores: ["#FFC837", "#F29F16"], distancia: 36, tam: 10, duracion: 600 });
  });

  document.addEventListener("glowlab:compra", () => pintarVistaCliente());
  api("/opciones-postventa").then((o) => {
    opcionesPostventa = o;
    $("#devoluciones-plazo").textContent = `Puedes pedir la devolución de un pedido entregado durante los ${o.dias} días siguientes.`;
  }).catch(() => {});
  pintarVistaCliente();
  refrescarCliente().then(pintarVistaCliente);
}

function pintarFuerza(clave) {
  const puntos = [clave.length >= 8, /[A-Za-z]/.test(clave), /\d/.test(clave), /[^A-Za-z0-9]/.test(clave) || clave.length >= 12].filter(Boolean).length;
  const barra = $("#reg-fuerza");
  barra.style.width = `${puntos * 25}%`;
  barra.dataset.nivel = puntos;
}

function pintarEstrellas() {
  $$("#bz-estrellas .estrella").forEach((b) => b.classList.toggle("activa", Number(b.dataset.valor) <= calificacionBuzon));
}

/* ---------- Ingresar, primera contraseña y registro ---------- */
async function ingresarCliente(e) {
  e.preventDefault();
  const identificador = $("#login-id").value.trim();
  const password = $("#login-clave").value;
  const error = $("#login-error");
  error.textContent = "";
  if (!identificador || !password) return (error.textContent = "Escribe tu código o correo y tu contraseña.");
  const boton = e.submitter || $("#form-login button[type=submit]");
  boton.disabled = true;
  try {
    const r = await api("/clientes/login", { method: "POST", body: JSON.stringify({ usuario: identificador, password }) });
    entrarConSesion(r, `¡Hola de nuevo, ${r.cliente.nombre.split(" ")[0]}!`);
  } catch (err) {
    if (err.tipo === TIPO_REQUIERE_CLAVE) {
      // 409: cuenta antigua sin contraseña -> formulario para crearla
      $("#pc-codigo").textContent = err.problema.codigo;
      $("#form-login").classList.add("oculto");
      $("#form-primera-clave").classList.remove("oculto");
      $("#pc-clave").focus();
      toast("Tu cuenta aún no tiene contraseña: créala para entrar.", "info");
      return;
    }
    // 401: credenciales incorrectas (sin decir cuál falló) · 400: campo faltante o con formato inválido
    error.textContent = err.message;
    avisarError(err);
  } finally {
    boton.disabled = false;
  }
}

async function crearPrimeraClave(e) {
  e.preventDefault();
  const clave = $("#pc-clave").value;
  const error = $("#pc-error");
  error.textContent = "";
  if (!claveValida(clave)) return (error.textContent = "La contraseña debe tener mínimo 8 caracteres, con letras y números.");
  if (clave !== $("#pc-clave2").value) return (error.textContent = "Las contraseñas no coinciden.");
  try {
    const r = await api("/clientes/primera-clave", { method: "POST", body: JSON.stringify({ codigo: $("#pc-codigo").textContent, password: clave }) });
    entrarConSesion(r, "¡Listo! Tu cuenta ya está protegida con contraseña.");
  } catch (err) {
    error.textContent = err.message;
    avisarError(err);
  }
}

async function registrarCliente(e) {
  e.preventDefault();
  const datos = {
    nombre: $("#reg-nombre").value.trim(),
    email: $("#reg-email").value.trim(),
    contacto: $("#reg-contacto").value.trim(),
    password: $("#reg-clave").value,
    alertasCorreo: $("#reg-alertas").checked,
  };
  const error = $("#reg-error");
  error.textContent = "";
  if (!datos.nombre) return (error.textContent = "Escribe tu nombre.");
  if (!correoValido(datos.email)) return (error.textContent = "Escribe un correo válido.");
  if (!claveValida(datos.password)) return (error.textContent = "La contraseña debe tener mínimo 8 caracteres, con letras y números.");
  if (datos.password !== $("#reg-clave2").value) return (error.textContent = "Las contraseñas no coinciden.");
  const boton = e.submitter || $("#form-registro button[type=submit]");
  boton.disabled = true;
  try {
    const r = await api("/clientes", { method: "POST", body: JSON.stringify(datos) });
    e.target.reset();
    entrarConSesion(r, null);
    $("#codigo-generado").textContent = r.cliente.codigoUnico;
    $("#codigo-nombre").textContent = r.cliente.nombre.split(" ")[0];
    abrirModal("modal-codigo");
    lluviaPetalos(innerWidth / 2, innerHeight / 3);
  } catch (err) {
    error.textContent = err.message;
    avisarError(err);
  } finally {
    boton.disabled = false;
  }
}

function entrarConSesion(r, mensaje) {
  Estado.iniciarSesion(r);
  $("#form-login").reset();
  $("#form-primera-clave").reset();
  $("#form-primera-clave").classList.add("oculto");
  $("#form-login").classList.remove("oculto");
  pintarVistaCliente();
  cargarNotificaciones();
  if (mensaje) toast(mensaje, "ok");
  scrollTo({ top: 0, behavior: "smooth" });
}

/* ---------- Vista con sesión ---------- */
function pintarVistaCliente() {
  const c = Estado.cliente();
  $("#vista-invitado").classList.toggle("oculto", !!c);
  $("#vista-perfil").classList.toggle("oculto", !c);
  $("#buzon").classList.remove("oculto");
  $$(".buzon__invitado").forEach((x) => x.classList.toggle("oculto", !!c));
  $("#buzon-mios").classList.toggle("oculto", !c);
  if (!c) return;
  $("#perfil-cabecera").innerHTML = `
    ${petalosFlotantes(6)}
    ${girasolSVG("perfil__girasol")}
    <button class="perfil__avatar" type="button" id="btn-cambiar-avatar" aria-label="Cambiar foto de perfil">
      ${htmlAvatar(c, "avatar--grande")}<span class="perfil__avatar-editar">${ico("imagen")}</span>
    </button>
    <div class="perfil__info">
      <p class="sobretitulo">${esc(saludoSegunHora(""))}</p>
      <h1 class="perfil__nombre">${esc(c.nombre)}</h1>
      <div class="perfil__chips">
        <button class="chip chip--codigo" type="button" data-copiar="${esc(c.codigoUnico)}" title="Copiar código">${ico("copiar")} ${esc(c.codigoUnico)}</button>
        <span class="badge nivel-${esc(c.nivel)}">${ico(c.nivel === "ORO" ? "corona" : c.nivel === "PLATA" ? "estrella" : "hoja")} ${esc(c.nivel)}</span>
        ${c.email ? `<span class="texto-peq texto-sec">${ico("correo")} ${esc(c.email)}</span>` : ""}
      </div>
    </div>
    <div class="perfil__acciones">
      <button class="btn btn--borde btn--peq" type="button" id="btn-editar-perfil">${ico("editar")} Editar perfil</button>
      <button class="btn btn--texto btn--peq" type="button" id="btn-cerrar-sesion">${ico("salir")} Salir</button>
    </div>
    <div class="perfil__stats" id="perfil-stats">
      <div><strong>${c.puntos}</strong><span>Puntos</span></div>
      <div><strong>${Math.round(Number(c.porcentajeDescuento || 0) * 100)}%</strong><span>Descuento</span></div>
      <div><strong id="stat-pedidos">—</strong><span>Pedidos</span></div>
      <div><strong id="stat-gastado">—</strong><span>Total en compras</span></div>
    </div>`;
  $("#perfil-fidelidad").innerHTML = htmlFidelidad(c) + `<p class="texto-peq texto-sec mt-10">Miembro desde ${fechaDia(c.fechaRegistro)}</p>`;
  animarProgreso($("#perfil-fidelidad"));
  $("#chk-alertas").checked = !!c.alertasCorreo;
  $("#alertas-destino").textContent = c.email
    ? `Llegan a ${c.email} cuando un exclusivo esté por agotarse`
    : "Agrega tu correo en “Editar perfil” para recibirlas";
  $("#btn-editar-perfil").addEventListener("click", abrirEditorPerfil);
  $("#btn-cambiar-avatar").addEventListener("click", abrirEditorPerfil);
  $("#btn-cerrar-sesion").addEventListener("click", async () => {
    await Estado.cerrarSesion();
    pintarVistaCliente();
    cargarNotificaciones();
    toast("Cerraste sesión. Vaciamos tu carrito por seguridad.", "ok");
  });
  cargarMisPedidos();
  cargarMisDevoluciones();
  cargarMisCorreos();
  cargarMisSugerencias();
}

async function cargarMisPedidos() {
  const caja = $("#lista-pedidos");
  try {
    const pedidos = await api("/clientes/yo/pedidos");
    pedidosCliente = pedidos;
    const validos = pedidos.filter((p) => p.estado !== "CANCELADO");
    $("#stat-pedidos").textContent = pedidos.length;
    $("#stat-gastado").textContent = pesos(validos.reduce((s, p) => s + Number(p.total), 0));
    caja.innerHTML = pedidos.length
      ? pedidos.map((p, i) => htmlTarjetaPedido(p, { abierto: i === 0 && p.activo })).join("")
      : `<div class="vacio">${girasolSVG("vacio__girasol")}<p><strong>Aún no tienes pedidos</strong></p>
          <p class="texto-peq texto-sec">Cuando compres, aquí verás el estado de tu envío paso a paso.</p>
          <a class="btn btn--girasol btn--peq" href="catalogo.html">Ir al catálogo</a></div>`;
    if (location.hash === "#pedidos") $("#pedidos").scrollIntoView({ behavior: "smooth" });
  } catch (e) {
    pintarError(caja, e);
  }
}

async function cargarMisCorreos() {
  const caja = $("#lista-correos");
  try {
    const correos = await api("/clientes/yo/correos");
    caja.innerHTML = correos.length
      ? correos
          .slice(0, 6)
          .map(
            (m) => `<details class="correo correo--${esc(String(m.tipo || "").toLowerCase())}">
              <summary><span class="correo__ico">${ico({ ALERTA_EXCLUSIVO: "corona", CONFIRMACION: "bolsa", SEGUIMIENTO: "camion", DEVOLUCION: "devolver", BUZON: "chat", BIENVENIDA: "girasol" }[m.tipo] || "correo")}</span>
                <span class="correo__asunto">${esc(m.asunto)}</span><small>${fechaCorta(m.fecha)}</small></summary>
              <p class="texto-peq">${esc(m.cuerpo || "").replace(/\n/g, "<br>")}</p></details>`
          )
          .join("")
      : `<p class="texto-peq texto-sec">Aún no hay correos. Aquí verás tus alertas de exclusivos y avisos de pedidos.</p>`;
  } catch {
    caja.innerHTML = "";
  }
}

async function cambiarAlertasCorreo(e) {
  const activar = e.target.checked;
  try {
    const c = await api("/clientes/yo/alertas", { method: "PUT", body: JSON.stringify({ alertasCorreo: activar }) });
    Estado.guardarCliente(c);
    toast(activar ? "¡Listo! Te avisaremos de los exclusivos a punto de agotarse." : "Alertas por correo desactivadas.", "ok");
  } catch (err) {
    e.target.checked = !activar;
    avisarError(err);
  }
}

/* ---------- Devoluciones ---------- */
let pedidoDevolucion = null;

function abrirDevolucion(idPedido) {
  const p = pedidosCliente.find((x) => x.idPedido === idPedido);
  if (!p) return;
  pedidoDevolucion = p;
  $("#dev-codigo").textContent = p.codigoSeguimiento;
  $("#dev-items").innerHTML = p.items
    .map((it) => {
      const max = Number(it.cantidad) - Number(it.devuelto || 0);
      return `<label class="dev-item ${max <= 0 ? "dev-item--off" : ""}">
        ${miniaturaVariante({ imagenUrl: it.imagen_url, codigoHex: it.codigo_hex }, "miniatura--peq")}
        <span class="dev-item__nombre">${esc(it.producto)} · ${esc(it.tono)}<small>${max > 0 ? `Puedes devolver hasta ${max}` : "Ya está en devolución"}</small></span>
        <input class="input dev-item__cant" type="number" min="0" max="${Math.max(0, max)}" value="0" data-detalle="${it.id_detalle}"
               data-precio="${it.precio_unitario}" ${max <= 0 ? "disabled" : ""} aria-label="Unidades a devolver" />
      </label>`;
    })
    .join("");
  $("#dev-motivo").innerHTML = (opcionesPostventa ? opcionesPostventa.motivos : ["Otro motivo"]).map((m) => `<option>${esc(m)}</option>`).join("");
  $("#dev-comentario").value = "";
  $("#dev-error").textContent = "";
  estimarDevolucion();
  abrirModal("modal-devolucion");
}

function itemsDevolucionElegidos() {
  return $$("#dev-items .dev-item__cant")
    .map((i) => ({ idDetalle: Number(i.dataset.detalle), cantidad: Math.min(Number(i.value) || 0, Number(i.max)), precio: Number(i.dataset.precio) }))
    .filter((i) => i.cantidad > 0);
}

function estimarDevolucion() {
  const items = itemsDevolucionElegidos();
  const unidades = items.reduce((s, i) => s + i.cantidad, 0);
  $("#dev-estimado").innerHTML = unidades
    ? `${ico("chispa")} ${unidades} unidad(es). El reembolso se calcula sobre lo que pagaste (con descuentos) y se descuentan los puntos de esas unidades.`
    : "";
}

async function enviarDevolucion(e) {
  e.preventDefault();
  const items = itemsDevolucionElegidos();
  const error = $("#dev-error");
  if (!items.length) return (error.textContent = "Indica cuántas unidades quieres devolver.");
  try {
    const d = await api("/clientes/yo/devoluciones", {
      method: "POST",
      body: JSON.stringify({
        idPedido: pedidoDevolucion.idPedido,
        items: items.map(({ idDetalle, cantidad }) => ({ idDetalle, cantidad })),
        motivo: $("#dev-motivo").value,
        comentario: $("#dev-comentario").value.trim(),
      }),
    });
    cerrarModal("modal-devolucion");
    toast(`Solicitud enviada: reembolso estimado ${pesos(d.monto)}. Te avisaremos por correo.`, "ok");
    cargarMisPedidos();
    cargarMisDevoluciones();
  } catch (err) {
    error.textContent = err.message;
    avisarError(err);
  }
}

async function cargarMisDevoluciones() {
  const caja = $("#lista-devoluciones");
  try {
    const lista = await api("/clientes/yo/devoluciones");
    caja.innerHTML = lista.length
      ? lista.map(htmlDevolucionCliente).join("")
      : `<p class="texto-peq texto-sec">${ico("devolver")} No tienes devoluciones. En un pedido entregado verás el botón “Solicitar devolución”.</p>`;
  } catch (e) {
    pintarError(caja, e);
  }
}

function htmlDevolucionCliente(d) {
  return `<div class="devolucion devolucion--${esc(d.estado.toLowerCase())}">
    <div class="devolucion__cabecera">
      <p><strong>${esc(d.codigoSeguimiento)}</strong> · ${fechaDia(d.fechaSolicitud)}</p>
      <span class="pill pill--dev-${esc(d.estado.toLowerCase())}">${esc(ETIQUETAS_DEVOLUCION[d.estado] || d.estado)}</span>
    </div>
    <ul class="pedido__items">${(d.items || [])
      .map((it) => `<li>${miniaturaVariante({ imagenUrl: it.imagen_url, codigoHex: it.codigo_hex }, "miniatura--peq")}<span>${esc(it.producto)} · ${esc(it.tono)} × ${it.cantidad}</span></li>`)
      .join("")}</ul>
    <p class="texto-peq texto-sec">${esc(d.motivo)}${d.comentario ? ` · “${esc(d.comentario)}”` : ""} · Reembolso ${pesos(d.monto)}</p>
    ${d.respuesta ? `<p class="respuesta">${ico("chat")} <span><strong>GlowLab:</strong> ${esc(d.respuesta)}</span></p>` : ""}
  </div>`;
}

/* ---------- Buzón de sugerencias ---------- */
async function enviarBuzon(e) {
  e.preventDefault();
  const c = Estado.cliente();
  const datos = {
    tipo: $("#bz-tipo").value,
    mensaje: $("#bz-mensaje").value.trim(),
    calificacion: calificacionBuzon || null,
    nombre: c ? null : $("#bz-nombre").value.trim(),
    email: c ? null : $("#bz-email").value.trim(),
  };
  const error = $("#bz-error");
  error.textContent = "";
  if (datos.mensaje.length < 5) return (error.textContent = "Escribe tu mensaje (mínimo 5 caracteres).");
  if (!c && datos.email && !correoValido(datos.email)) return (error.textContent = "Revisa el correo.");
  try {
    const r = await api("/sugerencias", { method: "POST", body: JSON.stringify(datos) });
    e.target.reset();
    calificacionBuzon = 0;
    pintarEstrellas();
    toast(r.mensaje || "¡Gracias por tu mensaje!", "ok");
    const caja = $("#form-buzon button[type=submit]").getBoundingClientRect();
    lluviaPetalos(caja.left + caja.width / 2, caja.top);
    if (c) cargarMisSugerencias();
  } catch (err) {
    error.textContent = err.message;
    avisarError(err);
  }
}

async function cargarMisSugerencias() {
  const caja = $("#lista-sugerencias");
  try {
    const lista = await api("/clientes/yo/sugerencias");
    caja.innerHTML = lista.length
      ? lista
          .map(
            (s) => `<div class="mensaje-buzon">
            <div class="devolucion__cabecera"><p><strong>${esc(ETIQUETAS_SUGERENCIA[s.tipo] || s.tipo)}</strong> · ${fechaDia(s.fecha)}
              ${s.calificacion ? `<span class="mini-estrellas">${"★".repeat(s.calificacion)}</span>` : ""}</p>
              <span class="pill pill--buzon-${esc(s.estado.toLowerCase())}">${esc(ETIQUETAS_BUZON[s.estado] || s.estado)}</span></div>
            <p class="texto-peq">${esc(s.mensaje)}</p>
            ${s.respuesta ? `<p class="respuesta">${ico("chat")} <span><strong>GlowLab:</strong> ${esc(s.respuesta)}</span></p>` : ""}
          </div>`
          )
          .join("")
      : `<p class="texto-peq texto-sec">Aún no has escrito al buzón.</p>`;
  } catch {
    caja.innerHTML = "";
  }
}

/* ---------- Rastreo, perfil, avatar y contraseña ---------- */
async function rastrearPedido(e) {
  e.preventDefault();
  const f = e.target;
  const codigo = $("input", f).value.trim();
  const caja = f.nextElementSibling;
  if (!codigo) return toast("Escribe el código de seguimiento (ej. GLW-7K2Q9M).", "error");
  caja.innerHTML = `<div class="cargando alto-min-80 mt-12"></div>`;
  try {
    const p = await api(`/pedidos/${encodeURIComponent(codigo)}`);
    caja.innerHTML = `<div class="mt-12">${htmlTarjetaPedido(p, { abierto: true, publico: true })}</div>`;
  } catch (err) {
    pintarError(caja, err);
    caja.firstChild.classList.add("mt-10");
  }
}

function abrirEditorPerfil() {
  const c = Estado.cliente();
  const f = $("#form-perfil");
  f.nombre.value = c.nombre;
  f.email.value = c.email || "";
  f.contacto.value = c.contacto || "";
  $("#perfil-avatar-url").value = c.avatarUrl || "";
  $("#perfil-error").textContent = "";
  $("#form-clave").reset();
  $("#clave-error").textContent = "";
  $("#avatares-preset").innerHTML = ICONOS_ELEGIBLES.map(
    (k) => `<button type="button" class="avatar avatar--preset avatar--${k} avatar--opcion" data-avatar="preset:${k}" role="radio" aria-label="Avatar ${k}">${ico(k)}</button>`
  ).join("");
  pintarEditorAvatar();
  abrirModal("modal-perfil");
}

function pintarEditorAvatar() {
  const c = Estado.cliente();
  const valor = $("#perfil-avatar-url").value;
  $("#perfil-avatar-vista").innerHTML = htmlAvatar({ ...c, nombre: $("#perfil-nombre").value || c.nombre, avatarUrl: valor }, "avatar--grande");
  $$("#avatares-preset [data-avatar]").forEach((b) => {
    b.classList.toggle("seleccionado", b.dataset.avatar === valor);
    b.setAttribute("aria-checked", b.dataset.avatar === valor);
  });
}

async function subirFotoPerfil(e) {
  const archivo = e.target.files[0];
  e.target.value = "";
  if (!archivo) return;
  if (!/^image\/(jpeg|png|webp|gif)$/.test(archivo.type)) return toast("Usa una imagen JPG, PNG, WEBP o GIF.", "error");
  if (archivo.size > 3 * 1024 * 1024) return toast("La imagen pesa más de 3 MB.", "error");
  const datos = new FormData();
  datos.append("imagen", archivo);
  try {
    const c = await api("/clientes/yo/avatar", { method: "POST", body: datos });
    Estado.guardarCliente(c);
    $("#perfil-avatar-url").value = c.avatarUrl;
    pintarEditorAvatar();
    pintarVistaCliente();
    toast("Foto de perfil actualizada", "ok");
  } catch (err) {
    avisarError(err);
  }
}

async function guardarPerfil(e) {
  e.preventDefault();
  const f = e.target;
  const email = f.email.value.trim();
  if (email && !correoValido(email)) return ($("#perfil-error").textContent = "Escribe un correo válido.");
  try {
    const c = await api("/clientes/yo/perfil", {
      method: "PUT",
      body: JSON.stringify({ nombre: f.nombre.value.trim(), contacto: f.contacto.value.trim(), email, avatarUrl: $("#perfil-avatar-url").value }),
    });
    Estado.guardarCliente(c);
    cerrarModal("modal-perfil");
    pintarVistaCliente();
    toast("Perfil actualizado", "ok");
  } catch (err) {
    $("#perfil-error").textContent = err.message;
    avisarError(err);
  }
}

async function cambiarClave(e) {
  e.preventDefault();
  const actual = $("#clave-actual").value;
  const nueva = $("#clave-nueva").value;
  const error = $("#clave-error");
  error.textContent = "";
  if (!actual) return (error.textContent = "Escribe tu contraseña actual.");
  if (!claveValida(nueva)) return (error.textContent = "La nueva contraseña debe tener mínimo 8 caracteres, con letras y números.");
  if (nueva !== $("#clave-nueva2").value) return (error.textContent = "Las contraseñas nuevas no coinciden.");
  try {
    const r = await api("/clientes/yo/password", { method: "PUT", body: JSON.stringify({ actual, nueva }) });
    almacen.guardar(LS_TOKEN, r.token.accessToken); // el token anterior deja de valer al cambiar la contraseña
    e.target.reset();
    toast("Contraseña actualizada", "ok");
  } catch (err) {
    error.textContent = err.message;
    avisarError(err);
  }
}

registrarPagina("cliente", initCliente);
