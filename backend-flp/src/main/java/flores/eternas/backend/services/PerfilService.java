package flores.eternas.backend.services;

import flores.eternas.backend.dto.PerfilDTO;
import flores.eternas.backend.exception.ValidacionException;
import flores.eternas.backend.model.Persona;
import flores.eternas.backend.model.Usuario;
import flores.eternas.backend.repository.PersonaRepository;
import flores.eternas.backend.repository.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PerfilService {

    private final UsuarioRepository usuarioRepository;
    private final PersonaRepository personaRepository;

    public PerfilService(UsuarioRepository usuarioRepository, PersonaRepository personaRepository) {
        this.usuarioRepository = usuarioRepository;
        this.personaRepository = personaRepository;
    }

    @Transactional(readOnly = true)
    public PerfilDTO obtenerPerfil() {
        Usuario usuario = usuarioActual();
        String nombre = usuario.getPersona() != null ? usuario.getPersona().getNombreCliente() : "";
        return new PerfilDTO(nombre, usuario.getCorreoElectronico(), usuario.getRol().name());
    }

    public PerfilDTO actualizarNombre(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new ValidacionException("El nombre es obligatorio");
        }
        String limpio = nombre.trim().replaceAll("\\s+", " ");
        if (!limpio.matches("^[a-zA-ZáéíóúÁÉÍÓÚñÑ\\s]+$")) {
            throw new ValidacionException("El nombre solo admite letras y espacios");
        }
        if (limpio.length() > 100) {
            throw new ValidacionException("El nombre es demasiado largo");
        }
        Usuario usuario = usuarioActual();
        Persona persona = usuario.getPersona();
        if (persona == null) {
            persona = new Persona();
            persona.setNombreCliente(limpio);
            persona = personaRepository.save(persona);
            usuario.setPersona(persona);
        } else {
            persona.setNombreCliente(limpio);
            persona = personaRepository.save(persona);
        }
        usuarioRepository.save(usuario);
        return new PerfilDTO(persona.getNombreCliente(), usuario.getCorreoElectronico(), usuario.getRol().name());
    }

    private Usuario usuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) {
            throw new EntityNotFoundException("Usuario autenticado no encontrado");
        }
        return usuarioRepository.findByCorreoElectronico(auth.getName())
                .orElseThrow(() -> new EntityNotFoundException("Usuario no encontrado"));
    }
}
