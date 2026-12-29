package flores.eternas.backend.services;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import flores.eternas.backend.dto.TipoFlorDTO;
import flores.eternas.backend.dto.TipoFlorPrecioDTO;
import flores.eternas.backend.exception.ValidacionException;
import flores.eternas.backend.model.TipoFlor;
import flores.eternas.backend.model.TipoFlorPrecio;
import flores.eternas.backend.repository.TipoFlorPrecioRepository;
import flores.eternas.backend.repository.TipoFlorRepository;

import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

//Santiago Montenegro HU6
@Service
@Transactional
public class TipoFlorService {

    private final TipoFlorRepository repository;
    private final TipoFlorPrecioRepository precioRepository;

    public TipoFlorService(TipoFlorRepository repository,
                           TipoFlorPrecioRepository precioRepository) {
        this.repository = repository;
        this.precioRepository = precioRepository;
    }

    //Santiago Montenegro HU6
    @Transactional(readOnly = true)
    public List<TipoFlorDTO> listarTodos() {
        return repository.findAll().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    //Santiago Montenegro HU6
    @Transactional(readOnly = true)
    public TipoFlorDTO obtenerPorId(Long id) {
        TipoFlor entity = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Tipo de flor no encontrada con id: " + id));
        return toDTO(entity);
    }

    //Santiago Montenegro HU6
    public TipoFlorDTO crear(TipoFlorDTO dto) {
        TipoFlor entity = new TipoFlor();
        entity.setDescripcionFlor(dto.getDescripcionFlor());
        entity.setPrecioUnidad(normalizarPrecio(dto.getPrecioUnidad()));
        entity.setPorcentajePorMayor(dto.getPorcentajePorMayor());
        entity.setIcono(dto.getIcono());
        entity.setIconoColor(dto.getIconoColor());
        TipoFlor guardado = repository.save(entity);
        if (dto.getPrecios() != null) {
            guardarPrecios(guardado, dto.getPrecios());
        }
        return toDTO(guardado);
    }

    //Santiago Montenegro HU6
    public TipoFlorDTO actualizar(Long id, TipoFlorDTO dto) {
        TipoFlor entity = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Tipo de flor no encontrada con id: " + id));
        entity.setDescripcionFlor(dto.getDescripcionFlor());
        entity.setPrecioUnidad(normalizarPrecio(dto.getPrecioUnidad()));
        entity.setPorcentajePorMayor(dto.getPorcentajePorMayor());
        entity.setIcono(dto.getIcono());
        entity.setIconoColor(dto.getIconoColor());
        TipoFlor guardado = repository.save(entity);
        if (dto.getPrecios() != null) {
            precioRepository.deleteByTipoFlorId(guardado.getId());
            precioRepository.flush();
            guardarPrecios(guardado, dto.getPrecios());
        }
        return toDTO(guardado);
    }

    //Santiago Montenegro HU6
    public void eliminar(Long id) {
        if (!repository.existsById(id)) {
            throw new EntityNotFoundException("Tipo de flor no encontrada con id: " + id);
        }
        precioRepository.deleteByTipoFlorId(id);
        repository.deleteById(id);
    }

    /**
     * Resuelve el precio total fijo configurado para una cantidad de flor.
     * Si la flor tiene tramos de precio, exige una cantidad registrada y devuelve su precio total.
     * Sin tramos (compatibilidad legacy) solo permite cantidad 1 usando precioUnidad.
     * @author santiago
     */
    @Transactional(readOnly = true)
    public BigDecimal resolverPrecioTotal(TipoFlor tipoFlor, int cantidad) {
        if (cantidad <= 0) {
            throw new ValidacionException("La cantidad de flores debe ser mayor a cero");
        }
        List<TipoFlorPrecio> precios = precioRepository.findByTipoFlorIdOrderByCantidadAsc(tipoFlor.getId());
        if (precios.isEmpty()) {
            if (cantidad != 1) {
                throw new ValidacionException(
                        "La flor " + tipoFlor.getDescripcionFlor() + " no tiene precios configurados para la cantidad " + cantidad);
            }
            return tipoFlor.getPrecioUnidad() != null ? tipoFlor.getPrecioUnidad() : BigDecimal.ZERO;
        }
        return precios.stream()
                .filter(p -> p.getCantidad() != null && p.getCantidad() == cantidad)
                .map(TipoFlorPrecio::getPrecio)
                .findFirst()
                .orElseThrow(() -> new ValidacionException(
                        "La cantidad " + cantidad + " no esta disponible para " + tipoFlor.getDescripcionFlor()
                                + ". Cantidades permitidas: " + precios.stream()
                                .map(p -> String.valueOf(p.getCantidad()))
                                .collect(Collectors.joining(", "))));
    }

    /**
     * Convierte una flor a DTO incluyendo sus precios por cantidad.
     * @author santiago
     */
    @Transactional(readOnly = true)
    public TipoFlorDTO toDTO(TipoFlor entity) {
        List<TipoFlorPrecioDTO> precios = precioRepository
                .findByTipoFlorIdOrderByCantidadAsc(entity.getId()).stream()
                .map(p -> new TipoFlorPrecioDTO(p.getId(), p.getCantidad(), p.getPrecio()))
                .toList();
        return new TipoFlorDTO(
                entity.getId(),
                entity.getDescripcionFlor(),
                entity.getPrecioUnidad(),
                entity.getPorcentajePorMayor(),
                entity.getIcono(),
                entity.getIconoColor(),
                precios
        );
    }

    private void guardarPrecios(TipoFlor flor, List<TipoFlorPrecioDTO> precios) {
        Set<Integer> cantidadesVistas = new HashSet<>();
        List<TipoFlorPrecio> nuevas = new ArrayList<>();
        for (TipoFlorPrecioDTO precioDto : precios) {
            if (precioDto == null || precioDto.getCantidad() == null || precioDto.getCantidad() <= 0) {
                throw new ValidacionException("Cada precio por cantidad debe indicar una cantidad mayor a cero");
            }
            if (precioDto.getPrecio() == null || precioDto.getPrecio().signum() <= 0) {
                throw new ValidacionException("Cada precio por cantidad debe ser mayor a cero");
            }
            if (!cantidadesVistas.add(precioDto.getCantidad())) {
                throw new ValidacionException("No se puede repetir la cantidad " + precioDto.getCantidad());
            }
            BigDecimal precioRedondeado = normalizarPrecio(precioDto.getPrecio());
            if (precioRedondeado.signum() <= 0) {
                throw new ValidacionException("Cada precio por cantidad debe ser mayor a cero");
            }
            TipoFlorPrecio precio = new TipoFlorPrecio();
            precio.setTipoFlor(flor);
            precio.setCantidad(precioDto.getCantidad());
            precio.setPrecio(precioRedondeado);
            nuevas.add(precio);
        }
        precioRepository.saveAll(nuevas);
    }

    private BigDecimal normalizarPrecio(BigDecimal precio) {
        return precio != null ? precio.setScale(0, RoundingMode.HALF_UP) : null;
    }
}
