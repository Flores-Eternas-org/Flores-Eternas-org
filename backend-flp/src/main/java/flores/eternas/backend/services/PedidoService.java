package flores.eternas.backend.services;

import flores.eternas.backend.dto.ComposicionRamoDTO;
import flores.eternas.backend.dto.CrearPedidoRequest;
import flores.eternas.backend.dto.PedidoRequestDTO;
import flores.eternas.backend.dto.PedidoResponseDTO;
import flores.eternas.backend.exception.StockInsuficienteException;
import flores.eternas.backend.exception.ValidacionException;
import flores.eternas.backend.model.*;
import flores.eternas.backend.model.enums.Estado;
import flores.eternas.backend.model.enums.TipoInsumo;
import flores.eternas.backend.repository.*;
import jakarta.persistence.EntityNotFoundException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PedidoService {

    private static final Logger log = LoggerFactory.getLogger(PedidoService.class);

    private final TipoFlorRepository tipoFlorRepository;
    private final ColorFlorRepository colorFlorRepository;
    private final InventarioRepository inventarioRepository;
    private final RamoRepository ramoRepository;
    private final PedidoRepository pedidoRepository;
    private final CategoriaRamoRepository categoriaRamoRepository;
    private final DetalleAnadidoRepository detalleAnadidoRepository;
    private final DetallePedidoRepository detallePedidoRepository;
    private final DetallePedidoAdicionRepository detallePedidoAdicionRepository;
    private final RamoColorRepository ramoColorRepository;
    private final RamoAdicionRepository ramoAdicionRepository;
    private final PersonaRepository personaRepository;
    private final EmailService emailService;
    private final ReservaStockService reservaStockService;
    private final ReservaInsumoService reservaInsumoService;
    private final TipoFlorService tipoFlorService;
    private final PromocionService promocionService;
    private final ZonaEnvioService zonaEnvioService;
    private final TiendaService tiendaService;

    @Value("${frontend.url}")
    private String frontendUrl;

    public PedidoService(
            TipoFlorRepository tipoFlorRepository,
            ColorFlorRepository colorFlorRepository,
            InventarioRepository inventarioRepository,
            RamoRepository ramoRepository,
            PedidoRepository pedidoRepository,
            CategoriaRamoRepository categoriaRamoRepository,
            DetalleAnadidoRepository detalleAnadidoRepository,
            DetallePedidoRepository detallePedidoRepository,
            DetallePedidoAdicionRepository detallePedidoAdicionRepository,
            RamoColorRepository ramoColorRepository,
            RamoAdicionRepository ramoAdicionRepository,
            PersonaRepository personaRepository,
            EmailService emailService,
            ReservaStockService reservaStockService,
            ReservaInsumoService reservaInsumoService,
            TipoFlorService tipoFlorService,
            PromocionService promocionService,
            ZonaEnvioService zonaEnvioService,
            TiendaService tiendaService) {
        this.tipoFlorRepository = tipoFlorRepository;
        this.colorFlorRepository = colorFlorRepository;
        this.inventarioRepository = inventarioRepository;
        this.ramoRepository = ramoRepository;
        this.pedidoRepository = pedidoRepository;
        this.categoriaRamoRepository = categoriaRamoRepository;
        this.detalleAnadidoRepository = detalleAnadidoRepository;
        this.detallePedidoRepository = detallePedidoRepository;
        this.detallePedidoAdicionRepository = detallePedidoAdicionRepository;
        this.ramoColorRepository = ramoColorRepository;
        this.ramoAdicionRepository = ramoAdicionRepository;
        this.personaRepository = personaRepository;
        this.emailService = emailService;
        this.reservaStockService = reservaStockService;
        this.reservaInsumoService = reservaInsumoService;
        this.tipoFlorService = tipoFlorService;
        this.promocionService = promocionService;
        this.zonaEnvioService = zonaEnvioService;
        this.tiendaService = tiendaService;
    }

    private void validarVentasActivas() {
        if (!tiendaService.ventasActivas()) {
            String mensaje = tiendaService.mensajePausaSiAplica();
            throw new ValidacionException(mensaje != null && !mensaje.isBlank()
                    ? mensaje
                    : "Las ventas están pausadas temporalmente. Intenta nuevamente más tarde.");
        }
    }

    @Transactional(readOnly = true)
    public List<PedidoResponseDTO> listarPedidos() {
        List<Pedido> pedidos = pedidoRepository.findAllByOrderByFechaCreacionDesc();
        return pedidos.stream().map(this::toResponseDTO).collect(java.util.stream.Collectors.toList());
    }

    @Transactional
    public Pedido crearPedidoPersonalizadoPendiente(CrearPedidoRequest request) {
        validarVentasActivas();
        if (request.getFlores() == null || request.getFlores().isEmpty()) {
            throw new ValidacionException("Debe incluir al menos una flor en el pedido.");
        }

        BigDecimal precioTotalFlores = BigDecimal.ZERO;
        BigDecimal precioAdiciones = BigDecimal.ZERO;
        Map<Long, Integer> cantidadesPorTipoFlor = new LinkedHashMap<>();
        Map<Long, BigDecimal> consumoAdiciones = new LinkedHashMap<>();

        StringBuilder adicionesJson = new StringBuilder();
        if (request.getAdiciones() != null && !request.getAdiciones().isEmpty()) {
            adicionesJson.append("[");
            for (int i = 0; i < request.getAdiciones().size(); i++) {
                var adicionReq = request.getAdiciones().get(i);
                if (adicionReq == null || adicionReq.getInventarioId() == null) {
                    throw new ValidacionException("Cada adición debe indicar un insumo válido.");
                }
                int cantidadAdicion = adicionReq.getCantidad() != null ? adicionReq.getCantidad() : 1;
                if (cantidadAdicion <= 0) {
                    throw new ValidacionException("La cantidad de cada adición debe ser mayor a cero.");
                }
                Inventario inventario = inventarioRepository.findById(adicionReq.getInventarioId())
                        .orElseThrow(() -> new RuntimeException("Adicion no encontrada"));
                validarAdicionVendible(inventario);
                consumoAdiciones.merge(inventario.getId(), BigDecimal.valueOf(cantidadAdicion), BigDecimal::add);

                BigDecimal precioUnitario = precioVentaEfectivo(inventario);
                BigDecimal subtotal = precioUnitario
                        .multiply(BigDecimal.valueOf(cantidadAdicion));
                precioAdiciones = precioAdiciones.add(subtotal);

                if (i > 0) adicionesJson.append(",");
                adicionesJson.append("{")
                        .append("\"nombre\":\"").append(escapeJson(inventario.getNombreInventario())).append("\",")
                        .append("\"cantidad\":").append(cantidadAdicion).append(",")
                        .append("\"precio\":").append(precioUnitario)
                        .append("}");
            }
            adicionesJson.append("]");
        }

        for (CrearPedidoRequest.ItemFlorRequest florReq : request.getFlores()) {
            TipoFlor tipoFlor = tipoFlorRepository.findById(florReq.getTipoFlorId())
                    .orElseThrow(() -> new RuntimeException("Tipo de flor no encontrado: " + florReq.getTipoFlorId()));
            cantidadesPorTipoFlor.merge(tipoFlor.getId(), florReq.getCantidad(), Integer::sum);
            if (cantidadesPorTipoFlor.size() > 2) {
                throw new ValidacionException("Un ramo personalizado admite como máximo 2 tipos de flor.");
            }

            BigDecimal precioTramo = tipoFlorService.resolverPrecioTotal(tipoFlor, florReq.getCantidad());
            precioTotalFlores = precioTotalFlores.add(precioTramo);
        }

        BigDecimal total = precioTotalFlores.add(precioAdiciones);

        Persona persona = null;
        if (request.getNombreCliente() != null && !request.getNombreCliente().isBlank()) {
            if (request.getCedula() != null && !request.getCedula().isBlank()) {
                persona = personaRepository.findByCedula(request.getCedula()).orElse(null);
            }
            if (persona == null) {
                persona = new Persona();
                persona.setNombreCliente(request.getNombreCliente());
                if (request.getCedula() != null) persona.setCedula(request.getCedula());
                if (request.getTelefono() != null) persona.setTelefono(normalizarTelefono(request.getTelefono()));
                persona = personaRepository.save(persona);
            } else {
                persona.setNombreCliente(request.getNombreCliente());
                if (request.getTelefono() != null) {
                    persona.setTelefono(normalizarTelefono(request.getTelefono()));
                }
                persona = personaRepository.save(persona);
            }
        }

        LocalDate hoy = LocalDate.now();
        LocalDate fechaMinima = sumarDiasHabiles(hoy, 5);
        LocalDate fechaEntrega;
        if (request.getFechaEntrega() != null) {
            try {
                fechaEntrega = LocalDate.parse(request.getFechaEntrega());
                if (fechaEntrega.isBefore(fechaMinima)) {
                    throw new ValidacionException("La fecha de entrega debe ser al menos 5 días hábiles después de hoy.");
                }
            } catch (Exception e) {
                if (e instanceof ValidacionException) throw e;
                throw new ValidacionException("Fecha de entrega inválida.");
            }
        } else {
            fechaEntrega = fechaMinima;
        }

        validarConsentimiento(request.getAceptaTratamientoDatos());

        Pedido pedido = new Pedido();
        aplicarTotales(pedido, total, request.getTipoEntrega(), request.getBarrioEntrega(),
                request.getCiudad(), request.getAceptaTratamientoDatos(), request.getVersionPoliticaDatos());
        pedido.setDireccionEntrega(request.getDireccionEntrega());
        pedido.setCiudad(request.getCiudad());
        pedido.setRegion(request.getRegion());
        pedido.setFechaEntrega(fechaEntrega);
        pedido.setEstado(Estado.EN_PROCESO);
        pedido.setMontoPagado(BigDecimal.ZERO);
        pedido.setEmailCliente(request.getEmailCliente());
        pedido.setPagoToken(UUID.randomUUID().toString());
        pedido.setTipoPedido("PERSONALIZADO");
        pedido.setFechaCreacion(LocalDateTime.now());
        if (persona != null) {
            pedido.setCliente(persona);
        }
        pedido = pedidoRepository.save(pedido);

        for (CrearPedidoRequest.ItemFlorRequest florReq : request.getFlores()) {
            TipoFlor tipoFlor = tipoFlorRepository.findById(florReq.getTipoFlorId())
                    .orElseThrow(() -> new RuntimeException("Tipo de flor no encontrado: " + florReq.getTipoFlorId()));

            ColorFlor colorFlor = null;
            if (florReq.getColorFlorId() != null) {
                colorFlor = colorFlorRepository.findById(florReq.getColorFlorId())
                        .orElseThrow(() -> new RuntimeException("Color de flor no encontrado: " + florReq.getColorFlorId()));
            }

            DetallePedido detallePedido = new DetallePedido();
            detallePedido.setPedido(pedido);
            detallePedido.setTipoFlor(tipoFlor.getDescripcionFlor());
            detallePedido.setColorFlor(colorFlor != null ? colorFlor.getDescripcionColor() : null);
            detallePedido.setCantidadFlores(florReq.getCantidad());
            detallePedido.setAdicionesJson(adicionesJson.length() > 0 ? adicionesJson.toString() : null);
            detallePedidoRepository.save(detallePedido);
        }

        reservaInsumoService.reservarParaPedido(pedido.getId(), consumoAdiciones);

        return pedido;
    }

    @Transactional(readOnly = true)
    public PedidoResponseDTO obtenerPedidoPorToken(String token) {
        Pedido pedido = pedidoRepository.findByPagoToken(token)
                .orElseThrow(() -> new EntityNotFoundException("Pedido no encontrado para el token: " + token));
        return toResponseDTO(pedido);
    }

    @Transactional
    public Pedido crearPedidoPendiente(PedidoRequestDTO request) {
        validarVentasActivas();
        LocalDate hoy = LocalDate.now();
        boolean tienePersonalizados = request.getFloresPersonalizadas() != null && !request.getFloresPersonalizadas().isEmpty();

        if (tienePersonalizados) {
            LocalDate fechaMinima = sumarDiasHabiles(hoy, 5);
            if (request.getFechaEntrega() == null || request.getFechaEntrega().isBefore(fechaMinima)) {
                throw new ValidacionException("La fecha de entrega debe ser al menos 5 días hábiles después de hoy.");
            }
        } else {
            if (request.getFechaEntrega() == null || request.getFechaEntrega().isBefore(hoy)) {
                throw new ValidacionException("La fecha de entrega no puede ser anterior a hoy.");
            }
        }

        Persona persona;

        if (tienePersonalizados && request.getCedulaCliente() != null && !request.getCedulaCliente().isBlank()) {
            persona = personaRepository.findByCedula(request.getCedulaCliente()).orElse(null);
            if (persona == null) {
                persona = new Persona();
                persona.setCedula(request.getCedulaCliente());
                persona.setNombreCliente(request.getNombreCliente());
                persona.setTelefono(normalizarTelefono(request.getTelefonoCliente()));
                persona = personaRepository.save(persona);
            } else {
                persona.setNombreCliente(request.getNombreCliente());
                if (request.getTelefonoCliente() != null) {
                    persona.setTelefono(normalizarTelefono(request.getTelefonoCliente()));
                }
                persona = personaRepository.save(persona);
            }
        } else {
            persona = new Persona();
            persona.setNombreCliente(request.getNombreCliente());
            persona.setTelefono(null);
            persona.setCedula(null);
            persona.setFechaNacimiento(null);
            persona = personaRepository.save(persona);
        }

        BigDecimal total = BigDecimal.ZERO;
        List<DetallePedido> detalles = new ArrayList<>();
        List<List<DetallePedidoAdicion>> adicionesPorDetalle = new ArrayList<>();
        Map<Long, Integer> cantidadesPorRamo = new LinkedHashMap<>();
        Map<Long, BigDecimal> consumoInsumos = new LinkedHashMap<>();

        if (request.getItems() != null) {
            for (PedidoRequestDTO.ItemPedidoDTO itemReq : request.getItems()) {
                if (itemReq == null || itemReq.getIdRamo() == null) {
                    throw new ValidacionException("Cada ítem del pedido debe indicar un ramo válido.");
                }
                if (itemReq.getCantidad() == null || itemReq.getCantidad() <= 0) {
                    throw new ValidacionException("La cantidad de cada ramo debe ser mayor a cero.");
                }
                Ramo ramo = ramoRepository.findById(itemReq.getIdRamo())
                        .orElseThrow(() -> new EntityNotFoundException("Ramo no encontrado: " + itemReq.getIdRamo()));

                String colorRamo = null;
                if (itemReq.getColorId() != null) {
                    ColorFlor color = colorFlorRepository.findById(itemReq.getColorId())
                            .orElseThrow(() -> new EntityNotFoundException("Color no encontrado: " + itemReq.getColorId()));
                    if (!ramoColorRepository.existsByRamoIdAndColorFlorId(ramo.getId(), itemReq.getColorId())) {
                        throw new ValidacionException("El color seleccionado no está disponible para este ramo.");
                    }
                    colorRamo = color.getDescripcionColor();
                }

                BigDecimal subtotal = ramo.getPrecioRamo().multiply(BigDecimal.valueOf(itemReq.getCantidad()));
                total = total.add(subtotal);
                cantidadesPorRamo.merge(ramo.getId(), itemReq.getCantidad(), Integer::sum);

                List<DetallePedidoAdicion> adicionesDetalle = new ArrayList<>();
                if (itemReq.getAdiciones() != null) {
                    for (PedidoRequestDTO.AdicionRequest adiReq : itemReq.getAdiciones()) {
                        if (adiReq == null || adiReq.getInventarioId() == null) {
                            throw new ValidacionException("Cada adición debe indicar un insumo válido.");
                        }
                        int cantidadPorRamo = adiReq.getCantidad() != null ? adiReq.getCantidad() : 1;
                        if (cantidadPorRamo <= 0) {
                            throw new ValidacionException("La cantidad de cada adición debe ser mayor a cero.");
                        }
                        if (!ramoAdicionRepository.existsByRamoIdAndInventarioId(ramo.getId(), adiReq.getInventarioId())) {
                            throw new ValidacionException("La adición seleccionada no está disponible para este ramo.");
                        }
                        Inventario adicion = inventarioRepository.findById(adiReq.getInventarioId())
                                .orElseThrow(() -> new EntityNotFoundException("Adici��n no encontrada: " + adiReq.getInventarioId()));
                        validarAdicionVendible(adicion);
                        int cantidadTotal = cantidadPorRamo * itemReq.getCantidad();
                        BigDecimal precioUnitario = precioVentaEfectivo(adicion);
                        BigDecimal subtotalAdicion = precioUnitario.multiply(BigDecimal.valueOf(cantidadTotal));
                        total = total.add(subtotalAdicion);
                        consumoInsumos.merge(adicion.getId(), BigDecimal.valueOf(cantidadTotal), BigDecimal::add);

                        DetallePedidoAdicion detalleAdicion = new DetallePedidoAdicion();
                        detalleAdicion.setInventario(adicion);
                        detalleAdicion.setNombreAdicion(adicion.getNombreInventario());
                        detalleAdicion.setCantidad(cantidadTotal);
                        detalleAdicion.setPrecioUnitario(precioUnitario);
                        detalleAdicion.setSubtotal(subtotalAdicion);
                        adicionesDetalle.add(detalleAdicion);
                    }
                }

                DetallePedido detalle = new DetallePedido();
                detalle.setRamo(ramo);
                detalle.setCantidad(itemReq.getCantidad());
                detalle.setColorRamo(colorRamo);
                detalle.setPedido(null);
                detalles.add(detalle);
                adicionesPorDetalle.add(adicionesDetalle);
            }
        }

        StringBuilder adicionesJson = new StringBuilder();
        if (tienePersonalizados) {
            if (request.getAdicionesPersonalizadas() != null && !request.getAdicionesPersonalizadas().isEmpty()) {
                adicionesJson.append("[");
                for (int i = 0; i < request.getAdicionesPersonalizadas().size(); i++) {
                    var adicionReq = request.getAdicionesPersonalizadas().get(i);
                    if (adicionReq == null || adicionReq.getInventarioId() == null) {
                        throw new ValidacionException("Cada adición debe indicar un insumo válido.");
                    }
                    int cantidadAdicion = adicionReq.getCantidad() != null ? adicionReq.getCantidad() : 1;
                    if (cantidadAdicion <= 0) {
                        throw new ValidacionException("La cantidad de cada adición debe ser mayor a cero.");
                    }
                    Inventario inventario = inventarioRepository.findById(adicionReq.getInventarioId())
                            .orElseThrow(() -> new RuntimeException("Adicion no encontrada"));
                    validarAdicionVendible(inventario);

                    BigDecimal precioUnitario = precioVentaEfectivo(inventario);
                    BigDecimal subtotal = precioUnitario
                            .multiply(BigDecimal.valueOf(cantidadAdicion));
                    total = total.add(subtotal);

                    if (i > 0) adicionesJson.append(",");
                    adicionesJson.append("{")
                            .append("\"nombre\":\"").append(escapeJson(inventario.getNombreInventario())).append("\",")
                            .append("\"cantidad\":").append(cantidadAdicion).append(",")
                            .append("\"precio\":").append(precioUnitario)
                            .append("}");
                }
                adicionesJson.append("]");
            }

            Map<Long, Integer> cantidadesPorTipoFlor = new LinkedHashMap<>();
            Map<Long, Integer> cantidadesPorAdicion = new LinkedHashMap<>();
            for (CrearPedidoRequest.ItemFlorRequest florReq : request.getFloresPersonalizadas()) {
                if (florReq.getTipoFlorId() != null && florReq.getCantidad() != null) {
                    cantidadesPorTipoFlor.merge(florReq.getTipoFlorId(), florReq.getCantidad(), Integer::sum);
                }
            }
            if (cantidadesPorTipoFlor.size() > 2) {
                throw new ValidacionException("Un ramo personalizado admite como máximo 2 tipos de flor.");
            }
            if (request.getAdicionesPersonalizadas() != null) {
                for (PedidoRequestDTO.AdicionRequest adicionReq : request.getAdicionesPersonalizadas()) {
                    if (adicionReq.getInventarioId() != null && adicionReq.getCantidad() != null) {
                        cantidadesPorAdicion.merge(adicionReq.getInventarioId(), adicionReq.getCantidad(), Integer::sum);
                    }
                }
            }
            cantidadesPorAdicion.forEach((insumoId, cantidadInsumo) ->
                    consumoInsumos.merge(insumoId, BigDecimal.valueOf(cantidadInsumo), BigDecimal::add));

            String adicionesStr = adicionesJson.length() > 0 ? adicionesJson.toString() : null;
            for (CrearPedidoRequest.ItemFlorRequest florReq : request.getFloresPersonalizadas()) {
                TipoFlor tipoFlor = tipoFlorRepository.findById(florReq.getTipoFlorId())
                        .orElseThrow(() -> new RuntimeException("Tipo de flor no encontrado: " + florReq.getTipoFlorId()));

                BigDecimal precioTramo = tipoFlorService.resolverPrecioTotal(tipoFlor, florReq.getCantidad());
                total = total.add(precioTramo);

                ColorFlor colorFlor = null;
                if (florReq.getColorFlorId() != null) {
                    colorFlor = colorFlorRepository.findById(florReq.getColorFlorId())
                            .orElseThrow(() -> new RuntimeException("Color de flor no encontrado: " + florReq.getColorFlorId()));
                }

                DetallePedido detalle = new DetallePedido();
                detalle.setPedido(null);
                detalle.setTipoFlor(tipoFlor.getDescripcionFlor());
                detalle.setColorFlor(colorFlor != null ? colorFlor.getDescripcionColor() : null);
                detalle.setCantidadFlores(florReq.getCantidad());
                detalle.setAdicionesJson(adicionesStr);
                detalles.add(detalle);
                adicionesPorDetalle.add(new ArrayList<>());
            }
        }

        validarConsentimiento(request.getAceptaTratamientoDatos());

        Pedido pedido = new Pedido();
        aplicarTotales(pedido, total, request.getTipoEntrega(), request.getBarrioEntrega(),
                request.getCiudad(), request.getAceptaTratamientoDatos(), request.getVersionPoliticaDatos());
        pedido.setDireccionEntrega(request.getDireccionEntrega());
        pedido.setFechaEntrega(request.getFechaEntrega());
        pedido.setFechaCreacion(LocalDateTime.now());
        pedido.setCliente(persona);
        pedido.setMetodoPago(null);
        pedido.setMontoPagado(BigDecimal.ZERO);
        pedido.setTipoPedido(request.getTipoPedido());
        pedido.setEmailCliente(request.getEmailCliente());
        pedido.setCiudad(request.getCiudad());
        pedido.setRegion(request.getRegion());
        pedido.setEstado(Estado.EN_PROCESO);
        pedido.setPagoToken(UUID.randomUUID().toString());
        pedido = pedidoRepository.save(pedido);

        for (int i = 0; i < detalles.size(); i++) {
            DetallePedido detalle = detalles.get(i);
            detalle.setPedido(pedido);
            DetallePedido guardado = detallePedidoRepository.save(detalle);
            if (i < adicionesPorDetalle.size()) {
                for (DetallePedidoAdicion adicion : adicionesPorDetalle.get(i)) {
                    adicion.setDetallePedido(guardado);
                    detallePedidoAdicionRepository.save(adicion);
                }
            }
        }

        if (!cantidadesPorRamo.isEmpty()) {
            reservaStockService.reservarParaPedido(pedido.getId(), cantidadesPorRamo);
        }
        reservaInsumoService.reservarParaPedido(pedido.getId(), consumoInsumos);

        return pedido;
    }

    /**
     * Calcula conflictos de disponibilidad de ramos e insumos para un carrito sin
     * crear pedido ni reservas. Usa la misma lógica de consumo y reservas vigentes
     * que la creación real del pedido.
     *
     * @param request datos del carrito (items y/o flores/adiciones personalizadas)
     * @return lista de detalles de stock insuficiente (vacía si todo está disponible)
     * @author santiago
     */
    @Transactional(readOnly = true)
    public List<StockInsuficienteException.DetalleStockInsuficiente> validarStockPedido(PedidoRequestDTO request) {
        Map<Long, Integer> cantidadesPorRamo = new LinkedHashMap<>();
        Map<Long, BigDecimal> consumoInsumos = new LinkedHashMap<>();

        if (request != null) {
            if (request.getItems() != null) {
                for (PedidoRequestDTO.ItemPedidoDTO itemReq : request.getItems()) {
                    if (itemReq == null || itemReq.getIdRamo() == null) {
                        throw new ValidacionException("Cada ítem del pedido debe indicar un ramo válido.");
                    }
                    if (itemReq.getCantidad() == null || itemReq.getCantidad() <= 0) {
                        throw new ValidacionException("La cantidad de cada ramo debe ser mayor a cero.");
                    }
                    Ramo ramo = ramoRepository.findById(itemReq.getIdRamo())
                            .orElseThrow(() -> new EntityNotFoundException("Ramo no encontrado: " + itemReq.getIdRamo()));

                    if (itemReq.getColorId() != null) {
                        colorFlorRepository.findById(itemReq.getColorId())
                                .orElseThrow(() -> new EntityNotFoundException("Color no encontrado: " + itemReq.getColorId()));
                        if (!ramoColorRepository.existsByRamoIdAndColorFlorId(ramo.getId(), itemReq.getColorId())) {
                            throw new ValidacionException("El color seleccionado no está disponible para este ramo.");
                        }
                    }

                    cantidadesPorRamo.merge(ramo.getId(), itemReq.getCantidad(), Integer::sum);

                    if (itemReq.getAdiciones() != null) {
                        for (PedidoRequestDTO.AdicionRequest adiReq : itemReq.getAdiciones()) {
                            if (adiReq == null || adiReq.getInventarioId() == null) {
                                throw new ValidacionException("Cada adición debe indicar un insumo válido.");
                            }
                            int cantidadPorRamo = adiReq.getCantidad() != null ? adiReq.getCantidad() : 1;
                            if (cantidadPorRamo <= 0) {
                                throw new ValidacionException("La cantidad de cada adición debe ser mayor a cero.");
                            }
                            if (!ramoAdicionRepository.existsByRamoIdAndInventarioId(ramo.getId(), adiReq.getInventarioId())) {
                                throw new ValidacionException("La adición seleccionada no está disponible para este ramo.");
                            }
                            Inventario adicionVal = inventarioRepository.findById(adiReq.getInventarioId())
                                    .orElseThrow(() -> new EntityNotFoundException("Adici��n no encontrada: " + adiReq.getInventarioId()));
                            validarAdicionVendible(adicionVal);
                            int cantidadTotal = cantidadPorRamo * itemReq.getCantidad();
                            consumoInsumos.merge(adiReq.getInventarioId(), BigDecimal.valueOf(cantidadTotal), BigDecimal::add);
                        }
                    }
                }
            }

            boolean tienePersonalizados = request.getFloresPersonalizadas() != null
                    && !request.getFloresPersonalizadas().isEmpty();
            if (tienePersonalizados) {
                Map<Long, Integer> cantidadesPorTipoFlor = new LinkedHashMap<>();
                Map<Long, Integer> cantidadesPorAdicion = new LinkedHashMap<>();
                for (CrearPedidoRequest.ItemFlorRequest florReq : request.getFloresPersonalizadas()) {
                    if (florReq == null || florReq.getTipoFlorId() == null) {
                        throw new ValidacionException("Cada flor debe indicar un tipo de flor válido.");
                    }
                    if (florReq.getCantidad() == null || florReq.getCantidad() <= 0) {
                        throw new ValidacionException("La cantidad de cada flor debe ser mayor a cero.");
                    }
                    cantidadesPorTipoFlor.merge(florReq.getTipoFlorId(), florReq.getCantidad(), Integer::sum);
                }
                if (cantidadesPorTipoFlor.size() > 2) {
                    throw new ValidacionException("Un ramo personalizado admite como máximo 2 tipos de flor.");
                }
                if (request.getAdicionesPersonalizadas() != null) {
                    for (PedidoRequestDTO.AdicionRequest adicionReq : request.getAdicionesPersonalizadas()) {
                        if (adicionReq == null || adicionReq.getInventarioId() == null) {
                            throw new ValidacionException("Cada adición debe indicar un insumo válido.");
                        }
                        int cantidad = adicionReq.getCantidad() != null ? adicionReq.getCantidad() : 1;
                        if (cantidad <= 0) {
                            throw new ValidacionException("La cantidad de cada adición debe ser mayor a cero.");
                        }
                        Inventario adicionVal = inventarioRepository.findById(adicionReq.getInventarioId())
                                .orElseThrow(() -> new EntityNotFoundException("Adici��n no encontrada: " + adicionReq.getInventarioId()));
                        validarAdicionVendible(adicionVal);
                        cantidadesPorAdicion.merge(adicionReq.getInventarioId(), cantidad, Integer::sum);
                    }
                }
                cantidadesPorAdicion.forEach((insumoId, cantidadInsumo) ->
                        consumoInsumos.merge(insumoId, BigDecimal.valueOf(cantidadInsumo), BigDecimal::add));
            }
        }

        List<StockInsuficienteException.DetalleStockInsuficiente> conflictos = new ArrayList<>();
        Instant ahora = Instant.now();

        List<Long> ramosIds = new ArrayList<>(cantidadesPorRamo.keySet());
        Collections.sort(ramosIds);
        for (Long ramoId : ramosIds) {
            Ramo ramo = ramoRepository.findById(ramoId)
                    .orElseThrow(() -> new EntityNotFoundException("Ramo no encontrado: " + ramoId));
            int cantidad = cantidadesPorRamo.get(ramoId);
            long reservado = reservaStockService.reservadoActivo(ramoId, ahora);
            boolean disponible = reservaStockService.esDisponibleEfectivo(ramo, reservado);
            Integer vendible = reservaStockService.stockVendible(ramo, reservado);
            if (!disponible || (vendible != null && vendible < cantidad)) {
                int disponibleFinal = disponible ? (vendible != null ? vendible : cantidad) : 0;
                conflictos.add(StockInsuficienteException.DetalleStockInsuficiente.deRamo(
                        ramoId, ramo.getNombreRamo(), cantidad, disponibleFinal));
            }
        }

        List<Long> insumosIds = new ArrayList<>(consumoInsumos.keySet());
        Collections.sort(insumosIds);
        for (Long insumoId : insumosIds) {
            BigDecimal cantidad = consumoInsumos.get(insumoId);
            if (cantidad == null || cantidad.signum() <= 0) {
                continue;
            }
            Inventario insumo = inventarioRepository.findById(insumoId)
                    .orElseThrow(() -> new EntityNotFoundException("Insumo no encontrado: " + insumoId));
            boolean disponible = insumo.getEstado() == Estado.DISPONIBLE;
            if (insumo.getStock() == null) {
                if (!disponible) {
                    conflictos.add(StockInsuficienteException.DetalleStockInsuficiente.deInsumo(
                            insumoId, insumo.getNombreInventario(), cantidad, BigDecimal.ZERO, insumo.getUnidadMedida()));
                }
                continue;
            }
            BigDecimal reservado = reservaInsumoService.reservadoActivo(insumoId, ahora);
            BigDecimal vendible = insumo.getStock().subtract(reservado).max(BigDecimal.ZERO);
            if (!disponible || vendible.compareTo(cantidad) < 0) {
                conflictos.add(StockInsuficienteException.DetalleStockInsuficiente.deInsumo(
                        insumoId,
                        insumo.getNombreInventario(),
                        cantidad,
                        disponible ? vendible : BigDecimal.ZERO,
                        insumo.getUnidadMedida()
                ));
            }
        }

        return conflictos;
    }

    @Transactional(readOnly = true)
    public PedidoResponseDTO obtenerPedido(Long id) {
        Pedido pedido = pedidoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Pedido no encontrado: " + id));
        return toResponseDTO(pedido);
    }

    @Transactional
    public PedidoResponseDTO actualizarEstadoPedido(Long id, String nuevoEstado) {
        Pedido pedido = pedidoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Pedido no encontrado: " + id));

        Estado estado;
        try {
            estado = Estado.valueOf(nuevoEstado.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Estado invalido: " + nuevoEstado);
        }

        pedido.setEstado(estado);
        pedido = pedidoRepository.save(pedido);

        if (estado == Estado.CANCELADO) {
            reservaStockService.liberarReservasPedido(pedido.getId(), "Pedido cancelado");
            reservaInsumoService.liberarReservasPedido(pedido.getId(), "Pedido cancelado");
        }

        enviarNotificacionEstado(pedido, estado);

        return toResponseDTO(pedido);
    }

    private void enviarNotificacionEstado(Pedido pedido, Estado estado) {
        String email = pedido.getEmailCliente();
        if (email == null || email.isBlank()) return;

        String asunto;
        String cuerpo;

        switch (estado) {
            case EN_PROCESO:
                asunto = "Pedido #" + pedido.getId() + " en proceso";
                cuerpo = EmailTemplates.notificacionEnProceso(pedido.getId(), frontendUrl);
                break;
            case EN_PREPARACION:
                asunto = "Tu pedido #" + pedido.getId() + " está en preparación";
                cuerpo = EmailTemplates.notificacionEnPreparacion(pedido.getId(), frontendUrl);
                break;
            case PENDIENTE_DE_ENTREGA:
                asunto = "Pedido #" + pedido.getId() + " listo para entrega";
                BigDecimal pendiente = pedido.getTotalPedido().subtract(pedido.getMontoPagado());
                cuerpo = EmailTemplates.notificacionPendienteEntrega(pedido.getId(), pendiente, frontendUrl, pedido.getPagoToken());
                break;
            case ENTREGADO:
                asunto = "¡Pedido #" + pedido.getId() + " entregado con éxito!";
                cuerpo = EmailTemplates.notificacionEntregado(pedido.getId(), frontendUrl);
                break;
            case CANCELADO:
                asunto = "Tu pedido #" + pedido.getId() + " ha sido cancelado";
                cuerpo = EmailTemplates.notificacionCancelado(pedido.getId(), frontendUrl);
                break;
            default:
                return;
        }

        emailService.enviarEmail(email, asunto, cuerpo);
        log.info("Notificación enviada a {} por estado {}", email, estado);
    }

    private void validarConsentimiento(Boolean aceptaTratamientoDatos) {
        if (Boolean.FALSE.equals(aceptaTratamientoDatos)) {
            throw new ValidacionException("Debes autorizar el tratamiento de tus datos personales para continuar.");
        }
    }

    /**
     * Calcula subtotal, descuento global vigente, costo de envio (domicilio o retiro)
     * y total final del pedido, y deja los valores listos en la entidad.
     */
    private void aplicarTotales(Pedido pedido, BigDecimal subtotal, String tipoEntrega,
                                String barrioEntrega, String ciudad,
                                Boolean aceptaTratamientoDatos, String versionPolitica) {
        BigDecimal subtotalSeguro = subtotal != null ? subtotal : BigDecimal.ZERO;
        LocalDate hoy = LocalDate.now();

        BigDecimal porcentaje = BigDecimal.ZERO;
        DescuentoGlobal descuentoVigente = promocionService.descuentoVigenteEntidad(hoy);
        if (descuentoVigente != null && descuentoVigente.getPorcentaje() != null
                && descuentoVigente.getPorcentaje().signum() > 0) {
            porcentaje = descuentoVigente.getPorcentaje();
        }
        BigDecimal descuento = subtotalSeguro
                .multiply(porcentaje)
                .divide(BigDecimal.valueOf(100), 0, java.math.RoundingMode.HALF_UP);

        BigDecimal costoEnvio = BigDecimal.ZERO;
        String entregaNormalizada = tipoEntrega != null ? tipoEntrega.trim().toUpperCase() : null;
        String barrioNormalizado = null;
        if (entregaNormalizada != null) {
            if (!entregaNormalizada.equals("DOMICILIO") && !entregaNormalizada.equals("RETIRO")) {
                throw new ValidacionException("Tipo de entrega inválido: " + tipoEntrega);
            }
            if (entregaNormalizada.equals("DOMICILIO")) {
                if (ciudad == null || !ciudad.trim().equalsIgnoreCase("Palmira")) {
                    throw new ValidacionException("Por el momento solo realizamos entregas a domicilio en Palmira.");
                }
                ZonaEnvio zona = zonaEnvioService.buscarActivaPorBarrio(ciudad.trim(), barrioEntrega);
                barrioNormalizado = zona.getBarrio();
                boolean domicilioGratis = promocionService.domicilioGratisVigenteEntidad(hoy) != null;
                costoEnvio = domicilioGratis
                        ? BigDecimal.ZERO
                        : (zona.getPrecioDomicilio() != null ? zona.getPrecioDomicilio() : BigDecimal.ZERO);
            }
        }

        BigDecimal total = subtotalSeguro.subtract(descuento).add(costoEnvio);
        if (total.signum() < 0) {
            total = BigDecimal.ZERO;
        }

        pedido.setSubtotal(subtotalSeguro);
        pedido.setDescuento(descuento);
        pedido.setPorcentajeDescuento(porcentaje);
        pedido.setCostoEnvio(costoEnvio);
        pedido.setTotalPedido(total);
        pedido.setTipoEntrega(entregaNormalizada);
        pedido.setBarrioEntrega(barrioNormalizado);
        pedido.setAceptaTratamientoDatos(aceptaTratamientoDatos);
        if (Boolean.TRUE.equals(aceptaTratamientoDatos)) {
            pedido.setFechaAceptacionDatos(LocalDateTime.now());
            pedido.setVersionPoliticaDatos(versionPolitica != null && !versionPolitica.isBlank()
                    ? versionPolitica : promocionService.getVersionPolitica());
        }
    }

    @Transactional(readOnly = true)
    public PedidoResponseDTO mapearPedido(Pedido pedido) {
        return toResponseDTO(pedido);
    }

    private LocalDate sumarDiasHabiles(LocalDate desde, int dias) {
        LocalDate resultado = desde;
        int agregados = 0;
        while (agregados < dias) {
            resultado = resultado.plusDays(1);
            if (resultado.getDayOfWeek() != DayOfWeek.SATURDAY && resultado.getDayOfWeek() != DayOfWeek.SUNDAY) {
                agregados++;
            }
        }
        return resultado;
    }

    private PedidoResponseDTO toResponseDTO(Pedido pedido) {
        PedidoResponseDTO dto = new PedidoResponseDTO();
        dto.setId(pedido.getId());
        dto.setTotal(pedido.getTotalPedido());
        dto.setMontoPagado(pedido.getMontoPagado());
        dto.setMontoPendiente(pedido.getTotalPedido() != null && pedido.getMontoPagado() != null
                ? pedido.getTotalPedido().subtract(pedido.getMontoPagado())
                : BigDecimal.ZERO);
        dto.setEstado(pedido.getEstado() != null ? pedido.getEstado().name() : null);
        dto.setTipoPedido(pedido.getTipoPedido());
        dto.setFechaEntrega(pedido.getFechaEntrega());
        dto.setFechaCreacion(pedido.getFechaCreacion());
        dto.setNombreCliente(pedido.getCliente() != null ? pedido.getCliente().getNombreCliente() : null);
        dto.setEmailCliente(pedido.getEmailCliente());
        dto.setDireccionEntrega(pedido.getDireccionEntrega());
        dto.setCiudad(pedido.getCiudad());
        dto.setRegion(pedido.getRegion());
        dto.setPagoToken(pedido.getPagoToken());
        dto.setRequiereRevision(Boolean.TRUE.equals(pedido.getRequiereRevision()));
        dto.setNotaRevision(pedido.getNotaRevision());
        dto.setMensaje(null);
        dto.setSubtotal(pedido.getSubtotal() != null ? pedido.getSubtotal() : pedido.getTotalPedido());
        dto.setDescuento(pedido.getDescuento() != null ? pedido.getDescuento() : BigDecimal.ZERO);
        dto.setPorcentajeDescuento(pedido.getPorcentajeDescuento());
        dto.setCostoEnvio(pedido.getCostoEnvio() != null ? pedido.getCostoEnvio() : BigDecimal.ZERO);
        dto.setTipoEntrega(pedido.getTipoEntrega());
        dto.setBarrioEntrega(pedido.getBarrioEntrega());
        dto.setAceptaTratamientoDatos(pedido.getAceptaTratamientoDatos());
        dto.setFechaAceptacionDatos(pedido.getFechaAceptacionDatos());
        dto.setItems(populateItems(pedido.getId()));
        return dto;
    }

    private List<PedidoResponseDTO.ItemPedidoDTO> populateItems(Long pedidoId) {
        List<PedidoResponseDTO.ItemPedidoDTO> items = new ArrayList<>();
        List<DetallePedido> detallesPedido = detallePedidoRepository.findByPedidoId(pedidoId);
        for (DetallePedido detalle : detallesPedido) {
            PedidoResponseDTO.ItemPedidoDTO item = new PedidoResponseDTO.ItemPedidoDTO();
            if (detalle.getRamo() != null) {
                Ramo ramo = detalle.getRamo();
                item.setNombreRamo(ramo.getNombreRamo());
                item.setCantidad(detalle.getCantidad());
                item.setPrecioUnitario(ramo.getPrecioRamo());
                if (ramo.getDetallesRamo() != null) {
                    List<ComposicionRamoDTO> flores = ramo.getDetallesRamo().stream()
                            .filter(dr -> dr.getTipoFlor() != null)
                            .map(dr -> new ComposicionRamoDTO(
                                    dr.getTipoFlor().getDescripcionFlor(),
                                    dr.getColorFlor() != null ? dr.getColorFlor().getDescripcionColor() : null,
                                    dr.getCantidad() != null ? dr.getCantidad() : 0,
                                    null
                            ))
                            .collect(java.util.stream.Collectors.toList());
                    item.setFlores(flores);
                }
            } else {
                item.setNombreRamo("Ramo Personalizado");
                item.setCantidad(detalle.getCantidadFlores());
                item.setPrecioUnitario(calcularPrecioUnitario(detalle.getTipoFlor(), detalle.getCantidadFlores()));
            }
            item.setTipoFlor(detalle.getTipoFlor());
            item.setColorFlor(detalle.getColorFlor());
            item.setColorRamo(detalle.getColorRamo());
            item.setAdicionesJson(detalle.getAdicionesJson());
            if (detalle.getId() != null) {
                List<DetallePedidoAdicion> adiciones = detallePedidoAdicionRepository
                        .findByDetallePedidoIdOrderByIdAsc(detalle.getId());
                if (!adiciones.isEmpty()) {
                    item.setAdiciones(adiciones.stream().map(adicion -> {
                        PedidoResponseDTO.AdicionPedidoDTO adicionDTO = new PedidoResponseDTO.AdicionPedidoDTO();
                        adicionDTO.setNombre(adicion.getNombreAdicion());
                        adicionDTO.setCantidad(adicion.getCantidad());
                        adicionDTO.setPrecioUnitario(adicion.getPrecioUnitario());
                        adicionDTO.setSubtotal(adicion.getSubtotal());
                        return adicionDTO;
                    }).collect(java.util.stream.Collectors.toList()));
                }
            }
            items.add(item);
        }
        return items;
    }

    /**
     * Precio de venta vigente de un insumo, con fallback al costo si no esta definido.
     * @author santiago
     */
    private void validarAdicionVendible(Inventario inventario) {
        if (inventario.getTipo() != TipoInsumo.ADICION) {
            throw new ValidacionException("El insumo seleccionado no es una adicion valida.");
        }
        if (inventario.getEstado() != Estado.DISPONIBLE) {
            throw new ValidacionException("La adicion seleccionada no esta disponible.");
        }
    }

    private BigDecimal precioVentaEfectivo(Inventario inventario) {
        if (inventario.getPrecioVenta() != null) {
            return inventario.getPrecioVenta();
        }
        return inventario.getPrecioCosto() != null ? inventario.getPrecioCosto() : BigDecimal.ZERO;
    }

    private BigDecimal calcularPrecioUnitario(String tipoFlor, Integer cantidad) {
        if (tipoFlor == null || tipoFlor.isBlank() || cantidad == null || cantidad <= 0) return BigDecimal.ZERO;
        for (TipoFlor flor : tipoFlorRepository.findAll()) {
            if (!tipoFlor.equals(flor.getDescripcionFlor())) continue;
            var dto = tipoFlorService.obtenerPorId(flor.getId());
            var tiers = dto.getPrecios() != null ? dto.getPrecios() : List.<flores.eternas.backend.dto.TipoFlorPrecioDTO>of();
            var tier = tiers.stream()
                    .filter(p -> p.getCantidad() != null && p.getCantidad() == cantidad)
                    .findFirst()
                    .orElse(null);
            if (tier != null) {
                return tier.getPrecio().divide(BigDecimal.valueOf(cantidad), 4, java.math.RoundingMode.HALF_UP);
            }
            if (tiers.isEmpty() && cantidad == 1 && flor.getPrecioUnidad() != null) {
                return flor.getPrecioUnidad();
            }
        }
        return BigDecimal.ZERO;
    }

    private String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    /**
     * Normaliza el número de teléfono agregando el prefijo nacional +57
     * (Colombia) por defecto cuando el número es local de 10 dígitos.
     * @param telefono número crudo ingresado por el cliente
     * @return número normalizado con prefijo +57, o el valor original
     * @author santiago
     */
    private String normalizarTelefono(String telefono) {
        if (telefono == null || telefono.isBlank()) return telefono;
        String digitos = telefono.replaceAll("[^0-9]", "");
        if (digitos.startsWith("57") && digitos.length() == 12) {
            return "+57 " + digitos.substring(2);
        }
        if (digitos.length() == 10) {
            return "+57 " + digitos;
        }
        return telefono.trim();
    }
}
