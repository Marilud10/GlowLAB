-- =====================================================================
--  GlowLab - Base de datos glowlab_db (3NF)
--  Ejecuta este script completo en MySQL Workbench (o consola mysql).
--  Si necesitas reinstalar desde cero, descomenta la siguiente línea:
-- DROP DATABASE IF EXISTS glowlab_db;
-- =====================================================================

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS glowlab_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE glowlab_db;

CREATE TABLE clientes (
    id_cliente INT AUTO_INCREMENT PRIMARY KEY,
    codigo_unico VARCHAR(20) NOT NULL UNIQUE,
    nombre VARCHAR(100) NOT NULL,
    contacto VARCHAR(100),
    puntos INT NOT NULL DEFAULT 0,
    nivel ENUM('BRONCE', 'PLATA', 'ORO') NOT NULL DEFAULT 'BRONCE',
    fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_puntos_no_negativos CHECK (puntos >= 0)
);

CREATE TABLE marcas (
    id_marca INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(60) NOT NULL UNIQUE
);

CREATE TABLE categorias (
    id_categoria INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(60) NOT NULL UNIQUE
);

CREATE TABLE productos (
    id_producto INT AUTO_INCREMENT PRIMARY KEY,
    id_marca INT NOT NULL,
    id_categoria INT NOT NULL,
    nombre VARCHAR(100) NOT NULL,
    descripcion VARCHAR(255),
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_productos_marca FOREIGN KEY (id_marca) REFERENCES marcas(id_marca),
    CONSTRAINT fk_productos_categoria FOREIGN KEY (id_categoria) REFERENCES categorias(id_categoria)
);

CREATE TABLE variantes_producto (
    id_variante INT AUTO_INCREMENT PRIMARY KEY,
    id_producto INT NOT NULL,
    codigo_sku VARCHAR(40) NOT NULL UNIQUE,
    tono VARCHAR(60) NOT NULL,
    codigo_hex VARCHAR(10) NOT NULL DEFAULT '#D97B93',
    acabado VARCHAR(40) NOT NULL,
    precio DECIMAL(10,2) NOT NULL,
    stock_actual INT NOT NULL DEFAULT 0,
    stock_minimo INT NOT NULL DEFAULT 5,
    fecha_vencimiento DATE NOT NULL,
    CONSTRAINT fk_variantes_producto FOREIGN KEY (id_producto) REFERENCES productos(id_producto),
    CONSTRAINT chk_variante_precio CHECK (precio > 0),
    CONSTRAINT chk_variante_stock CHECK (stock_actual >= 0),
    CONSTRAINT chk_variante_stock_min CHECK (stock_minimo >= 0)
);

CREATE TABLE ventas (
    id_venta INT AUTO_INCREMENT PRIMARY KEY,
    id_cliente INT NOT NULL,
    fecha_venta DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    subtotal DECIMAL(10,2) NOT NULL,
    descuento DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    total DECIMAL(10,2) NOT NULL,
    puntos_ganados INT NOT NULL DEFAULT 0,
    CONSTRAINT fk_ventas_cliente FOREIGN KEY (id_cliente) REFERENCES clientes(id_cliente),
    CONSTRAINT chk_venta_subtotal CHECK (subtotal >= 0),
    CONSTRAINT chk_venta_descuento CHECK (descuento >= 0),
    CONSTRAINT chk_venta_total CHECK (total >= 0)
);

CREATE TABLE detalle_venta (
    id_detalle INT AUTO_INCREMENT PRIMARY KEY,
    id_venta INT NOT NULL,
    id_variante INT NOT NULL,
    cantidad INT NOT NULL,
    precio_unitario DECIMAL(10,2) NOT NULL,
    subtotal DECIMAL(10,2) NOT NULL,
    CONSTRAINT fk_detalle_venta FOREIGN KEY (id_venta) REFERENCES ventas(id_venta),
    CONSTRAINT fk_detalle_variante FOREIGN KEY (id_variante) REFERENCES variantes_producto(id_variante),
    CONSTRAINT chk_detalle_cantidad CHECK (cantidad > 0),
    CONSTRAINT chk_detalle_precio CHECK (precio_unitario > 0)
);

CREATE TABLE alertas_stock (
    id_alerta INT AUTO_INCREMENT PRIMARY KEY,
    id_variante INT NOT NULL,
    mensaje VARCHAR(255) NOT NULL,
    fecha_alerta DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atendida BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_alertas_variante FOREIGN KEY (id_variante) REFERENCES variantes_producto(id_variante)
);

CREATE INDEX idx_clientes_codigo ON clientes(codigo_unico);
CREATE INDEX idx_variantes_stock ON variantes_producto(stock_actual, stock_minimo);
CREATE INDEX idx_variantes_vencimiento ON variantes_producto(fecha_vencimiento);
CREATE INDEX idx_ventas_fecha ON ventas(fecha_venta);
CREATE INDEX idx_detalle_variante_cant ON detalle_venta(id_variante, cantidad);

INSERT IGNORE INTO marcas (nombre) VALUES
    ('GlowLab Studio'),
    ('Velours Paris'),
    ('Aura Skin');

INSERT IGNORE INTO categorias (nombre) VALUES
    ('Labios'),
    ('Rostro'),
    ('Ojos'),
    ('Skincare');

INSERT IGNORE INTO clientes (codigo_unico, nombre, contacto, puntos, nivel) VALUES
    ('GLOW-1001', 'Camila Rojas', 'camila@ejemplo.com', 120, 'PLATA'),
    ('GLOW-1002', 'Valentina Soto', '3001234567', 310, 'ORO'),
    ('GLOW-1003', 'Mariana Pérez', 'mariana@ejemplo.com', 20, 'BRONCE');

INSERT IGNORE INTO productos (id_marca, id_categoria, nombre, descripcion, activo) VALUES
    (1, 1, 'Labial Líquido Velvet', 'Alta pigmentación y textura suave sin resecar', TRUE),
    (2, 2, 'Rubor Líquido Dewy', 'Efecto rubor natural modulable', TRUE),
    (1, 3, 'Máscara de Pestañas Lift', 'Alargamiento y curva de larga duración', TRUE),
    (3, 4, 'Sérum Iluminador Glow', 'Hidratación con acabado luminoso', TRUE);

INSERT IGNORE INTO variantes_producto
    (id_producto, codigo_sku, tono, codigo_hex, acabado, precio, stock_actual, stock_minimo, fecha_vencimiento)
VALUES
    (1, 'GL-LAB-01', 'Nude Rosé', '#C97A82', 'Mate', 28000.00, 15, 5, '2027-08-15'),
    (1, 'GL-LAB-02', 'Berry Wine', '#7A2841', 'Mate', 28000.00, 4, 5, '2027-06-20'),
    (2, 'GL-ROS-01', 'Peach Kiss', '#E58A7A', 'Satinado', 34000.00, 12, 4, '2027-09-10'),
    (3, 'GL-OJO-01', 'Obsidian Black', '#1C1A1D', 'Natural', 32000.00, 9, 4, '2027-05-30'),
    (4, 'GL-SKI-01', 'Pearl Nectar', '#F2D6B3', 'Gloss', 45000.00, 7, 3, '2027-10-01');

DELIMITER //

CREATE FUNCTION fn_porcentaje_descuento(p_puntos INT)
RETURNS DECIMAL(4,2)
DETERMINISTIC
BEGIN
    IF p_puntos >= 300 THEN
        RETURN 0.10;
    ELSEIF p_puntos >= 100 THEN
        RETURN 0.05;
    ELSE
        RETURN 0.00;
    END IF;
END //

CREATE PROCEDURE sp_actualizar_nivel_cliente(IN p_id_cliente INT)
BEGIN
    DECLARE v_puntos INT DEFAULT 0;

    SELECT puntos INTO v_puntos
    FROM clientes
    WHERE id_cliente = p_id_cliente;

    UPDATE clientes
    SET nivel = CASE
        WHEN v_puntos >= 300 THEN 'ORO'
        WHEN v_puntos >= 100 THEN 'PLATA'
        ELSE 'BRONCE'
    END
    WHERE id_cliente = p_id_cliente;
END //

CREATE TRIGGER trg_after_insert_detalle_venta
AFTER INSERT ON detalle_venta
FOR EACH ROW
BEGIN
    DECLARE v_stock_restante INT;
    DECLARE v_sku VARCHAR(40);
    DECLARE v_tono VARCHAR(60);
    DECLARE v_stock_min INT;

    UPDATE variantes_producto
    SET stock_actual = stock_actual - NEW.cantidad
    WHERE id_variante = NEW.id_variante;

    SELECT stock_actual, codigo_sku, tono, stock_minimo
    INTO v_stock_restante, v_sku, v_tono, v_stock_min
    FROM variantes_producto
    WHERE id_variante = NEW.id_variante;

    IF v_stock_restante <= v_stock_min THEN
        INSERT INTO alertas_stock (id_variante, mensaje, atendida)
        VALUES (
            NEW.id_variante,
            CONCAT('Alerta stock bajo en ', v_sku, ' (', v_tono, '): quedan ', v_stock_restante, ' unidades'),
            FALSE
        );
    END IF;
END //

DELIMITER ;

SET GLOBAL event_scheduler = ON;

CREATE EVENT IF NOT EXISTS evt_limpiar_alertas_antiguas
ON SCHEDULE EVERY 1 DAY
STARTS CURRENT_TIMESTAMP + INTERVAL 1 DAY
DO
    DELETE FROM alertas_stock
    WHERE atendida = TRUE
      AND fecha_alerta < (NOW() - INTERVAL 30 DAY);

-- =====================================================================
--  AMPLIACIÓN v2 (imágenes por tono, administradores, banner y ofertas)
--  · Instalación nueva: se ejecuta junto con todo el script.
--  · Si tu base ya existía: Hibernate (spring.jpa.hibernate.ddl-auto=update)
--    agrega al arrancar las tablas/columnas que le falten.
--  · El usuario admin inicial lo crea el backend con contraseña cifrada
--    (BCrypt) según application.properties: admin / GlowLab2026*
-- =====================================================================

ALTER TABLE variantes_producto
    ADD COLUMN imagen_url VARCHAR(500) NULL AFTER codigo_hex;

CREATE TABLE IF NOT EXISTS administradores (
    id_admin INT AUTO_INCREMENT PRIMARY KEY,
    usuario VARCHAR(40) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    nombre VARCHAR(100) NOT NULL,
    fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS banner_inicio (
    id_banner INT PRIMARY KEY,
    etiqueta VARCHAR(60),
    titulo VARCHAR(120) NOT NULL,
    subtitulo VARCHAR(255),
    texto_boton VARCHAR(40),
    enlace_boton VARCHAR(255),
    imagen_url VARCHAR(500),
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    fecha_actualizacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

INSERT IGNORE INTO banner_inicio (id_banner, etiqueta, titulo, subtitulo, texto_boton, enlace_boton, activo) VALUES
    (1, 'Temporada Girasol', 'Bienvenida a GlowLab',
     'Maquillaje cálido que ilumina tu día. Descubre tus tonos favoritos y suma puntos en cada compra.',
     'Ver catálogo', 'catalogo.html', TRUE);

CREATE TABLE IF NOT EXISTS ofertas (
    id_oferta INT AUTO_INCREMENT PRIMARY KEY,
    titulo VARCHAR(100) NOT NULL,
    mensaje VARCHAR(255) NOT NULL,
    enlace VARCHAR(255),
    activa BOOLEAN NOT NULL DEFAULT TRUE,
    fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO ofertas (titulo, mensaje, enlace, activa) VALUES
    ('🌻 Semana del Girasol', 'El Kit Top Ventas tiene 15% de descuento. ¡Agrégalo con un clic!', 'index.html#kit', TRUE),
    ('✨ Sube a nivel ORO', 'Con 300 puntos obtienes 10% de descuento en todas tus compras.', 'cliente.html', TRUE);


-- =====================================================================
--  AMPLIACIÓN v3 (foto/avatar de perfil, íconos de categoría,
--  pedidos con forma de pago, entrega y seguimiento)
--  · Si tu base ya existía, Hibernate agrega al arrancar lo que le falte.
-- =====================================================================

ALTER TABLE clientes
    ADD COLUMN avatar_url VARCHAR(500) NULL;

ALTER TABLE categorias
    ADD COLUMN icono VARCHAR(30) NOT NULL DEFAULT 'estrella';

UPDATE categorias SET icono = CASE nombre
    WHEN 'Labios' THEN 'labial'
    WHEN 'Rostro' THEN 'brocha'
    WHEN 'Ojos' THEN 'ojo'
    WHEN 'Skincare' THEN 'gota'
    ELSE 'estrella' END;

CREATE TABLE IF NOT EXISTS pedidos (
    id_pedido INT AUTO_INCREMENT PRIMARY KEY,
    id_venta INT NOT NULL UNIQUE,
    codigo_seguimiento VARCHAR(20) NOT NULL UNIQUE,
    metodo_pago VARCHAR(30) NOT NULL,
    detalle_pago VARCHAR(100),
    estado_pago ENUM('APROBADO', 'PENDIENTE', 'REEMBOLSADO') NOT NULL DEFAULT 'PENDIENTE',
    tipo_entrega ENUM('DOMICILIO', 'RECOGER') NOT NULL,
    direccion VARCHAR(150),
    ciudad VARCHAR(60),
    telefono VARCHAR(20),
    notas VARCHAR(255),
    estado ENUM('RECIBIDO', 'PREPARANDO', 'ENVIADO', 'ENTREGADO', 'CANCELADO') NOT NULL DEFAULT 'RECIBIDO',
    fecha_actualizacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_pedidos_venta FOREIGN KEY (id_venta) REFERENCES ventas(id_venta)
);

CREATE TABLE IF NOT EXISTS pedido_historial (
    id_historial INT AUTO_INCREMENT PRIMARY KEY,
    id_pedido INT NOT NULL,
    estado VARCHAR(20) NOT NULL,
    nota VARCHAR(255),
    fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_historial_pedido FOREIGN KEY (id_pedido) REFERENCES pedidos(id_pedido)
);


-- =====================================================================
--  AMPLIACIÓN v4 (contraseña del cliente, correo y alertas, ficha de producto,
--  compras sin registro, devoluciones, buzón de sugerencias y correos enviados)
--  · Si tu base ya existía, Hibernate agrega al arrancar lo que le falte.
--  · Los clientes de ejemplo no tienen contraseña: la crean la primera vez que ingresan.
-- =====================================================================

ALTER TABLE clientes
    ADD COLUMN password_hash VARCHAR(100) NULL,
    ADD COLUMN email VARCHAR(120) NULL,
    ADD COLUMN alertas_correo BOOLEAN NOT NULL DEFAULT TRUE;

UPDATE clientes SET email = contacto WHERE contacto LIKE '%@%';

-- Cliente técnico para las compras sin registro (no puede iniciar sesión)
INSERT IGNORE INTO clientes (codigo_unico, nombre, contacto, alertas_correo)
VALUES ('INVITADO', 'Compra sin registro', NULL, FALSE);

ALTER TABLE productos
    ADD COLUMN exclusivo BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN frase VARCHAR(160) NULL,
    ADD COLUMN beneficios VARCHAR(600) NULL,
    ADD COLUMN modo_uso VARCHAR(400) NULL;

UPDATE productos SET frase = '¿Quieres unos labios hidratados y con color? Este es tu labial indicado',
    beneficios = 'Color intenso desde la primera capa\nTextura aterciopelada que no reseca\nLarga duración: hasta 8 horas',
    modo_uso = 'Exfolia e hidrata tus labios\nDelinea el contorno con la punta del aplicador\nRellena desde el centro hacia afuera'
WHERE nombre = 'Labial Líquido Velvet';
UPDATE productos SET frase = 'Para unas mejillas frescas y luminosas, este rubor es perfecto',
    beneficios = 'Acabado natural y jugoso\nSe difumina fácilmente con los dedos\nColor modulable: de sutil a intenso',
    modo_uso = 'Aplica dos puntos en la parte alta de la mejilla\nDifumina hacia la sien con toques suaves\nAñade otra capa si quieres más color'
WHERE nombre = 'Rubor Líquido Dewy';
UPDATE productos SET frase = '¿Sueñas con pestañas largas y curvas? Esta máscara las levanta por ti',
    beneficios = 'Alarga y separa cada pestaña\nCurva que dura todo el día\nNo se corre ni deja grumos',
    modo_uso = 'Riza tus pestañas si lo deseas\nPasa el cepillo desde la raíz en zigzag\nAplica una segunda capa antes de que seque'
WHERE nombre = 'Máscara de Pestañas Lift';
UPDATE productos SET exclusivo = TRUE, frase = 'Para una piel más suave y radiante, este sérum es perfecto',
    beneficios = 'Hidratación profunda por 24 horas\nAporta luminosidad natural\nPrepara la piel para el maquillaje',
    modo_uso = 'Limpia y seca tu rostro\nAplica 2 o 3 gotas con las yemas de los dedos\nMasajea suavemente hasta absorber'
WHERE nombre = 'Sérum Iluminador Glow';
UPDATE productos SET frase = '¿Quieres labios jugosos con brillo de girasol? Este gloss es para ti',
    beneficios = 'Brillo espejo sin sensación pegajosa
Aceite de girasol que nutre y suaviza
Se usa solo o sobre tu labial favorito',
    modo_uso = 'Aplica una capa en el centro del labio inferior
Presiona los labios para repartir el brillo
Retoca durante el día cuando quieras'
WHERE nombre = 'Gloss Sunflower Shine';
UPDATE productos SET frase = 'Para una piel más suave y uniforme, esta base es perfecta',
    beneficios = 'Cobertura media que se siente ligera
Acabado natural tipo segunda piel
No obstruye los poros',
    modo_uso = 'Hidrata tu rostro antes de aplicar
Coloca pequeños puntos en frente, mejillas y mentón
Difumina hacia afuera con brocha o esponja húmeda'
WHERE nombre = 'Base Fluida Skin Silk';
UPDATE productos SET frase = '¿Quieres una mirada cálida y luminosa? Esta paleta lo tiene todo',
    beneficios = '9 tonos mate y metalizados combinables
Alta pigmentación que se difumina fácil
Looks de día y de noche en una sola paleta',
    modo_uso = 'Aplica un tono mate claro en todo el párpado
Marca la cuenca con un tono medio
Ilumina el centro con un metalizado dorado'
WHERE nombre = 'Paleta Girasol Dorado';
UPDATE productos SET frase = '¿Sueñas con un delineado perfecto? Esta punta fina lo hace por ti',
    beneficios = 'Punta ultrafina para trazos precisos
Resistente al agua y al sudor
Negro intenso que no se cuartea',
    modo_uso = 'Apoya el codo para tener pulso firme
Traza desde el centro hacia el extremo del ojo
Une con la línea del lagrimal en trazos cortos'
WHERE nombre = 'Delineador Precision Ink';
UPDATE productos SET frase = 'Para unos labios más suaves y protegidos, este bálsamo es perfecto',
    beneficios = 'Manteca de karité que repara los labios secos
Vitamina E antioxidante
Base ideal antes del labial',
    modo_uso = 'Aplica sobre los labios limpios
Úsalo antes de dormir para una reparación intensa
Reaplica las veces que necesites'
WHERE nombre = 'Bálsamo Labial Nutritivo';

ALTER TABLE pedidos
    ADD COLUMN nombre_contacto VARCHAR(100) NULL,
    ADD COLUMN email_contacto VARCHAR(120) NULL;

CREATE TABLE IF NOT EXISTS devoluciones (
    id_devolucion INT AUTO_INCREMENT PRIMARY KEY,
    id_pedido INT NOT NULL,
    id_cliente INT NOT NULL,
    motivo VARCHAR(60) NOT NULL,
    comentario VARCHAR(500),
    estado ENUM('SOLICITADA', 'APROBADA', 'RECHAZADA', 'REEMBOLSADA') NOT NULL DEFAULT 'SOLICITADA',
    respuesta VARCHAR(500),
    reingresado BOOLEAN NOT NULL DEFAULT FALSE,
    monto DECIMAL(10,2) NOT NULL DEFAULT 0,
    fecha_solicitud DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_respuesta DATETIME NULL,
    CONSTRAINT fk_devoluciones_pedido FOREIGN KEY (id_pedido) REFERENCES pedidos(id_pedido),
    CONSTRAINT fk_devoluciones_cliente FOREIGN KEY (id_cliente) REFERENCES clientes(id_cliente)
);

CREATE TABLE IF NOT EXISTS devolucion_items (
    id_item INT AUTO_INCREMENT PRIMARY KEY,
    id_devolucion INT NOT NULL,
    id_detalle INT NOT NULL,
    cantidad INT NOT NULL,
    CONSTRAINT fk_devitem_devolucion FOREIGN KEY (id_devolucion) REFERENCES devoluciones(id_devolucion),
    CONSTRAINT fk_devitem_detalle FOREIGN KEY (id_detalle) REFERENCES detalle_venta(id_detalle),
    CONSTRAINT chk_devitem_cantidad CHECK (cantidad > 0)
);

CREATE TABLE IF NOT EXISTS sugerencias (
    id_sugerencia INT AUTO_INCREMENT PRIMARY KEY,
    id_cliente INT NULL,
    nombre VARCHAR(100),
    email VARCHAR(120),
    tipo VARCHAR(20) NOT NULL,
    mensaje VARCHAR(1000) NOT NULL,
    calificacion INT NULL,
    estado ENUM('NUEVA', 'EN_REVISION', 'RESPONDIDA', 'ARCHIVADA') NOT NULL DEFAULT 'NUEVA',
    respuesta VARCHAR(1000),
    fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_respuesta DATETIME NULL,
    CONSTRAINT fk_sugerencias_cliente FOREIGN KEY (id_cliente) REFERENCES clientes(id_cliente),
    CONSTRAINT chk_sugerencia_calificacion CHECK (calificacion IS NULL OR calificacion BETWEEN 1 AND 5)
);

CREATE TABLE IF NOT EXISTS correos_enviados (
    id_correo INT AUTO_INCREMENT PRIMARY KEY,
    id_cliente INT NULL,
    id_variante INT NULL,
    tipo VARCHAR(30) NOT NULL,
    destinatario VARCHAR(120) NOT NULL,
    asunto VARCHAR(200) NOT NULL,
    cuerpo VARCHAR(2000) NOT NULL,
    estado VARCHAR(20) NOT NULL,
    fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_correos_cliente FOREIGN KEY (id_cliente) REFERENCES clientes(id_cliente),
    CONSTRAINT fk_correos_variante FOREIGN KEY (id_variante) REFERENCES variantes_producto(id_variante)
);

-- =====================================================================
--  AMPLIACIÓN v4 (código automático por categoría)
--  · Cada categoría tiene sus letras (prefijo) y un contador: al crear un
--    producto en "Uñas" recibe GL-UNA-01, luego GL-UNA-02...
--  · El contador sube DENTRO de la base de datos con
--    UPDATE categorias SET ultimo_codigo = ultimo_codigo + 1
--  · Si tu base ya existía, Hibernate agrega las columnas al arrancar.
-- =====================================================================

ALTER TABLE categorias
    ADD COLUMN prefijo VARCHAR(5) NULL UNIQUE,
    ADD COLUMN ultimo_codigo INT NOT NULL DEFAULT 0;

UPDATE categorias SET prefijo = CASE nombre
    WHEN 'Labios' THEN 'LAB'
    WHEN 'Rostro' THEN 'ROS'
    WHEN 'Ojos' THEN 'OJO'
    WHEN 'Skincare' THEN 'SKI'
    ELSE NULL END;

-- El contador arranca en el número más alto que ya se usó en cada categoría
UPDATE categorias c
SET c.ultimo_codigo = COALESCE((
    SELECT MAX(CAST(SUBSTRING_INDEX(v.codigo_sku, '-', -1) AS UNSIGNED))
    FROM variantes_producto v
    JOIN productos p ON p.id_producto = v.id_producto
    WHERE p.id_categoria = c.id_categoria
      AND v.codigo_sku LIKE CONCAT('GL-', c.prefijo, '-%')
), 0);
