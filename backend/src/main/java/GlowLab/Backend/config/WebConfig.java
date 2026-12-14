package GlowLab.Backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Configuración web: sirve en /uploads/** las imágenes de productos y del banner subidas por el admin.
 * La protección de rutas y el CORS están en SecurityConfig.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final String carpetaUploads;

    public WebConfig(@Value("${glowlab.uploads.carpeta}") String carpetaUploads) {
        this.carpetaUploads = carpetaUploads;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        try {
            Path carpeta = Paths.get(carpetaUploads).toAbsolutePath();
            Files.createDirectories(carpeta);
            String ubicacion = carpeta.toUri().toString();
            if (!ubicacion.endsWith("/")) ubicacion += "/";
            registry.addResourceHandler("/uploads/**").addResourceLocations(ubicacion);
        } catch (IOException e) {
            System.err.println("No se pudo preparar la carpeta de imágenes: " + e.getMessage());
        }
    }
}
