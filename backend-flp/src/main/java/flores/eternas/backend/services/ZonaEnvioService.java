package flores.eternas.backend.services;

import flores.eternas.backend.dto.ZonaEnvioDTO;
import flores.eternas.backend.exception.ValidacionException;
import flores.eternas.backend.model.ZonaEnvio;
import flores.eternas.backend.repository.ZonaEnvioRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class ZonaEnvioService {

    private final ZonaEnvioRepository repository;

    public ZonaEnvioService(ZonaEnvioRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<ZonaEnvioDTO> listarActivas(String ciudad) {
        String ciudadFiltro = (ciudad == null || ciudad.isBlank()) ? "Palmira" : ciudad.trim();
        return repository.findByCiudadIgnoreCaseAndActivoTrueOrderByBarrioAsc(ciudadFiltro)
                .stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ZonaEnvioDTO> listarTodas() {
        return repository.findAllByOrderByBarrioAsc().stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ZonaEnvio buscarActivaPorBarrio(String ciudad, String barrio) {
        if (barrio == null || barrio.isBlank()) {
            throw new ValidacionException("Debes seleccionar un barrio para la entrega a domicilio.");
        }
        ZonaEnvio zona = repository.findByCiudadIgnoreCaseAndBarrioIgnoreCase(ciudad, barrio.trim())
                .orElseThrow(() -> new ValidacionException("No cubrimos entregas a domicilio en el barrio: " + barrio));
        if (!zona.isActivo()) {
            throw new ValidacionException("Por el momento no hay domicilios disponibles para el barrio: " + barrio);
        }
        return zona;
    }

    public ZonaEnvioDTO crear(ZonaEnvioDTO dto) {
        validar(dto);
        if (repository.findByCiudadIgnoreCaseAndBarrioIgnoreCase(dto.getCiudad(), dto.getBarrio().trim()).isPresent()) {
            throw new ValidacionException("Ya existe una zona de envío para ese barrio");
        }
        ZonaEnvio entity = new ZonaEnvio();
        entity.setBarrio(dto.getBarrio().trim());
        entity.setCiudad(dto.getCiudad().trim());
        entity.setPrecioDomicilio(dto.getPrecioDomicilio().setScale(0, RoundingMode.HALF_UP));
        entity.setActivo(dto.isActivo());
        return toDTO(repository.save(entity));
    }

    public ZonaEnvioDTO actualizar(Long id, ZonaEnvioDTO dto) {
        ZonaEnvio entity = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Zona de envío no encontrada: " + id));
        validar(dto);
        repository.findByCiudadIgnoreCaseAndBarrioIgnoreCase(dto.getCiudad(), dto.getBarrio().trim())
                .ifPresent(otra -> {
                    if (!otra.getId().equals(id)) {
                        throw new ValidacionException("Ya existe una zona de envío para ese barrio");
                    }
                });
        entity.setBarrio(dto.getBarrio().trim());
        entity.setCiudad(dto.getCiudad().trim());
        entity.setPrecioDomicilio(dto.getPrecioDomicilio().setScale(0, RoundingMode.HALF_UP));
        entity.setActivo(dto.isActivo());
        return toDTO(repository.save(entity));
    }

    public void eliminar(Long id) {
        if (!repository.existsById(id)) {
            throw new EntityNotFoundException("Zona de envío no encontrada: " + id);
        }
        repository.deleteById(id);
    }

    private void validar(ZonaEnvioDTO dto) {
        if (dto == null || dto.getBarrio() == null || dto.getBarrio().isBlank()) {
            throw new ValidacionException("El barrio es obligatorio");
        }
        if (dto.getCiudad() == null || dto.getCiudad().isBlank()) {
            dto.setCiudad("Palmira");
        }
        if (dto.getPrecioDomicilio() == null || dto.getPrecioDomicilio().signum() < 0) {
            throw new ValidacionException("El precio del domicilio no puede ser negativo");
        }
    }

    private ZonaEnvioDTO toDTO(ZonaEnvio entity) {
        return new ZonaEnvioDTO(entity.getId(), entity.getBarrio(), entity.getCiudad(),
                entity.getPrecioDomicilio(), entity.isActivo());
    }
}
