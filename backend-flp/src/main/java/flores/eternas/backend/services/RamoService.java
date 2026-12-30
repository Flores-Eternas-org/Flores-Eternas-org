package flores.eternas.backend.services;

import flores.eternas.backend.dto.*;
import flores.eternas.backend.exception.ValidacionException;
import flores.eternas.backend.model.*;
import flores.eternas.backend.model.enums.TipoInsumo;
import flores.eternas.backend.repository.*;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class RamoService {

    private final RamoRepository ramoRepository;
    private final CategoriaRamoRepository categoriaRamoRepository;
    private final TipoFlorRepository tipoFlorRepository;
    private final ColorFlorRepository colorFlorRepository;
    private final RamoColorRepository ramoColorRepository;
    private final RamoAdicionRepository ramoAdicionRepository;
    private final InventarioRepository inventarioRepository;
    private final InventarioService inventarioService;
    private final ReservaStockService reservaStockService;
    private final ConsumoEstandarService consumoEstandarService;

    public RamoService(RamoRepository ramoRepository,
                       CategoriaRamoRepository categoriaRamoRepository,
                       TipoFlorRepository tipoFlorRepository,
                       ColorFlorRepository colorFlorRepository,
                       RamoColorRepository ramoColorRepository,
                       RamoAdicionRepository ramoAdicionRepository,
                       InventarioRepository inventarioRepository,
                       InventarioService inventarioService,
                       ReservaStockService reservaStockService,
                       ConsumoEstandarService consumoEstandarService) {
        this.ramoRepository = ramoRepository;
        this.categoriaRamoRepository = categoriaRamoRepository;
        this.tipoFlorRepository = tipoFlorRepository;
        this.colorFlorRepository = colorFlorRepository;
        this.ramoColorRepository = ramoColorRepository;
        this.ramoAdicionRepository = ramoAdicionRepository;
        this.inventarioRepository = inventarioRepository;
        this.inventarioService = inventarioService;
        this.reservaStockService = reservaStockService;
        this.consumoEstandarService = consumoEstandarService;
    }

    @Transactional(readOnly = true)
    public CatalogoResponse obtenerCatalogo() {
        CatalogoResponse response = new CatalogoResponse();

        List<Ramo> todosLosRamos = ramoRepository.findAllDisponiblesWithCategoria();

        Instant ahora = Instant.now();
        Set<Long> ids = todosLosRamos.stream().map(Ramo::getId).collect(Collectors.toSet());
        Map<Long, Long> reservados = reservaStockService.reservadoActivoPorRamos(ids, ahora);

        List<Ramo> predefinidosRaw = todosLosRamos.stream()
                .filter(r -> r.getCategoriaRamo() != null
                        && "Predefinidos".equalsIgnoreCase(r.getCategoriaRamo().getDescripcionCategoriaRamo()))
                .toList();
        List<Ramo> temporadaRaw = todosLosRamos.stream()
                .filter(r -> r.getCategoriaRamo() != null
                        && "Temporada".equalsIgnoreCase(r.getCategoriaRamo().getDescripcionCategoriaRamo()))
                .toList();
        List<RamoResumenDTO> predefinidos = mapearDisponibles(predefinidosRaw, reservados);
        List<RamoResumenDTO> temporada = mapearDisponibles(temporadaRaw, reservados);

        response.setPredefinidos(predefinidos);
        response.setTemporada(temporada);

        Map<Long, List<Ramo>> porCategoria = todosLosRamos.stream()
                .filter(r -> r.getCategoriaRamo() != null)
                .collect(Collectors.groupingBy(r -> r.getCategoriaRamo().getId()));

        List<CategoriaSeccionDTO> secciones = new ArrayList<>();
        List<CategoriaRamo> categorias = categoriaRamoRepository.findAll().stream()
                .sorted(java.util.Comparator.comparing(CategoriaRamo::getId))
                .toList();
        for (CategoriaRamo cat : categorias) {
            if ("Personalizado".equalsIgnoreCase(cat.getDescripcionCategoriaRamo())) {
                continue;
            }
            List<Ramo> ramosCategoria = porCategoria.getOrDefault(cat.getId(), Collections.emptyList());
            List<RamoResumenDTO> disponibles = mapearDisponibles(ramosCategoria, reservados);
            if (!disponibles.isEmpty()) {
                secciones.add(new CategoriaSeccionDTO(
                        cat.getDescripcionCategoriaRamo(),
                        disponibles,
                        determinarBadge(cat.getDescripcionCategoriaRamo()),
                        cat.getColor()));
            }
        }
        response.setSecciones(secciones);

        boolean hayDisponibles = !predefinidos.isEmpty() || !temporada.isEmpty()
                || secciones.stream().anyMatch(s -> s.getRamos() != null && !s.getRamos().isEmpty());

        if (!hayDisponibles) {
            response.setMensaje("No hay ramos disponibles en este momento.");
        }

        return response;
    }

    private List<RamoResumenDTO> mapearDisponibles(List<Ramo> ramos, Map<Long, Long> reservados) {
        return ramos.stream()
                .filter(r -> reservaStockService.esDisponibleEfectivo(r, reservados.getOrDefault(r.getId(), 0L)))
                .map(r -> toResumenDTO(r, reservados.getOrDefault(r.getId(), 0L)))
                .collect(Collectors.toList());
    }

    private BigDecimal normalizarPrecio(BigDecimal precio) {
        return precio != null ? precio.setScale(0, RoundingMode.HALF_UP) : null;
    }

    private String determinarBadge(String nombreCategoria) {
        if (nombreCategoria == null) return null;
        String lower = nombreCategoria.toLowerCase();
        if (lower.contains("predefinidos")) {
            return "entrega-inmediata";
        }
        if (lower.contains("temporada") || lower.contains("san valentin")) {
            return "nuevo";
        }
        return null;
    }

    @Transactional(readOnly = true)
    public RamoDetalleDTO obtenerDetalle(Long id) {
        Ramo ramo = ramoRepository.findById(id)
                .orElse(null);
        if (ramo == null) {
            return null;
        }
        long reservado = reservaStockService.reservadoActivo(ramo.getId(), Instant.now());
        return toDetalleDTO(ramo, reservado);
    }

    @Transactional(readOnly = true)
    public List<RamoResumenDTO> listarPredefinidos() {
        List<Ramo> ramos = categoriaRamoRepository
                .findByDescripcionCategoriaRamoIgnoreCase("Predefinidos")
                .map(cat -> ramoRepository.findByCategoriaRamoOrderByNombreRamoAsc(cat))
                .orElse(Collections.emptyList());
        return mapearConReservas(ramos);
    }

    @Transactional(readOnly = true)
    public List<RamoResumenDTO> listarTemporada() {
        List<Ramo> ramos = categoriaRamoRepository
                .findByDescripcionCategoriaRamoIgnoreCase("Temporada")
                .map(cat -> ramoRepository.findByCategoriaRamoOrderByNombreRamoAsc(cat))
                .orElse(Collections.emptyList());
        return mapearConReservas(ramos);
    }

    private List<RamoResumenDTO> mapearConReservas(List<Ramo> ramos) {
        Set<Long> ids = ramos.stream().map(Ramo::getId).collect(Collectors.toSet());
        Map<Long, Long> reservados = reservaStockService.reservadoActivoPorRamos(ids, Instant.now());
        return mapearDisponibles(ramos, reservados);
    }

    @Transactional(readOnly = true)
    public List<FlorDisponibleDTO> listarFloresDisponibles() {
        List<TipoFlor> tiposFlor = tipoFlorRepository.findAllByOrderByDescripcionFlorAsc();
        List<ColorFlor> colores = colorFlorRepository.findAllByOrderByDescripcionColorAsc();

        if (tiposFlor.isEmpty() || colores.isEmpty()) {
            return Collections.emptyList();
        }

        List<FlorDisponibleDTO> flores = new ArrayList<>();
        for (TipoFlor tipo : tiposFlor) {
            for (ColorFlor color : colores) {
                flores.add(new FlorDisponibleDTO(
                        null,
                        tipo.getDescripcionFlor(),
                        color.getDescripcionColor(),
                        tipo.getPrecioUnidad()
                ));
            }
        }
        return flores;
    }

    @Transactional(readOnly = true)
    public List<RamoResponseDTO> listarTodos() {
        List<Ramo> ramos = ramoRepository.findAll().stream()
                .filter(r -> Boolean.TRUE.equals(r.getDisponible()))
                .filter(r -> r.getCategoriaRamo() == null
                        || !"Personalizado".equalsIgnoreCase(r.getCategoriaRamo().getDescripcionCategoriaRamo()))
                .collect(Collectors.toList());
        Set<Long> ids = ramos.stream().map(Ramo::getId).collect(Collectors.toSet());
        Map<Long, Long> reservados = reservaStockService.reservadoActivoPorRamos(ids, Instant.now());
        return ramos.stream()
                .map(r -> toResponseDTO(r, reservados.getOrDefault(r.getId(), 0L)))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public RamoResponseDTO obtenerPorId(Long id) {
        Ramo ramo = ramoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Ramo no encontrado con id: " + id));
        long reservado = reservaStockService.reservadoActivo(ramo.getId(), Instant.now());
        return toResponseDTO(ramo, reservado);
    }

    public RamoResponseDTO crear(RamoRequestDTO dto) {
        validarStockNoNegativo(dto.getStock());
        Ramo ramo = new Ramo();
        ramo.setNombreRamo(dto.getNombreRamo());
        ramo.setPrecioRamo(normalizarPrecio(dto.getPrecioRamo()));
        ramo.setDescripcionRamo(dto.getDescripcionRamo());
        ramo.setFotoRamo(dto.getFotoRamo());
        ramo.setDisponible(dto.getDisponible() != null ? dto.getDisponible() : true);
        ramo.setStock(dto.getStock());
        ramo.setFechaCreacion(java.time.LocalDateTime.now());

        CategoriaRamo categoria = categoriaRamoRepository.findById(dto.getIdCategoriaRamo())
                .orElseThrow(() -> new EntityNotFoundException("Categoría no encontrada con id: " + dto.getIdCategoriaRamo()));
        ramo.setCategoriaRamo(categoria);

        List<DetalleRamo> detalles = new ArrayList<>();
        if (dto.getDetallesRamo() != null) {
            for (DetalleRamoLineaDTO linea : dto.getDetallesRamo()) {
                DetalleRamo detalle = new DetalleRamo();
                detalle.setCantidad(linea.getCantidad());
                detalle.setTipoFlor(tipoFlorRepository.findById(linea.getIdTipoFlor())
                        .orElseThrow(() -> new EntityNotFoundException("Tipo de flor no encontrado con id: " + linea.getIdTipoFlor())));
                detalle.setColorFlor(colorFlorRepository.findById(linea.getIdColorFlor())
                        .orElseThrow(() -> new EntityNotFoundException("Color no encontrado con id: " + linea.getIdColorFlor())));
                detalle.setRamo(ramo);
                detalles.add(detalle);
            }
        }
        ramo.setDetallesRamo(detalles);

        Ramo guardado = ramoRepository.save(ramo);
        reemplazarColores(guardado, dto.getColoresIds());
        reemplazarAdiciones(guardado, dto.getAdicionesIds());
        consumoEstandarService.aplicarInsumos(
                guardado,
                List.of(),
                false,
                null,
                dto.getInsumos(),
                Boolean.TRUE.equals(guardado.getDisponible()),
                guardado.getStock()
        );
        return toResponseDTO(guardado, 0L);
    }

    public RamoResponseDTO actualizar(Long id, RamoRequestDTO dto) {
        validarStockNoNegativo(dto.getStock());
        Ramo ramo = ramoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Ramo no encontrado con id: " + id));

        boolean estabaPublicado = Boolean.TRUE.equals(ramo.getDisponible());
        Integer stockAnterior = ramo.getStock();
        List<ConsumoEstandar> reglasAnteriores = consumoEstandarService.obtenerEntidadesPorRamo(id);

        if (dto.getStock() != null) {
            long reservado = reservaStockService.reservadoActivo(id, Instant.now());
            if (dto.getStock() < reservado) {
                throw new ValidacionException("El stock total no puede ser menor que las unidades reservadas activas ("
                        + reservado + "). Stock total: " + dto.getStock() + ", reservado: " + reservado
                        + ", vendible: 0.");
            }
        }

        ramo.setNombreRamo(dto.getNombreRamo());
        ramo.setPrecioRamo(normalizarPrecio(dto.getPrecioRamo()));
        ramo.setDescripcionRamo(dto.getDescripcionRamo());
        ramo.setFotoRamo(dto.getFotoRamo());
        if (dto.getDisponible() != null) {
            ramo.setDisponible(dto.getDisponible());
        }
        ramo.setStock(dto.getStock());

        CategoriaRamo categoria = categoriaRamoRepository.findById(dto.getIdCategoriaRamo())
                .orElseThrow(() -> new EntityNotFoundException("Categoría no encontrada con id: " + dto.getIdCategoriaRamo()));
        ramo.setCategoriaRamo(categoria);

        ramo.getDetallesRamo().clear();
        if (dto.getDetallesRamo() != null) {
            for (DetalleRamoLineaDTO linea : dto.getDetallesRamo()) {
                DetalleRamo detalle = new DetalleRamo();
                detalle.setCantidad(linea.getCantidad());
                detalle.setTipoFlor(tipoFlorRepository.findById(linea.getIdTipoFlor())
                        .orElseThrow(() -> new EntityNotFoundException("Tipo de flor no encontrado con id: " + linea.getIdTipoFlor())));
                detalle.setColorFlor(colorFlorRepository.findById(linea.getIdColorFlor())
                        .orElseThrow(() -> new EntityNotFoundException("Color no encontrado con id: " + linea.getIdColorFlor())));
                detalle.setRamo(ramo);
                ramo.getDetallesRamo().add(detalle);
            }
        }

        Ramo guardado = ramoRepository.save(ramo);
        if (dto.getColoresIds() != null) {
            reemplazarColores(guardado, dto.getColoresIds());
        }
        if (dto.getAdicionesIds() != null) {
            reemplazarAdiciones(guardado, dto.getAdicionesIds());
        }
        consumoEstandarService.aplicarInsumos(
                guardado,
                reglasAnteriores,
                estabaPublicado,
                stockAnterior,
                dto.getInsumos(),
                Boolean.TRUE.equals(guardado.getDisponible()),
                guardado.getStock()
        );
        long reservado = reservaStockService.reservadoActivo(guardado.getId(), Instant.now());
        return toResponseDTO(guardado, reservado);
    }

    /**
     * Reemplaza los colores disponibles de un ramo, validando que existan.
     * @author santiago
     */
    private void reemplazarColores(Ramo ramo, List<Long> coloresIds) {
        List<RamoColor> existentes = ramoColorRepository.findByRamoId(ramo.getId());
        if (!existentes.isEmpty()) {
            ramoColorRepository.deleteAll(existentes);
            ramoColorRepository.flush();
        }
        List<RamoColor> nuevos = new ArrayList<>();
        Set<Long> vistos = new HashSet<>();
        if (coloresIds != null) {
            for (Long colorId : coloresIds) {
                if (colorId == null) {
                    throw new ValidacionException("El color seleccionado no es válido.");
                }
                if (!vistos.add(colorId)) {
                    continue;
                }
                ColorFlor color = colorFlorRepository.findById(colorId)
                        .orElseThrow(() -> new EntityNotFoundException("Color no encontrado con id: " + colorId));
                RamoColor ramoColor = new RamoColor();
                ramoColor.setRamo(ramo);
                ramoColor.setColorFlor(color);
                nuevos.add(ramoColor);
            }
        }
        if (!nuevos.isEmpty()) {
            ramoColorRepository.saveAll(nuevos);
        }
    }

    /**
     * Reemplaza las adiciones opcionales de un ramo, validando que el insumo exista.
     * @author santiago
     */
    private void reemplazarAdiciones(Ramo ramo, List<Long> adicionesIds) {
        List<RamoAdicion> existentes = ramoAdicionRepository.findByRamoId(ramo.getId());
        if (!existentes.isEmpty()) {
            ramoAdicionRepository.deleteAll(existentes);
            ramoAdicionRepository.flush();
        }
        List<RamoAdicion> nuevos = new ArrayList<>();
        Set<Long> vistos = new HashSet<>();
        if (adicionesIds != null) {
            for (Long inventarioId : adicionesIds) {
                if (inventarioId == null) {
                    throw new ValidacionException("La adición seleccionada no es válida.");
                }
                if (!vistos.add(inventarioId)) {
                    continue;
                }
                Inventario insumo = inventarioRepository.findById(inventarioId)
                        .orElseThrow(() -> new EntityNotFoundException("Insumo no encontrado con id: " + inventarioId));
                if (insumo.getTipo() != TipoInsumo.ADICION) {
                    throw new ValidacionException("Solo los insumos de tipo Adición pueden agregarse como adición al ramo.");
                }
                RamoAdicion ramoAdicion = new RamoAdicion();
                ramoAdicion.setRamo(ramo);
                ramoAdicion.setInventario(insumo);
                nuevos.add(ramoAdicion);
            }
        }
        if (!nuevos.isEmpty()) {
            ramoAdicionRepository.saveAll(nuevos);
        }
    }

    private void validarStockNoNegativo(Integer stock) {
        if (stock != null && stock < 0) {
            throw new ValidacionException("El stock no puede ser negativo. Usa un valor mayor o igual a cero, o déjalo vacío para stock ilimitado.");
        }
    }

    public void eliminar(Long id) {
        Ramo ramo = ramoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Ramo no encontrado con id: " + id));
        boolean estabaPublicado = Boolean.TRUE.equals(ramo.getDisponible());
        Integer stockAnterior = ramo.getStock();
        List<ConsumoEstandar> reglasAnteriores = consumoEstandarService.obtenerEntidadesPorRamo(id);
        ramo.setCategoriaRamo(null);
        ramo.getDetallesRamo().clear();
        ramo.setDisponible(false);
        Ramo guardado = ramoRepository.save(ramo);
        consumoEstandarService.aplicarInsumos(
                guardado,
                reglasAnteriores,
                estabaPublicado,
                stockAnterior,
                List.of(),
                false,
                guardado.getStock()
        );
    }

    private RamoResumenDTO toResumenDTO(Ramo ramo, long reservadoActivo) {
        String foto = ramo.getFotoRamo();
        if (foto != null && foto.contains("cloudinary.com/demo")) {
            String[] flowerImages = {
                "https://images.unsplash.com/photo-1566378246598-5b11a0d486cc?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1490750967868-88aa4f44baee?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1526047932273-341f2a7631f9?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1582794543139-8ac9cb0f7b11?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1468327768560-75b778cbb551?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1487530811176-3780de880c2d?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1535842802993-71e182ad4f23?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1519378058457-4c29c926d6e8?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1559561853-084c0b1b6b88?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1561181286-d3fee7d55364?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1596815064285-7ed0c2216b5a?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1589123053640-8fd29e4a2c4e?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1549480017-d76466a0b2d0?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1594671146480-dc26e3086c4f?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1563241527-3004b7be0ffd?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1596436889106-be35e843f974?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1578956520118-613e9e8d45f1?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1567696153792-87f41e9b8823?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1559561853-084c0b1b6b88?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1470509037661-1e2d5e5f8b5f?w=400&h=300&fit=crop"
            };
            int idx = (int) (ramo.getId() % flowerImages.length);
            foto = flowerImages[idx];
        }
        return new RamoResumenDTO(
                ramo.getId(),
                ramo.getNombreRamo(),
                foto,
                ramo.getDescripcionCorta() != null ? ramo.getDescripcionCorta() : (ramo.getDescripcionRamo() != null ? ramo.getDescripcionRamo().substring(0, Math.min(100, ramo.getDescripcionRamo().length())) : null),
                ramo.getPrecioRamo(),
                Boolean.TRUE.equals(ramo.getDisponible()),
                reservaStockService.esDisponibleEfectivo(ramo, reservadoActivo),
                reservaStockService.stockVendible(ramo, reservadoActivo),
                ramo.getFechaCreacion()
        );
    }

    private RamoDetalleDTO toDetalleDTO(Ramo ramo, long reservadoActivo) {
        RamoDetalleDTO dto = new RamoDetalleDTO();
        dto.setId(ramo.getId());
        dto.setNombre(ramo.getNombreRamo());

        String foto = ramo.getFotoRamo();
        if (foto != null && foto.contains("cloudinary.com/demo")) {
            String[] flowerImages = {
                "https://images.unsplash.com/photo-1566378246598-5b11a0d486cc?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1490750967868-88aa4f44baee?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1526047932273-341f2a7631f9?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1582794543139-8ac9cb0f7b11?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1468327768560-75b778cbb551?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1487530811176-3780de880c2d?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1535842802993-71e182ad4f23?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1519378058457-4c29c926d6e8?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1559561853-084c0b1b6b88?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1561181286-d3fee7d55364?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1596815064285-7ed0c2216b5a?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1589123053640-8fd29e4a2c4e?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1549480017-d76466a0b2d0?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1594671146480-dc26e3086c4f?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1563241527-3004b7be0ffd?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1596436889106-be35e843f974?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1578956520118-613e9e8d45f1?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1567696153792-87f41e9b8823?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1559561853-084c0b1b6b88?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1470509037661-1e2d5e5f8b5f?w=400&h=300&fit=crop"
            };
            int idx = (int) (ramo.getId() % flowerImages.length);
            foto = flowerImages[idx];
        }
        dto.setFoto(foto);
        dto.setDescripcionCorta(ramo.getDescripcionCorta());
        dto.setDescripcionCompleta(ramo.getDescripcionRamo());
        dto.setPrecio(ramo.getPrecioRamo());
        dto.setDisponible(Boolean.TRUE.equals(ramo.getDisponible()));
        dto.setDisponibleEfectivo(reservaStockService.esDisponibleEfectivo(ramo, reservadoActivo));
        dto.setStockVendible(reservaStockService.stockVendible(ramo, reservadoActivo));

        if (ramo.getCategoriaRamo() != null) {
            dto.setCategoriaRamo(ramo.getCategoriaRamo().getDescripcionCategoriaRamo());
        }

        if (ramo.getDetallesRamo() != null) {
            List<ComposicionRamoDTO> composicion = ramo.getDetallesRamo().stream()
                    .filter(dr -> dr.getTipoFlor() != null)
                    .map(dr -> new ComposicionRamoDTO(
                            dr.getTipoFlor().getDescripcionFlor(),
                            dr.getColorFlor() != null ? dr.getColorFlor().getDescripcionColor() : null,
                            dr.getCantidad() != null ? dr.getCantidad() : 0,
                            dr.getTipoFlor().getPrecioUnidad()
                    ))
                    .collect(Collectors.toList());
            dto.setComposicion(composicion);
        }

        dto.setColores(obtenerColoresDTO(ramo.getId()));
        dto.setAdiciones(obtenerAdicionesDTO(ramo.getId()));

        return dto;
    }

    public void seedCatalogo() {
        Optional<CategoriaRamo> catPredefinidos = categoriaRamoRepository
                .findByDescripcionCategoriaRamoIgnoreCase("Predefinidos");
        Optional<CategoriaRamo> catTemporada = categoriaRamoRepository
                .findByDescripcionCategoriaRamoIgnoreCase("Temporada");

        if (catPredefinidos.isEmpty() || catTemporada.isEmpty()) return;

        long countPredefinidos = ramoRepository.countByCategoriaRamo(catPredefinidos.get());
        long countTemporada = ramoRepository.countByCategoriaRamo(catTemporada.get());

        String[][] predefinidosData = {
            {"Ramo Clásico Rosado", "Ramo de rosas rosadas con eucalipto", "55000"},
            {"Ramo Primaveral", "Girasoles y tulipanes de temporada", "48000"},
            {"Lirios Elegance", "Lirios blancos minimalistas", "62000"},
            {"Ramo Silvestre", "Flores silvestres variadas", "42000"},
            {"Ramo de Lavanda", "Lavanda fresca con detalles blancos", "50000"},
            {"Ramo Aromático", "Eucalipto y flores secas", "45000"},
            {"Ramo de Rosas Rojas", "Doce rosas rojas eternas", "70000"},
            {"Ramo Campestre", "Margaritas y flores de campo", "38000"},
            {"Ramo Nupcial", "Peonías y hiedra blanca", "85000"},
            {"Ramo Boho", "Flores silvestres en tonos pastel", "65000"}
        };

        String[][] temporadaData = {
            {"Ramo San Valentín", "Rosas rojas en forma de corazón", "75000"},
            {"Ramo de Otoño", "Girasoles y flores anaranjadas", "52000"},
            {"Edición Primavera", "Tulipanes de colores variados", "58000"},
            {"Ramo de Invierno", "Flores blancas y ramas de pino", "60000"},
            {"Edición Verano", "Flores tropicales y hojas verdes", "55000"},
            {"Ramo del Mes", "Selección especial del florista", "68000"},
            {"Ramo Exótico", "Orquídeas y anturios", "80000"},
            {"Ramo Fiesta", "Globos florales multicolor", "45000"},
            {"Colección Vintage", "Rosas vintage y lavanda", "72000"},
            {"Edición Premium", "Ramo gourmet con chocolate", "95000"}
        };

        List<Ramo> nuevos = new ArrayList<>();

        for (int i = (int) countPredefinidos; i < 10 && i < predefinidosData.length; i++) {
            Ramo r = new Ramo();
            r.setNombreRamo(predefinidosData[i][0]);
            r.setDescripcionCorta(predefinidosData[i][1]);
            r.setDescripcionRamo(predefinidosData[i][1]);
            r.setPrecioRamo(new java.math.BigDecimal(predefinidosData[i][2]));
            r.setDisponible(true);
            r.setCategoriaRamo(catPredefinidos.get());
            r.setFechaCreacion(java.time.LocalDateTime.now().minusDays((long) (Math.random() * 30)));
            r.setDetallesRamo(new ArrayList<>());
            r.setFotoRamo("");
            nuevos.add(r);
        }

        for (int i = (int) countTemporada; i < 10 && i < temporadaData.length; i++) {
            Ramo r = new Ramo();
            r.setNombreRamo(temporadaData[i][0]);
            r.setDescripcionCorta(temporadaData[i][1]);
            r.setDescripcionRamo(temporadaData[i][1]);
            r.setPrecioRamo(new java.math.BigDecimal(temporadaData[i][2]));
            r.setDisponible(true);
            r.setCategoriaRamo(catTemporada.get());
            r.setFechaCreacion(java.time.LocalDateTime.now().minusDays((long) (Math.random() * 20)));
            r.setDetallesRamo(new ArrayList<>());
            r.setFotoRamo("");
            nuevos.add(r);
        }

        if (!nuevos.isEmpty()) {
            ramoRepository.saveAll(nuevos);
        }
    }

    private RamoResponseDTO toResponseDTO(Ramo ramo, long reservadoActivo) {
        RamoResponseDTO dto = new RamoResponseDTO();
        dto.setId(ramo.getId());
        dto.setNombreRamo(ramo.getNombreRamo());
        dto.setPrecioRamo(ramo.getPrecioRamo());
        dto.setDescripcionRamo(ramo.getDescripcionRamo());
        dto.setDisponible(ramo.getDisponible());
        dto.setStock(ramo.getStock());
        dto.setStockReservado((int) Math.min(Integer.MAX_VALUE, reservadoActivo));
        dto.setStockVendible(reservaStockService.stockVendible(ramo, reservadoActivo));
        dto.setDisponibleEfectivo(reservaStockService.esDisponibleEfectivo(ramo, reservadoActivo));

        String foto = ramo.getFotoRamo();
        if (foto != null && foto.contains("cloudinary.com/demo")) {
            String[] flowerImages = {
                "https://images.unsplash.com/photo-1566378246598-5b11a0d486cc?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1490750967868-88aa4f44baee?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1526047932273-341f2a7631f9?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1582794543139-8ac9cb0f7b11?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1468327768560-75b778cbb551?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1487530811176-3780de880c2d?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1535842802993-71e182ad4f23?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1519378058457-4c29c926d6e8?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1559561853-084c0b1b6b88?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1561181286-d3fee7d55364?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1596815064285-7ed0c2216b5a?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1589123053640-8fd29e4a2c4e?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1549480017-d76466a0b2d0?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1594671146480-dc26e3086c4f?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1563241527-3004b7be0ffd?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1596436889106-be35e843f974?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1578956520118-613e9e8d45f1?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1567696153792-87f41e9b8823?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1559561853-084c0b1b6b88?w=400&h=300&fit=crop",
                "https://images.unsplash.com/photo-1470509037661-1e2d5e5f8b5f?w=400&h=300&fit=crop"
            };
            int idx = (int) (ramo.getId() % flowerImages.length);
            foto = flowerImages[idx];
        }
        dto.setFotoRamo(foto);

        if (ramo.getCategoriaRamo() != null) {
            dto.setCategoria(new CategoriaRamoDTO(
                    ramo.getCategoriaRamo().getId(),
                    ramo.getCategoriaRamo().getDescripcionCategoriaRamo(),
                    ramo.getCategoriaRamo().getColor()
            ));
        }

        if (ramo.getDetallesRamo() != null) {
            dto.setDetallesRamo(ramo.getDetallesRamo().stream().map(det -> {
                RamoResponseDTO.DetalleRamoResponseDTO detDTO = new RamoResponseDTO.DetalleRamoResponseDTO();
                detDTO.setId(det.getId());
                detDTO.setCantidad(det.getCantidad());

                if (det.getTipoFlor() != null) {
                    detDTO.setTipoFlor(new TipoFlorDTO(
                            det.getTipoFlor().getId(),
                            det.getTipoFlor().getDescripcionFlor(),
                            det.getTipoFlor().getPrecioUnidad(),
                            det.getTipoFlor().getPorcentajePorMayor(),
                            det.getTipoFlor().getIcono(),
                            det.getTipoFlor().getIconoColor()
                    ));
                }

                if (det.getColorFlor() != null) {
                    detDTO.setColorFlor(new ColorFlorDTO(
                            det.getColorFlor().getId(),
                            det.getColorFlor().getDescripcionColor()
                    ));
                }

                return detDTO;
            }).collect(Collectors.toList()));
        }

        dto.setColores(obtenerColoresDTO(ramo.getId()));
        dto.setAdiciones(obtenerAdicionesDTO(ramo.getId()));
        dto.setInsumos(consumoEstandarService.listarPorRamo(ramo.getId()));

        return dto;
    }

    /**
     * Lista los colores configurados para un ramo.
     * @author santiago
     */
    private List<ColorFlorDTO> obtenerColoresDTO(Long ramoId) {
        if (ramoId == null) {
            return Collections.emptyList();
        }
        return ramoColorRepository.findByRamoIdWithColor(ramoId).stream()
                .map(rc -> new ColorFlorDTO(rc.getColorFlor().getId(), rc.getColorFlor().getDescripcionColor()))
                .collect(Collectors.toList());
    }

    /**
     * Lista las adiciones del ramo con su precio de venta y disponibilidad efectiva.
     * @author santiago
     */
    private List<RamoAdicionDTO> obtenerAdicionesDTO(Long ramoId) {
        if (ramoId == null) {
            return Collections.emptyList();
        }
        return ramoAdicionRepository.findByRamoIdWithInventario(ramoId).stream()
                .filter(ra -> ra.getInventario() != null && ra.getInventario().getTipo() == TipoInsumo.ADICION)
                .map(ra -> {
                    Inventario insumo = ra.getInventario();
                    InventarioDTO invDto = inventarioService.toDTO(insumo);
                    BigDecimal precioVenta = invDto.getPrecioVenta() != null
                            ? invDto.getPrecioVenta() : invDto.getPrecioCosto();
                    return new RamoAdicionDTO(
                            insumo.getId(),
                            insumo.getNombreInventario(),
                            insumo.getDescripcionInventario(),
                            precioVenta,
                            insumo.getUnidadMedida(),
                            invDto.getStockVendible(),
                            inventarioService.adicionDisponible(insumo)
                    );
                })
                .collect(Collectors.toList());
    }
}
