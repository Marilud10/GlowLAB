/* =====================================================================
   GlowLab · js/index.js
   Página de inicio (index.html): bienvenida, banner, categorías, Kit Top Ventas, favoritos y fidelidad.
   Usa las utilidades comunes de js/app.js (se carga antes que este archivo).
   ===================================================================== */
/* ---------- Pantalla de bienvenida (solo en el inicio, una vez por sesión) ---------- */
function initBienvenida() {
  const capa = $("#bienvenida");
  if (!capa) return;
  const params = new URLSearchParams(location.search);
  const forzar = params.has("bienvenida"); // index.html?bienvenida para verla otra vez
  if (!forzar && (sesion.leer("glowlab_bienvenida_vista", false) || params.has("oferta"))) {
    capa.remove();
    return;
  }
  document.body.classList.add("con-bienvenida", "sin-scroll");
  const boton = $("#btn-entrar");
  let abierta = false;
  const entrar = (e) => {
    if (abierta) return;
    abierta = true;
    const r = $(".bienvenida__girasol", capa).getBoundingClientRect();
    const x = e && e.clientX ? e.clientX : r.left + r.width / 2;
    const y = e && e.clientY ? e.clientY : r.top + r.height / 2;
    lluviaPetalos(x, y);
    lanzarParticulas(r.left + r.width / 2, r.top + r.height / 2, { forma: "chispa", cantidad: 14, colores: ["#FFFFFF", "#FFE08A", "#FFC837"], distancia: 140, tam: 16, duracion: 900 });
    capa.classList.add("saliendo");
    document.body.classList.remove("con-bienvenida");
    sesion.guardar("glowlab_bienvenida_vista", true);
    setTimeout(() => {
      capa.remove();
      document.body.classList.remove("sin-scroll");
      actualizarBloqueoScroll();
    }, 1400);
  };
  boton.addEventListener("click", entrar);
  const teclado = (e) => {
    if (!["Enter", " ", "Escape"].includes(e.key) || abierta) return;
    e.preventDefault();
    entrar();
    document.removeEventListener("keydown", teclado);
  };
  document.addEventListener("keydown", teclado);
}

async function initInicio() {
  initBienvenida();
  $("#form-buscar").addEventListener("submit", (e) => {
    e.preventDefault();
    const texto = $("#buscar-texto").value.trim();
    location.href = `catalogo.html${texto ? "?texto=" + encodeURIComponent(texto) : ""}`;
  });
  activarTarjetas($("#favoritos"));
  cargarBanner();
  pintarFidelidadInicio(Estado.cliente());
  refrescarCliente().then((c) => {
    pintarFidelidadInicio(c);
    cargarBanner();
  });
  cargarCategoriasInicio();
  cargarKit();
  cargarUltimasUnidades();
  cargarFavoritos();
  document.addEventListener("glowlab:compra", () => {
    cargarKit();
    cargarFavoritos();
    cargarUltimasUnidades();
    pintarFidelidadInicio(Estado.cliente());
  });
}

let bannerCache = null;
async function cargarBanner() {
  const caja = $("#banner");
  const c = Estado.cliente();
  const saludo = saludoSegunHora(c ? c.nombre.split(" ")[0] : "");
  try {
    bannerCache = bannerCache || (await api("/banner"));
  } catch {
    bannerCache = { titulo: "Bienvenida a GlowLab", subtitulo: "Tu brillo empieza aquí.", activo: true };
  }
  if (bannerCache.activo === false) {
    caja.className = "banner banner--simple animar";
    caja.innerHTML = `<p class="banner__saludo">${esc(saludo)}</p><h1 class="banner__titulo"><span class="texto-luz">¿Qué brillo buscas hoy?</span></h1>`;
    return;
  }
  caja.className = `banner animar ${imgUrl(bannerCache.imagenUrl) ? "banner--con-imagen" : ""}`;
  caja.innerHTML = htmlBanner(bannerCache, saludo);
}

async function cargarCategoriasInicio() {
  const caja = $("#categorias-inicio");
  try {
    const cats = await api("/categorias");
    caja.innerHTML = cats.map((c) => htmlCategoria(c, false, `catalogo.html?categoria=${encodeURIComponent(c.nombre)}`)).join("");
  } catch {
    caja.innerHTML = `<p class="texto-sec texto-peq">No se pudieron cargar las categorías.</p>`;
  }
}

function pintarFidelidadInicio(c) {
  const caja = $("#fidelidad-inicio");
  if (c) {
    caja.innerHTML = `
      <div class="perfil-mini">${htmlAvatar(c, "avatar--medio")}<div><p class="sobretitulo">Tu GlowClub</p><h3 class="tarjeta__titulo">${esc(c.nombre)}</h3></div>
        <a class="btn-icono" href="cliente.html" aria-label="Ver perfil">${ico("flecha")}</a></div>
      ${htmlFidelidad(c, true)}`;
    animarProgreso(caja);
  } else {
    caja.innerHTML = `
      <h3 class="tarjeta__titulo">${ico("girasol", "ico--acento")} Únete al GlowClub</h3>
      <p class="texto-sec texto-peq">Crea tu usuario con contraseña y empieza a sumar puntos desde tu primera compra.</p>
      ${htmlBeneficios(null, true).replace('<a class="btn btn--girasol btn--peq" href="cliente.html#crear">', '<a class="oculto" href="#">')}
      <div class="acciones mt-12">
        <a class="btn btn--primario" href="cliente.html#crear">${ico("usuario")} Crear cuenta</a>
        <a class="btn btn--borde" href="cliente.html">Ya tengo cuenta</a>
      </div>`;
  }
}

async function cargarKit() {
  const caja = $("#kit");
  try {
    const combo = await api("/combo-top");
    if (!combo.variantes.length) {
      caja.innerHTML = `<span class="kit__etiqueta">${ico("estrella")} Kit Top Ventas</span><h2 class="kit__titulo">Muy pronto</h2><p class="kit__desc">Aún no hay piezas con stock para armar el kit.</p>`;
      return;
    }
    caja.innerHTML = `
      ${petalosFlotantes(7)}
      ${girasolSVG("kit__decor")}
      ${girasolSVG("kit__decor kit__decor--abajo")}
      <span class="kit__etiqueta">${ico("estrella")} Kit Top Ventas · -${combo.porcentajeDescuento}%</span>
      <h2 class="kit__titulo">Los más vendidos de GlowLab</h2>
      <p class="kit__desc">Armado automáticamente con los tonos favoritos de nuestras clientas.</p>
      <div class="kit__piezas">
        ${combo.variantes
          .map(
            (v, i) => `
          <div class="kit__pieza" style="animation-delay:${0.1 + i * 0.12}s">
            ${miniaturaVariante(v)}
            <div class="kit__pieza-info">
              <p class="kit__pieza-nombre">${esc(v.producto)}</p>
              <p class="kit__pieza-tono">${esc(v.tono)} · ${esc(v.acabado)}${v.totalVendido ? ` · ${v.totalVendido} vendidos` : ""}</p>
            </div>
            <span class="kit__pieza-precio">${pesos(v.precio)}</span>
          </div>`
          )
          .join("")}
      </div>
      <div class="kit__pie">
        <div>
          <p class="kit__antes">${pesos(combo.precioNormal)}</p>
          <p class="kit__precio">${pesos(combo.precioCombo)}</p>
          <span class="kit__ahorro">${ico("hoja")} Ahorras ${pesos(combo.ahorro)}</span>
        </div>
        <button class="btn btn--primario btn--grande" id="btn-agregar-kit" ${combo.disponible ? "" : "disabled"}>${ico("bolsa")} Agregar kit</button>
      </div>`;
    $("#btn-agregar-kit").addEventListener("click", (e) => agregarCombo(combo) && lluviaPetalos(e.clientX, e.clientY));
  } catch (e) {
    caja.innerHTML = `<span class="kit__etiqueta">${ico("estrella")} Kit Top Ventas</span><h2 class="kit__titulo">Sin conexión</h2><p class="kit__desc"></p>`;
    caja.querySelector(".kit__desc").textContent = e.message;
  }
}

async function cargarUltimasUnidades() {
  const caja = $("#ultimas-unidades");
  try {
    const lista = await api("/ultimas-unidades");
    caja.innerHTML = lista.length
      ? lista
          .map(
            (v) => `
        <a class="aviso" href="catalogo.html?texto=${encodeURIComponent(v.producto)}">
          ${miniaturaVariante(v)}
          <div class="aviso__info"><p class="aviso__titulo">${esc(v.producto)} · ${esc(v.tono)}</p><p class="texto-peq texto-sec">${pesos(v.precio)}</p></div>
          <span class="badge badge--alerta">Quedan ${v.stockActual}</span>
        </a>`
          )
          .join("")
      : `<p class="texto-sec texto-peq">¡Todo con buen stock!</p>`;
  } catch {
    caja.innerHTML = `<p class="texto-sec texto-peq">No se pudo cargar la información.</p>`;
  }
}

async function cargarFavoritos() {
  const caja = $("#favoritos");
  caja.innerHTML = `<div class="cargando"></div><div class="cargando"></div><div class="cargando"></div>`;
  try {
    pintarCascada(caja, agruparPorProducto(await api("/catalogo?orden=vendidos")), 8);
  } catch (e) {
    const p = document.createElement("p");
    p.className = "texto-sec";
    p.textContent = e.message;
    caja.replaceChildren(p);
  }
}

registrarPagina("inicio", initInicio);
