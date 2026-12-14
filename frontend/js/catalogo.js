/* =====================================================================
   GlowLab · js/catalogo.js
   Página del catálogo (catalogo.html): filtros, búsqueda y tarjetas en cascada.
   Usa las utilidades comunes de js/app.js (se carga antes que este archivo).
   ===================================================================== */
const catalogoEstado = { categoria: "", marca: "", acabado: "", orden: "", texto: "" };

async function initCatalogo() {
  const params = new URLSearchParams(location.search);
  catalogoEstado.categoria = params.get("categoria") || "";
  catalogoEstado.texto = params.get("texto") || "";
  catalogoEstado.orden = params.get("orden") || "";
  $("#filtro-texto").value = catalogoEstado.texto;
  $("#filtro-orden").value = catalogoEstado.orden;

  try {
    pintarFiltros(await api("/filtros"));
  } catch (e) {
    toast(e.message, "error");
  }
  $("#filtro-texto").addEventListener(
    "input",
    debounce((e) => {
      catalogoEstado.texto = e.target.value.trim();
      cargarProductos();
    }, 350)
  );
  $("#form-buscar-catalogo").addEventListener("submit", (e) => e.preventDefault());
  $("#btn-limpiar-filtros").addEventListener("click", () => {
    Object.assign(catalogoEstado, { categoria: "", marca: "", acabado: "", orden: "", texto: "" });
    ["#filtro-texto", "#filtro-marca", "#filtro-acabado", "#filtro-orden"].forEach((s) => ($(s).value = ""));
    $$("#chips-categoria .chip").forEach((c) => c.classList.toggle("activo", c.dataset.valor === ""));
    cargarProductos();
  });
  ["marca", "acabado", "orden"].forEach((campo) =>
    $(`#filtro-${campo}`).addEventListener("change", (e) => {
      catalogoEstado[campo] = e.target.value;
      cargarProductos();
    })
  );
  activarTarjetas($("#productos"));
  document.addEventListener("glowlab:compra", cargarProductos);
  await cargarProductos();
}

function pintarFiltros(filtros) {
  const cats = filtros.categoriasInfo || filtros.categorias.map((n) => ({ nombre: n, icono: "estrella" }));
  catalogoEstado.iconos = Object.fromEntries(cats.map((c) => [c.nombre.toLowerCase(), c.icono]));
  $("#chips-categoria").innerHTML = [
    `<button class="chip ${catalogoEstado.categoria ? "" : "activo"}" data-valor="" data-icono="girasol">${icoCategoria("girasol")} Todas</button>`,
    ...cats.map(
      (c) =>
        `<button class="chip ${catalogoEstado.categoria.toLowerCase() === c.nombre.toLowerCase() ? "activo" : ""}" data-valor="${esc(c.nombre)}" data-icono="${esc(c.icono || "estrella")}">${icoCategoria(c.icono || "estrella")} ${esc(c.nombre)}</button>`
    ),
  ].join("");
  $("#chips-categoria").addEventListener("click", (e) => {
    const chip = e.target.closest(".chip");
    if (!chip) return;
    catalogoEstado.categoria = chip.dataset.valor;
    $$("#chips-categoria .chip").forEach((c) => c.classList.toggle("activo", c === chip));
    cargarProductos();
  });
  $("#filtro-marca").innerHTML = `<option value="">Todas las marcas</option>` + filtros.marcas.map((m) => `<option>${esc(m)}</option>`).join("");
  $("#filtro-acabado").innerHTML = `<option value="">Todos los acabados</option>` + filtros.acabados.map((a) => `<option>${esc(a)}</option>`).join("");
}

async function cargarProductos() {
  const grilla = $("#productos");
  grilla.innerHTML = `<div class="cargando"></div><div class="cargando alto-min-220"></div><div class="cargando"></div>`;
  const params = new URLSearchParams();
  ["categoria", "marca", "acabado", "orden", "texto"].forEach((k) => catalogoEstado[k] && params.set(k, catalogoEstado[k]));
  try {
    const variantes = await api(`/catalogo?${params}`);
    const mapa = agruparPorProducto(variantes);
    $("#contador-productos").textContent = `${mapa.size} productos · ${variantes.length} tonos`;
    if (!mapa.size) {
      grilla.innerHTML = `<div class="vacio tarjeta">${girasolSVG("vacio__girasol")}<p>No encontramos productos con esos filtros.</p></div>`;
      return;
    }
    pintarCascada(grilla, mapa);
  } catch (e) {
    const vacio = document.createElement("div");
    vacio.className = "vacio tarjeta";
    vacio.appendChild(document.createElement("p")).textContent = e.message;
    grilla.replaceChildren(vacio);
  } finally {
    const icono = (catalogoEstado.iconos || {})[catalogoEstado.categoria.toLowerCase()];
    const seccion = grilla.closest("[data-fondo]");
    if (seccion) {
      seccion.dataset.fondo = TEMA_POR_ICONO[icono] || "rosa";
      actualizarFondo();
    }
  }
}

registrarPagina("catalogo", initCatalogo);
