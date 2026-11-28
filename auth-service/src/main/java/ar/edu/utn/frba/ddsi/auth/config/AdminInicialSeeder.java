package ar.edu.utn.frba.ddsi.auth.config;

import ar.edu.utn.frba.ddsi.auth.models.entities.usuario.Perfil;
import ar.edu.utn.frba.ddsi.auth.models.entities.usuario.Rol;
import ar.edu.utn.frba.ddsi.auth.models.entities.usuario.Usuario;
import ar.edu.utn.frba.ddsi.auth.repositories.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// El alta pública no permite crear administradores, así que el primero tiene que
// existir desde el arranque. Si ya está en la base, no se toca.
@Component
public class AdminInicialSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(AdminInicialSeeder.class);

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final String nombreDeUsuario;
    private final String email;
    private final String contrasenia;

    public AdminInicialSeeder(UsuarioRepository usuarioRepository,
                              PasswordEncoder passwordEncoder,
                              @Value("${donatrack.admin.nombre-de-usuario}") String nombreDeUsuario,
                              @Value("${donatrack.admin.email}") String email,
                              @Value("${donatrack.admin.contrasenia}") String contrasenia) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.nombreDeUsuario = nombreDeUsuario;
        this.email = email;
        this.contrasenia = contrasenia;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (usuarioRepository.existsByNombreDeUsuario(Usuario.normalizarNombreDeUsuario(nombreDeUsuario))) {
            return;
        }
        Usuario admin = new Usuario(nombreDeUsuario, email, passwordEncoder.encode(contrasenia));
        admin.agregarPerfil(new Perfil(Rol.ADMIN, null));
        usuarioRepository.save(admin);
        log.info("Administrador inicial dado de alta: {}", nombreDeUsuario);
    }
}
