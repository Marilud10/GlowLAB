package GlowLab.Backend.util;

import GlowLab.Backend.exception.InvalidDataException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Utilidades para leer y escribir archivos .txt.
 *  - Lectura con BufferedReader (importar catálogo).
 *  - Escritura con BufferedWriter (comprobantes, reportes y log de alertas).
 *  - Guardado de imágenes de productos y banner subidas por el admin.
 */
@Component
public class ArchivoTxtUtil {

    /** Una fila del archivo de catálogo ya separada y convertida a tipos Java. */
    public record FilaCatalogo(int numeroLinea, String marca, String categoria, String producto, String descripcion,
                               String sku, String tono, String codigoHex, String acabado, BigDecimal precio,
                               int stockActual, int stockMinimo, LocalDate fechaVencimiento, String imagenUrl) {
    }

    /** Resultado de leer el archivo: filas válidas + mensajes de error por línea. */
    public record LecturaCatalogo(List<FilaCatalogo> filas, List<String> errores) {
    }

    private static final int COLUMNAS = 12;            // la columna 13 (imagen_url) es opcional
    private static final long MAX_IMAGEN = 3 * 1024 * 1024; // 3 MB
    private static final Map<String, String> TIPOS_IMAGEN = Map.of(
            "image/jpeg", ".jpg", "image/png", ".png", "image/webp", ".webp", "image/gif", ".gif");

    private final Path carpetaReportes;
    private final Path carpetaUploads;

    public ArchivoTxtUtil(@Value("${glowlab.reportes.carpeta:reportes}") String carpeta,
                          @Value("${glowlab.uploads.carpeta:uploads}") String uploads) {
        this.carpetaReportes = Paths.get(carpeta).toAbsolutePath();
        this.carpetaUploads = Paths.get(uploads).toAbsolutePath();
    }

    // =====================================================================
    //  LECTURA (BufferedReader)
    // =====================================================================

    /**
     * Lee un catálogo con formato:
     * marca|categoria|producto|descripcion|sku|tono|hex|acabado|precio|stock|stock_min|AAAA-MM-DD[|imagen_url]
     */
    public LecturaCatalogo leerCatalogo(InputStream entrada) {
        List<FilaCatalogo> filas = new ArrayList<>();
        List<String> errores = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(entrada, StandardCharsets.UTF_8))) {
            String linea;
            int numero = 0;
            while ((linea = reader.readLine()) != null) {
                numero++;
                linea = linea.replace("﻿", "").trim(); // quita BOM y espacios
                if (linea.isEmpty() || linea.startsWith("#")) {
                    continue;
                }
                String[] p = linea.split("\\|", -1);
                if (p.length != COLUMNAS && p.length != COLUMNAS + 1) {
                    errores.add("Línea " + numero + ": se esperaban " + COLUMNAS + " o " + (COLUMNAS + 1)
                            + " columnas y hay " + p.length);
                    continue;
                }
                try {
                    String hex = p[6].trim();
                    if (!hex.matches("#[0-9A-Fa-f]{6}")) {
                        throw new InvalidDataException("código hex inválido '" + hex + "'");
                    }
                    filas.add(new FilaCatalogo(numero,
                            p[0].trim(), p[1].trim(), p[2].trim(), p[3].trim(), p[4].trim().toUpperCase(),
                            p[5].trim(), hex.toUpperCase(), p[7].trim(),
                            new BigDecimal(p[8].trim()),
                            Integer.parseInt(p[9].trim()),
                            Integer.parseInt(p[10].trim()),
                            LocalDate.parse(p[11].trim()),
                            p.length > COLUMNAS && !p[12].isBlank() ? p[12].trim() : null));
                } catch (Exception e) {
                    errores.add("Línea " + numero + ": datos inválidos (" + e.getMessage() + ")");
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el archivo", e);
        }
        return new LecturaCatalogo(filas, errores);
    }

    // =====================================================================
    //  ESCRITURA (BufferedWriter)
    // =====================================================================

    /** Crea (o reemplaza) un archivo .txt en la carpeta de reportes con las líneas dadas. */
    public Path escribirArchivo(String nombreArchivo, List<String> lineas) {
        try {
            Files.createDirectories(carpetaReportes);
            Path destino = carpetaReportes.resolve(nombreArchivo);
            Files.createDirectories(destino.getParent());
            try (BufferedWriter writer = Files.newBufferedWriter(destino, StandardCharsets.UTF_8)) {
                for (String linea : lineas) {
                    writer.write(linea);
                    writer.newLine();
                }
            }
            return destino;
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo escribir " + nombreArchivo, e);
        }
    }

    /** Agrega una línea al final de un archivo (lo crea si no existe). Usado para el log de alertas. */
    public synchronized void agregarLinea(String nombreArchivo, String linea) {
        try {
            Files.createDirectories(carpetaReportes);
            Path destino = carpetaReportes.resolve(nombreArchivo);
            try (BufferedWriter writer = Files.newBufferedWriter(destino, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
                writer.write(linea);
                writer.newLine();
            }
        } catch (IOException e) {
            System.err.println("No se pudo escribir en " + nombreArchivo + ": " + e.getMessage());
        }
    }

    // =====================================================================
    //  IMÁGENES
    // =====================================================================

    /**
     * Guarda una imagen subida (jpg, png, webp o gif, máx. 3 MB) con un nombre aleatorio
     * y devuelve la ruta pública: /uploads/nombre.ext
     */
    public String guardarImagen(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new InvalidDataException("Selecciona una imagen.");
        }
        if (archivo.getSize() > MAX_IMAGEN) {
            throw new InvalidDataException("La imagen pesa más de 3 MB. Usa una más liviana.");
        }
        String extension = TIPOS_IMAGEN.get(String.valueOf(archivo.getContentType()).toLowerCase());
        if (extension == null) {
            throw new InvalidDataException("Formato no permitido. Usa JPG, PNG, WEBP o GIF.");
        }
        try {
            Files.createDirectories(carpetaUploads);
            String nombre = UUID.randomUUID().toString().replace("-", "") + extension;
            try (InputStream in = archivo.getInputStream()) {
                Files.copy(in, carpetaUploads.resolve(nombre));
            }
            return "/uploads/" + nombre;
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar la imagen", e);
        }
    }

    // =====================================================================
    //  Formato
    // =====================================================================

    /** Formatea un valor como pesos colombianos: $ 28.000 */
    public static String moneda(Object valor) {
        BigDecimal numero = valor instanceof BigDecimal b ? b : new BigDecimal(String.valueOf(valor));
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CO"));
        nf.setMaximumFractionDigits(0);
        return "$ " + nf.format(numero);
    }

    /** Rellena un texto a la derecha para alinear columnas en el .txt */
    public static String col(Object texto, int ancho) {
        String s = String.valueOf(texto);
        if (s.length() >= ancho) s = s.substring(0, ancho - 2) + "…"; // deja al menos un espacio de separación
        return String.format("%-" + ancho + "s", s);
    }

    public static String linea(char c, int largo) {
        return String.valueOf(c).repeat(largo);
    }

    public Path getCarpetaReportes() {
        return carpetaReportes;
    }
}
