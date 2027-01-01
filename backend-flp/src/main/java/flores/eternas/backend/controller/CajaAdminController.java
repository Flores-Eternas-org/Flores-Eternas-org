package flores.eternas.backend.controller;

import flores.eternas.backend.dto.CajaDTO;
import flores.eternas.backend.services.CajaService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/admin/caja")
public class CajaAdminController {

    private final CajaService service;

    public CajaAdminController(CajaService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CajaDTO> obtener(
            @RequestParam(required = false) Integer anio,
            @RequestParam(required = false) Integer mes,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dia) {
        return ResponseEntity.ok(service.obtenerCaja(anio, mes, dia));
    }
}
