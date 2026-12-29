package flores.eternas.backend.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import flores.eternas.backend.exception.StockInsuficienteException;
import flores.eternas.backend.model.enums.UnidadMedida;
import flores.eternas.backend.services.PedidoService;
import flores.eternas.backend.services.RamoService;

/**
 * Tests de integracion del endpoint publico de revalidacion de stock.
 *
 * @author santiago
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CatalogoStockControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RamoService ramoService;

    @MockitoBean
    private PedidoService pedidoService;

    @Test
    void testValidarStock_SinConflictos_DevuelveDisponible() throws Exception {
        when(pedidoService.validarStockPedido(any())).thenReturn(List.of());

        mockMvc.perform(post("/api/catalogo/validar-stock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"idRamo\":1,\"cantidad\":2}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.disponible").value(true))
                .andExpect(jsonPath("$.conflictos", hasSize(0)));
    }

    @Test
    void testValidarStock_ConConflictoDeInsumo_DevuelveDetalleConUnidad() throws Exception {
        var conflicto = StockInsuficienteException.DetalleStockInsuficiente.deInsumo(
                12L,
                "Cinta satin",
                new BigDecimal("2.5"),
                new BigDecimal("1.25"),
                UnidadMedida.METRO
        );
        when(pedidoService.validarStockPedido(any())).thenReturn(List.of(conflicto));

        mockMvc.perform(post("/api/catalogo/validar-stock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"floresPersonalizadas\":[{\"tipoFlorId\":1,\"cantidad\":1}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.disponible").value(false))
                .andExpect(jsonPath("$.conflictos", hasSize(1)))
                .andExpect(jsonPath("$.conflictos[0].recurso").value("INSUMO"))
                .andExpect(jsonPath("$.conflictos[0].inventarioId").value(12))
                .andExpect(jsonPath("$.conflictos[0].nombre").value("Cinta satin"))
                .andExpect(jsonPath("$.conflictos[0].solicitado").value(2.5))
                .andExpect(jsonPath("$.conflictos[0].disponible").value(1.25))
                .andExpect(jsonPath("$.conflictos[0].unidadMedida").value("METRO"));
    }
}
