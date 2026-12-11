package com.vitralux.config;

import com.vitralux.domain.Rol;
import com.vitralux.repository.UsuarioRepository;
import com.vitralux.service.UsuarioService;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;

@Configuration
@Profile("demo")
public class DatosDemoConfig {

    @Bean
    public ApplicationRunner crearUsuariosDemo(UsuarioService usuarios,
                                               UsuarioRepository repositorio,
                                               Environment entorno) {
        return argumentos -> {
            String clave = entorno.getProperty("VITRALUX_DEMO_PASSWORD");
            if (clave == null || clave.isBlank()) {
                throw new IllegalArgumentException("Definí VITRALUX_DEMO_PASSWORD para iniciar el perfil demo.");
            }
            for (Rol rol : Rol.values()) {
                String correo = "demo." + rol.name().toLowerCase(java.util.Locale.ROOT) + "@vitralux.local";
                if (repositorio.findByCorreo(correo).isEmpty()) {
                    usuarios.registrar("Demo " + rol.getEtiqueta(), correo, clave, rol);
                }
            }
        };
    }
}
