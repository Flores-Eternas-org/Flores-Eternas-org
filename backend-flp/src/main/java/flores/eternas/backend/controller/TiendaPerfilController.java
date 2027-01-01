package flores.eternas.backend.controller;

import flores.eternas.backend.dto.PerfilDTO;
import flores.eternas.backend.dto.TiendaEstadoDTO;
import flores.eternas.backend.services.PerfilService;
import flores.eternas.backend.services.TiendaService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class TiendaPerfilController {

    private final TiendaService tiendaService;
    private final PerfilService perfilService;

    public TiendaPerfilController(TiendaService tiendaService, PerfilService perfilService) {
        this.tiendaService = tiendaService;
        this.perfilService = perfilService;
    }

    @GetMapping("/tienda/estado")
    public ResponseEntity<TiendaEstadoDTO> estadoPublico() {
        return ResponseEntity.ok(tiendaService.obtenerEstado());
    }

    @GetMapping("/admin/tienda/estado")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TiendaEstadoDTO> estadoAdmin() {
        return ResponseEntity.ok(tiendaService.obtenerEstado());
    }

    @PutMapping("/admin/tienda/estado")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TiendaEstadoDTO> cambiarEstado(@RequestBody Map<String, Object> body) {
        boolean activas = Boolean.TRUE.equals(body.get("ventasActivas"));
        String mensaje = body.get("mensajePausa") != null ? String.valueOf(body.get("mensajePausa")) : null;
        return ResponseEntity.ok(tiendaService.cambiarVentas(activas, mensaje));
    }

    @GetMapping("/admin/perfil")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PerfilDTO> obtenerPerfil() {
        return ResponseEntity.ok(perfilService.obtenerPerfil());
    }

    @PutMapping("/admin/perfil")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PerfilDTO> actualizarPerfil(@RequestBody Map<String, String> body) {
        return ResponseEntity.ok(perfilService.actualizarNombre(body.get("nombre")));
    }
}
