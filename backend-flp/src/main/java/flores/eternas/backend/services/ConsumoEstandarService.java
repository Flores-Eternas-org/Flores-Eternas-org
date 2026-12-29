package flores.eternas.backend.services;

import flores.eternas.backend.dto.ConsumoEstandarDTO;
import flores.eternas.backend.exception.ValidacionException;
import flores.eternas.backend.model.ConsumoEstandar;
import flores.eternas.backend.model.Inventario;
import flores.eternas.backend.model.Ramo;
import flores.eternas.backend.model.enums.Estado;
import flores.eternas.backend.model.enums.TipoInsumo;
import flores.eternas.backend.model.enums.UnidadMedida;
import flores.eternas.backend.repository.ConsumoEstandarRepository;
import flores.eternas.backend.repository.InventarioRepository;
import flores.eternas.backend.repository.RamoRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Administra los insumos que consume cada ramo de catalogo y calcula los insumos
 * requeridos por pedido. Los ramos personalizados solo descuentan sus adiciones.
 * @author santiago
 */
@Service
public class ConsumoEstandarService {

    private static final int MAX_DECIMALES = 3;

    private final ConsumoEstandarRepository consumoRepository;
    private final InventarioRepository inventarioRepository;
    private final RamoRepository ramoRepository;

    public ConsumoEstandarService(ConsumoEstandarRepository consumoRepository,
                                  InventarioRepository inventarioRepository,
                                  RamoRepository ramoRepository) {
        this.consumoRepository = consumoRepository;
        this.inventarioRepository = inventarioRepository;
        this.ramoRepository = ramoRepository;
    }

    @Transactional(readOnly = true)
    public List<ConsumoEstandarDTO> listar(String ambitoTexto, Long referenciaId) {
        if (ambitoTexto == null || ambitoTexto.isBlank()) {
            return consumoRepository.findByActivoTrue().stream()
                    .filter(r -> r.getRamo() != null)
                    .map(this::toDTO)
                    .toList();
        }
        if (!"RAMO".equalsIgnoreCase(ambitoTexto.trim())) {
            throw new ValidacionException("Solo se manejan insumos de ramos de catalogo");
        }
        if (referenciaId == null) {
            throw new ValidacionException("La referencia del ramo es obligatoria");
        }
        return consumoRepository.findByActivoTrueAndRamoId(referenciaId).stream()
                .map(this::toDTO)
                .toList();
    }

    @Transactional
    public List<ConsumoEstandarDTO> reemplazar(String ambitoTexto, Long referenciaId,
                                               List<ConsumoEstandarDTO.ReglaRequest> reglas) {
        if (ambitoTexto == null || !"RAMO".equalsIgnoreCase(ambitoTexto.trim())) {
            throw new ValidacionException("Solo se manejan insumos de ramos de catalogo");
        }
        if (referenciaId == null) {
            throw new ValidacionException("La referencia del ramo es obligatoria");
        }
        Ramo ramo = ramoRepository.findById(referenciaId)
                .orElseThrow(() -> new EntityNotFoundException("Ramo no encontrado: " + referenciaId));

        List<ConsumoEstandar> existentes = consumoRepository.findByRamoId(referenciaId);
        consumoRepository.deleteAll(existentes);

        List<ConsumoEstandarDTO.ReglaRequest> solicitadas = reglas != null ? reglas : List.of();
        Set<Long> insumosVistos = new HashSet<>();
        List<ConsumoEstandar> nuevas = new ArrayList<>();
        for (ConsumoEstandarDTO.ReglaRequest regla : solicitadas) {
            if (regla == null || regla.getInventarioInsumoId() == null) {
                throw new ValidacionException("Cada insumo debe ser valido");
            }
            if (!insumosVistos.add(regla.getInventarioInsumoId())) {
                throw new ValidacionException("No se puede repetir el mismo insumo");
            }
            BigDecimal cantidad = regla.getCantidad();
            if (cantidad == null || cantidad.signum() <= 0) {
                throw new ValidacionException("La cantidad de cada insumo debe ser mayor a cero");
            }
            Inventario insumo = inventarioRepository.findById(regla.getInventarioInsumoId())
                    .orElseThrow(() -> new EntityNotFoundException("Insumo no encontrado: " + regla.getInventarioInsumoId()));
            if (insumo.getEstado() != Estado.DISPONIBLE) {
                throw new ValidacionException("El insumo " + insumo.getNombreInventario() + " no esta disponible");
            }
            if (insumo.getTipo() != TipoInsumo.INSUMO) {
                throw new ValidacionException("Solo los insumos de tipo Insumo pueden usarse en un ramo");
            }
            validarCantidad(cantidad, insumo.getUnidadMedida());

            ConsumoEstandar nueva = new ConsumoEstandar();
            nueva.setInventarioInsumo(insumo);
            nueva.setTipoFlor(null);
            nueva.setRamo(ramo);
            nueva.setInventarioAdicion(null);
            nueva.setBasePersonalizado(false);
            nueva.setCantidad(cantidad);
            nueva.setDescripcion(regla.getDescripcion());
            nueva.setActivo(true);
            nuevas.add(nueva);
        }

        List<ConsumoEstandar> guardadas = consumoRepository.saveAll(nuevas);
        return guardadas.stream().map(this::toDTO).toList();
    }

    /**
     * Calcula los insumos fijos requeridos para vender un ramo de catalogo.
     * @author santiago
     */
    @Transactional(readOnly = true)
    public Map<Long, BigDecimal> calcularConsumoRamo(Long ramoId, int cantidadRamos) {
        if (cantidadRamos <= 0) {
            throw new ValidacionException("La cantidad de ramos debe ser mayor a cero");
        }
        if (!ramoRepository.existsById(ramoId)) {
            throw new EntityNotFoundException("Ramo no encontrado: " + ramoId);
        }
        BigDecimal factor = BigDecimal.valueOf(cantidadRamos);
        Map<Long, BigDecimal> resultado = new LinkedHashMap<>();
        for (ConsumoEstandar regla : consumoRepository.findByActivoTrueAndRamoId(ramoId)) {
            acumular(resultado, regla.getInventarioInsumo().getId(), regla.getCantidad().multiply(factor));
        }
        return resultado;
    }

    /**
     * Un ramo personalizado solo consume las adiciones elegidas, una unidad por cada adicion.
     * @author santiago
     */
    @Transactional(readOnly = true)
    public Map<Long, BigDecimal> calcularConsumoPersonalizado(Map<Long, Integer> cantidadesPorTipoFlor,
                                                               Map<Long, Integer> cantidadesPorAdicion,
                                                               int cantidadRamosPersonalizados) {
        if (cantidadRamosPersonalizados <= 0) {
            throw new ValidacionException("La cantidad de ramos debe ser mayor a cero");
        }
        BigDecimal factor = BigDecimal.valueOf(cantidadRamosPersonalizados);
        Map<Long, BigDecimal> resultado = new LinkedHashMap<>();
        if (cantidadesPorAdicion != null) {
            for (Map.Entry<Long, Integer> entrada : cantidadesPorAdicion.entrySet()) {
                if (entrada.getValue() != null && entrada.getValue() > 0) {
                    acumular(resultado, entrada.getKey(),
                            BigDecimal.valueOf(entrada.getValue()).multiply(factor));
                }
            }
        }
        return resultado;
    }

    /**
     * Cada adicion descuenta su propio stock uno a uno.
     * @author santiago
     */
    @Transactional(readOnly = true)
    public Map<Long, BigDecimal> calcularConsumoAdicion(Long inventarioId, int cantidadAdiciones) {
        if (cantidadAdiciones <= 0) {
            throw new ValidacionException("La cantidad de adiciones debe ser mayor a cero");
        }
        Map<Long, BigDecimal> resultado = new LinkedHashMap<>();
        acumular(resultado, inventarioId, BigDecimal.valueOf(cantidadAdiciones));
        return resultado;
    }

    @Transactional(readOnly = true)
    public boolean tieneRecetaAdicion(Long adicionId) {
        return false;
    }

    /**
     * Indica si un insumo se usa como insumo fijo de algun ramo de catalogo.
     * @author santiago
     */
    @Transactional(readOnly = true)
    public boolean tieneRecetasActivas(Long inventarioId) {
        return consumoRepository.existsByActivoTrueAndInventarioInsumoId(inventarioId);
    }

    private void acumular(Map<Long, BigDecimal> resultado, Long insumoId, BigDecimal cantidad) {
        resultado.merge(insumoId, cantidad, BigDecimal::add);
    }

    private void validarCantidad(BigDecimal cantidad, UnidadMedida unidad) {
        int decimales = cantidad.stripTrailingZeros().scale();
        if (!unidad.permiteDecimales() && decimales > 0) {
            throw new ValidacionException("La unidad " + unidad + " solo admite cantidades enteras");
        }
        if (decimales > MAX_DECIMALES) {
            throw new ValidacionException("La cantidad admite como maximo " + MAX_DECIMALES + " decimales");
        }
    }

    private ConsumoEstandarDTO toDTO(ConsumoEstandar regla) {
        Inventario insumo = regla.getInventarioInsumo();
        return new ConsumoEstandarDTO(
                regla.getId(),
                insumo != null ? insumo.getId() : null,
                insumo != null ? insumo.getNombreInventario() : null,
                insumo != null ? insumo.getUnidadMedida() : null,
                regla.getTipoFlor() != null ? regla.getTipoFlor().getId() : null,
                regla.getRamo() != null ? regla.getRamo().getId() : null,
                regla.getInventarioAdicion() != null ? regla.getInventarioAdicion().getId() : null,
                regla.getBasePersonalizado(),
                regla.getCantidad(),
                regla.getDescripcion(),
                regla.getActivo()
        );
    }
}
