package flores.eternas.backend.services;

import flores.eternas.backend.dto.ConsumoEstandarDTO;
import flores.eternas.backend.exception.ValidacionException;
import flores.eternas.backend.model.ConsumoEstandar;
import flores.eternas.backend.model.DetalleRamo;
import flores.eternas.backend.model.Inventario;
import flores.eternas.backend.model.Ramo;
import flores.eternas.backend.model.TipoFlor;
import flores.eternas.backend.model.enums.AmbitoConsumo;
import flores.eternas.backend.model.enums.Estado;
import flores.eternas.backend.model.enums.UnidadMedida;
import flores.eternas.backend.repository.ConsumoEstandarRepository;
import flores.eternas.backend.repository.InventarioRepository;
import flores.eternas.backend.repository.RamoRepository;
import flores.eternas.backend.repository.TipoFlorRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Administra las recetas de consumo de insumos y calcula los insumos requeridos por pedido.
 * @author santiago
 */
@Service
public class ConsumoEstandarService {

    private static final int MAX_DECIMALES = 3;

    private final ConsumoEstandarRepository consumoRepository;
    private final InventarioRepository inventarioRepository;
    private final TipoFlorRepository tipoFlorRepository;
    private final RamoRepository ramoRepository;

    public ConsumoEstandarService(ConsumoEstandarRepository consumoRepository,
                                  InventarioRepository inventarioRepository,
                                  TipoFlorRepository tipoFlorRepository,
                                  RamoRepository ramoRepository) {
        this.consumoRepository = consumoRepository;
        this.inventarioRepository = inventarioRepository;
        this.tipoFlorRepository = tipoFlorRepository;
        this.ramoRepository = ramoRepository;
    }

    @Transactional(readOnly = true)
    public List<ConsumoEstandarDTO> listar(String ambitoTexto, Long referenciaId) {
        if (ambitoTexto == null || ambitoTexto.isBlank()) {
            return consumoRepository.findByActivoTrue().stream()
                    .map(this::toDTO)
                    .toList();
        }
        Ambito ambito = resolverAmbito(ambitoTexto, referenciaId, true);
        List<ConsumoEstandar> reglas = switch (ambito.tipo()) {
            case FLOR -> consumoRepository.findByActivoTrueAndTipoFlorId(ambito.referenciaId());
            case RAMO -> consumoRepository.findByActivoTrueAndRamoId(ambito.referenciaId());
            case ADICION -> consumoRepository.findByActivoTrueAndInventarioAdicionId(ambito.referenciaId());
            case BASE_PERSONALIZADO -> consumoRepository.findByActivoTrueAndBasePersonalizadoTrue();
        };
        return reglas.stream().map(this::toDTO).toList();
    }

    @Transactional
    public List<ConsumoEstandarDTO> reemplazar(String ambitoTexto, Long referenciaId,
                                               List<ConsumoEstandarDTO.ReglaRequest> reglas) {
        Ambito ambito = resolverAmbito(ambitoTexto, referenciaId, true);
        List<ConsumoEstandarDTO.ReglaRequest> solicitadas = reglas != null ? reglas : List.of();

        TipoFlor tipoFlor = null;
        Ramo ramo = null;
        Inventario adicion = null;
        List<ConsumoEstandar> existentes;
        switch (ambito.tipo()) {
            case FLOR -> {
                tipoFlor = tipoFlorRepository.findById(ambito.referenciaId())
                        .orElseThrow(() -> new EntityNotFoundException("Tipo de flor no encontrado: " + ambito.referenciaId()));
                existentes = consumoRepository.findByTipoFlorId(ambito.referenciaId());
            }
            case RAMO -> {
                ramo = ramoRepository.findById(ambito.referenciaId())
                        .orElseThrow(() -> new EntityNotFoundException("Ramo no encontrado: " + ambito.referenciaId()));
                existentes = consumoRepository.findByRamoId(ambito.referenciaId());
            }
            case ADICION -> {
                adicion = inventarioRepository.findById(ambito.referenciaId())
                        .orElseThrow(() -> new EntityNotFoundException("Insumo no encontrado: " + ambito.referenciaId()));
                existentes = consumoRepository.findByInventarioAdicionId(ambito.referenciaId());
            }
            default -> existentes = consumoRepository.findByBasePersonalizadoTrue();
        }

        consumoRepository.deleteAll(existentes);

        Set<Long> insumosVistos = new HashSet<>();
        List<ConsumoEstandar> nuevas = new ArrayList<>();
        for (ConsumoEstandarDTO.ReglaRequest regla : solicitadas) {
            if (regla == null || regla.getInventarioInsumoId() == null) {
                throw new ValidacionException("Cada regla debe indicar un insumo válido");
            }
            if (!insumosVistos.add(regla.getInventarioInsumoId())) {
                throw new ValidacionException("No se puede repetir el mismo insumo en una receta");
            }
            BigDecimal cantidad = regla.getCantidad();
            if (cantidad == null || cantidad.signum() <= 0) {
                throw new ValidacionException("La cantidad de cada insumo debe ser mayor a cero");
            }
            if (ambito.tipo() == AmbitoConsumo.ADICION
                    && ambito.referenciaId().equals(regla.getInventarioInsumoId())) {
                throw new ValidacionException("Una adición no puede consumirse a sí misma en su receta");
            }

            Inventario insumo = inventarioRepository.findById(regla.getInventarioInsumoId())
                    .orElseThrow(() -> new EntityNotFoundException("Insumo no encontrado: " + regla.getInventarioInsumoId()));
            if (insumo.getEstado() != Estado.DISPONIBLE) {
                throw new ValidacionException("El insumo " + insumo.getNombreInventario() + " no está disponible");
            }
            validarCantidad(cantidad, insumo.getUnidadMedida());

            ConsumoEstandar nueva = new ConsumoEstandar();
            nueva.setInventarioInsumo(insumo);
            nueva.setTipoFlor(tipoFlor);
            nueva.setRamo(ramo);
            nueva.setInventarioAdicion(adicion);
            nueva.setBasePersonalizado(ambito.tipo() == AmbitoConsumo.BASE_PERSONALIZADO);
            nueva.setCantidad(cantidad);
            nueva.setDescripcion(regla.getDescripcion());
            nueva.setActivo(true);
            nuevas.add(nueva);
        }

        List<ConsumoEstandar> guardadas = consumoRepository.saveAll(nuevas);
        return guardadas.stream().map(this::toDTO).toList();
    }

    /**
     * Calcula los insumos requeridos para vender un ramo de catálogo.
     * Incluye la receta fija del ramo y las recetas por unidad de sus flores.
     * @author santiago
     */
    @Transactional(readOnly = true)
    public Map<Long, BigDecimal> calcularConsumoRamo(Long ramoId, int cantidadRamos) {
        if (cantidadRamos <= 0) {
            throw new ValidacionException("La cantidad de ramos debe ser mayor a cero");
        }
        Ramo ramo = ramoRepository.findById(ramoId)
                .orElseThrow(() -> new EntityNotFoundException("Ramo no encontrado: " + ramoId));

        Map<Long, Integer> cantidadesPorFlor = new HashMap<>();
        if (ramo.getDetallesRamo() != null) {
            for (DetalleRamo detalle : ramo.getDetallesRamo()) {
                if (detalle.getTipoFlor() != null && detalle.getCantidad() != null && detalle.getCantidad() > 0) {
                    cantidadesPorFlor.merge(detalle.getTipoFlor().getId(), detalle.getCantidad(), Integer::sum);
                }
            }
        }

        BigDecimal factor = BigDecimal.valueOf(cantidadRamos);
        Map<Long, BigDecimal> resultado = new LinkedHashMap<>();
        for (ConsumoEstandar regla : consumoRepository.findByActivoTrue()) {
            if (regla.getRamo() != null && ramoId.equals(regla.getRamo().getId())) {
                acumular(resultado, regla.getInventarioInsumo().getId(), regla.getCantidad().multiply(factor));
            }
            if (regla.getTipoFlor() != null) {
                Integer cantidadFlores = cantidadesPorFlor.get(regla.getTipoFlor().getId());
                if (cantidadFlores != null && cantidadFlores > 0) {
                    acumular(resultado, regla.getInventarioInsumo().getId(),
                            regla.getCantidad().multiply(BigDecimal.valueOf(cantidadFlores)).multiply(factor));
                }
            }
        }
        return resultado;
    }

    /**
     * Calcula los insumos requeridos para un ramo personalizado.
     * Las cantidades por flor y por adición corresponden a un ramo personalizado.
     * @author santiago
     */
    @Transactional(readOnly = true)
    public Map<Long, BigDecimal> calcularConsumoPersonalizado(Map<Long, Integer> cantidadesPorTipoFlor,
                                                               Map<Long, Integer> cantidadesPorAdicion,
                                                               int cantidadRamosPersonalizados) {
        if (cantidadRamosPersonalizados <= 0) {
            throw new ValidacionException("La cantidad de ramos debe ser mayor a cero");
        }
        List<ConsumoEstandar> reglas = consumoRepository.findByActivoTrue();
        BigDecimal factor = BigDecimal.valueOf(cantidadRamosPersonalizados);
        Map<Long, BigDecimal> resultado = new LinkedHashMap<>();

        for (ConsumoEstandar regla : reglas) {
            if (Boolean.TRUE.equals(regla.getBasePersonalizado())) {
                acumular(resultado, regla.getInventarioInsumo().getId(), regla.getCantidad().multiply(factor));
            }
            if (regla.getTipoFlor() != null && cantidadesPorTipoFlor != null) {
                Integer cantidadFlores = cantidadesPorTipoFlor.get(regla.getTipoFlor().getId());
                if (cantidadFlores != null && cantidadFlores > 0) {
                    acumular(resultado, regla.getInventarioInsumo().getId(),
                            regla.getCantidad().multiply(BigDecimal.valueOf(cantidadFlores)).multiply(factor));
                }
            }
        }

        if (cantidadesPorAdicion != null) {
            for (Map.Entry<Long, Integer> entrada : cantidadesPorAdicion.entrySet()) {
                if (entrada.getValue() != null && entrada.getValue() > 0) {
                    acumularAdicion(resultado, reglas, entrada.getKey(),
                            BigDecimal.valueOf(entrada.getValue()).multiply(factor));
                }
            }
        }
        return resultado;
    }

    /**
     * Calcula los insumos requeridos para vender una adición.
     * Si la adición tiene receta activa se consume la receta; si no, su propio stock 1:1.
     * @author santiago
     */
    @Transactional(readOnly = true)
    public Map<Long, BigDecimal> calcularConsumoAdicion(Long inventarioId, int cantidadAdiciones) {
        if (cantidadAdiciones <= 0) {
            throw new ValidacionException("La cantidad de adiciones debe ser mayor a cero");
        }
        Map<Long, BigDecimal> resultado = new LinkedHashMap<>();
        acumularAdicion(resultado, consumoRepository.findByActivoTrue(), inventarioId,
                BigDecimal.valueOf(cantidadAdiciones));
        return resultado;
    }

    @Transactional(readOnly = true)
    public boolean tieneRecetaAdicion(Long adicionId) {
        return consumoRepository.existsByActivoTrueAndInventarioAdicionId(adicionId);
    }

    /**
     * Indica si un insumo participa en recetas activas como consumido o como adición con receta.
     * @author santiago
     */
    @Transactional(readOnly = true)
    public boolean tieneRecetasActivas(Long inventarioId) {
        return consumoRepository.existsByActivoTrueAndInventarioInsumoId(inventarioId)
                || consumoRepository.existsByActivoTrueAndInventarioAdicionId(inventarioId);
    }

    private void acumularAdicion(Map<Long, BigDecimal> resultado, List<ConsumoEstandar> reglas,
                                 Long adicionId, BigDecimal cantidadAdiciones) {
        boolean tieneReceta = false;
        for (ConsumoEstandar regla : reglas) {
            if (regla.getInventarioAdicion() != null && adicionId.equals(regla.getInventarioAdicion().getId())) {
                acumular(resultado, regla.getInventarioInsumo().getId(),
                        regla.getCantidad().multiply(cantidadAdiciones));
                tieneReceta = true;
            }
        }
        if (!tieneReceta) {
            acumular(resultado, adicionId, cantidadAdiciones);
        }
    }

    private void acumular(Map<Long, BigDecimal> resultado, Long insumoId, BigDecimal cantidad) {
        resultado.merge(insumoId, cantidad, BigDecimal::add);
    }

    private Ambito resolverAmbito(String ambitoTexto, Long referenciaId, boolean verificarExistencia) {
        if (ambitoTexto == null || ambitoTexto.isBlank()) {
            throw new ValidacionException("El ámbito es obligatorio");
        }
        AmbitoConsumo tipo;
        try {
            tipo = AmbitoConsumo.valueOf(ambitoTexto.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ValidacionException("Ámbito inválido: " + ambitoTexto);
        }
        if (tipo == AmbitoConsumo.BASE_PERSONALIZADO) {
            return new Ambito(tipo, null);
        }
        if (referenciaId == null) {
            throw new ValidacionException("La referencia del ámbito es obligatoria");
        }
        if (verificarExistencia) {
            switch (tipo) {
                case FLOR -> {
                    if (!tipoFlorRepository.existsById(referenciaId)) {
                        throw new EntityNotFoundException("Tipo de flor no encontrado: " + referenciaId);
                    }
                }
                case RAMO -> {
                    if (!ramoRepository.existsById(referenciaId)) {
                        throw new EntityNotFoundException("Ramo no encontrado: " + referenciaId);
                    }
                }
                case ADICION -> {
                    if (!inventarioRepository.existsById(referenciaId)) {
                        throw new EntityNotFoundException("Insumo no encontrado: " + referenciaId);
                    }
                }
                default -> {
                }
            }
        }
        return new Ambito(tipo, referenciaId);
    }

    private void validarCantidad(BigDecimal cantidad, UnidadMedida unidad) {
        int decimales = cantidad.stripTrailingZeros().scale();
        if (!unidad.permiteDecimales() && decimales > 0) {
            throw new ValidacionException("La unidad " + unidad + " solo admite cantidades enteras");
        }
        if (decimales > MAX_DECIMALES) {
            throw new ValidacionException("La cantidad admite como máximo " + MAX_DECIMALES + " decimales");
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

    private record Ambito(AmbitoConsumo tipo, Long referenciaId) {
    }
}
