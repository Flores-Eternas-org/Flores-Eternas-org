package flores.eternas.backend.services;

import flores.eternas.backend.dto.DescuentoDTO;
import flores.eternas.backend.dto.DomicilioGratisDTO;
import flores.eternas.backend.dto.PromocionesVigentesDTO;
import flores.eternas.backend.exception.ValidacionException;
import flores.eternas.backend.model.DescuentoGlobal;
import flores.eternas.backend.model.DomicilioGratis;
import flores.eternas.backend.repository.DescuentoGlobalRepository;
import flores.eternas.backend.repository.DomicilioGratisRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class PromocionService {

    private static final long MAX_DIAS_RANGO = 31;
    private static final String VERSION_POLITICA = "2027-01";

    private final DescuentoGlobalRepository descuentoRepository;
    private final DomicilioGratisRepository domicilioGratisRepository;

    public PromocionService(DescuentoGlobalRepository descuentoRepository,
                            DomicilioGratisRepository domicilioGratisRepository) {
        this.descuentoRepository = descuentoRepository;
        this.domicilioGratisRepository = domicilioGratisRepository;
    }

    public String getVersionPolitica() {
        return VERSION_POLITICA;
    }

    @Transactional(readOnly = true)
    public PromocionesVigentesDTO vigentes() {
        LocalDate hoy = LocalDate.now();
        DescuentoGlobal descuento = descuentoVigenteEntidad(hoy);
        DomicilioGratis domicilio = domicilioGratisVigenteEntidad(hoy);
        return new PromocionesVigentesDTO(
                descuento != null ? toDTO(descuento) : null,
                domicilio != null ? toDTO(domicilio) : null
        );
    }

    @Transactional(readOnly = true)
    public DescuentoGlobal descuentoVigenteEntidad(LocalDate fecha) {
        return descuentoRepository
                .findFirstByActivoTrueAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqualOrderByIdDesc(fecha, fecha)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public DomicilioGratis domicilioGratisVigenteEntidad(LocalDate fecha) {
        return domicilioGratisRepository
                .findFirstByActivoTrueAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqualOrderByIdDesc(fecha, fecha)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public List<DescuentoDTO> listarDescuentos() {
        return descuentoRepository.findAllByOrderByFechaInicioDescIdDesc()
                .stream().map(this::toDTO).collect(Collectors.toList());
    }

    public DescuentoDTO crearDescuento(DescuentoDTO dto) {
        validarDescuento(dto);
        validarSolapamientoDescuento(dto, null);
        DescuentoGlobal entity = new DescuentoGlobal();
        entity.setPorcentaje(dto.getPorcentaje().setScale(2, RoundingMode.HALF_UP));
        entity.setFechaInicio(dto.getFechaInicio());
        entity.setFechaFin(dto.getFechaFin());
        entity.setActivo(dto.isActivo());
        entity.setDescripcion(dto.getDescripcion());
        entity.setFechaCreacion(LocalDateTime.now());
        return toDTO(descuentoRepository.save(entity));
    }

    public DescuentoDTO actualizarDescuento(Long id, DescuentoDTO dto) {
        DescuentoGlobal entity = descuentoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Descuento no encontrado: " + id));
        validarDescuento(dto);
        validarSolapamientoDescuento(dto, id);
        entity.setPorcentaje(dto.getPorcentaje().setScale(2, RoundingMode.HALF_UP));
        entity.setFechaInicio(dto.getFechaInicio());
        entity.setFechaFin(dto.getFechaFin());
        entity.setActivo(dto.isActivo());
        entity.setDescripcion(dto.getDescripcion());
        return toDTO(descuentoRepository.save(entity));
    }

    public void eliminarDescuento(Long id) {
        if (!descuentoRepository.existsById(id)) {
            throw new EntityNotFoundException("Descuento no encontrado: " + id);
        }
        descuentoRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<DomicilioGratisDTO> listarDomiciliosGratis() {
        return domicilioGratisRepository.findAllByOrderByFechaInicioDescIdDesc()
                .stream().map(this::toDTO).collect(Collectors.toList());
    }

    public DomicilioGratisDTO crearDomicilioGratis(DomicilioGratisDTO dto) {
        validarRangoFechas(dto.getFechaInicio(), dto.getFechaFin());
        validarSolapamientoDomicilio(dto, null);
        DomicilioGratis entity = new DomicilioGratis();
        entity.setFechaInicio(dto.getFechaInicio());
        entity.setFechaFin(dto.getFechaFin());
        entity.setActivo(dto.isActivo());
        entity.setDescripcion(dto.getDescripcion());
        entity.setFechaCreacion(LocalDateTime.now());
        return toDTO(domicilioGratisRepository.save(entity));
    }

    public DomicilioGratisDTO actualizarDomicilioGratis(Long id, DomicilioGratisDTO dto) {
        DomicilioGratis entity = domicilioGratisRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Domicilio gratis no encontrado: " + id));
        validarRangoFechas(dto.getFechaInicio(), dto.getFechaFin());
        validarSolapamientoDomicilio(dto, id);
        entity.setFechaInicio(dto.getFechaInicio());
        entity.setFechaFin(dto.getFechaFin());
        entity.setActivo(dto.isActivo());
        entity.setDescripcion(dto.getDescripcion());
        return toDTO(domicilioGratisRepository.save(entity));
    }

    public void eliminarDomicilioGratis(Long id) {
        if (!domicilioGratisRepository.existsById(id)) {
            throw new EntityNotFoundException("Domicilio gratis no encontrado: " + id);
        }
        domicilioGratisRepository.deleteById(id);
    }

    private void validarDescuento(DescuentoDTO dto) {
        if (dto == null) {
            throw new ValidacionException("Datos del descuento obligatorios");
        }
        if (dto.getPorcentaje() == null || dto.getPorcentaje().signum() <= 0
                || dto.getPorcentaje().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new ValidacionException("El porcentaje debe estar entre 0 y 100");
        }
        validarRangoFechas(dto.getFechaInicio(), dto.getFechaFin());
    }

    private void validarRangoFechas(LocalDate inicio, LocalDate fin) {
        if (inicio == null || fin == null) {
            throw new ValidacionException("El rango de fechas es obligatorio");
        }
        if (fin.isBefore(inicio)) {
            throw new ValidacionException("La fecha final no puede ser anterior a la fecha inicial");
        }
        long dias = ChronoUnit.DAYS.between(inicio, fin) + 1;
        if (dias > MAX_DIAS_RANGO) {
            throw new ValidacionException("El rango máximo permitido es de un mes (31 días)");
        }
    }

    private void validarSolapamientoDescuento(DescuentoDTO dto, Long idActual) {
        if (!dto.isActivo()) {
            return;
        }
        for (DescuentoGlobal otro : descuentoRepository.findByActivoTrue()) {
            if (idActual != null && idActual.equals(otro.getId())) {
                continue;
            }
            boolean solapa = !dto.getFechaFin().isBefore(otro.getFechaInicio())
                    && !dto.getFechaInicio().isAfter(otro.getFechaFin());
            if (solapa) {
                throw new ValidacionException("Ya existe un descuento activo en ese rango de fechas. Desactívalo primero.");
            }
        }
    }

    private void validarSolapamientoDomicilio(DomicilioGratisDTO dto, Long idActual) {
        if (!dto.isActivo()) {
            return;
        }
        for (DomicilioGratis otro : domicilioGratisRepository.findByActivoTrue()) {
            if (idActual != null && idActual.equals(otro.getId())) {
                continue;
            }
            boolean solapa = !dto.getFechaFin().isBefore(otro.getFechaInicio())
                    && !dto.getFechaInicio().isAfter(otro.getFechaFin());
            if (solapa) {
                throw new ValidacionException("Ya existe un domicilio gratis activo en ese rango de fechas. Desactívalo primero.");
            }
        }
    }

    private DescuentoDTO toDTO(DescuentoGlobal entity) {
        return new DescuentoDTO(entity.getId(), entity.getPorcentaje(), entity.getFechaInicio(),
                entity.getFechaFin(), entity.isActivo(), entity.getDescripcion());
    }

    private DomicilioGratisDTO toDTO(DomicilioGratis entity) {
        return new DomicilioGratisDTO(entity.getId(), entity.getFechaInicio(), entity.getFechaFin(),
                entity.isActivo(), entity.getDescripcion());
    }
}
