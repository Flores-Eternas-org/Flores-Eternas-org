package flores.eternas.backend.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import flores.eternas.backend.model.Pedido;
import flores.eternas.backend.services.PedidoService;
import flores.eternas.backend.services.ReservaStockService;
import flores.eternas.backend.services.WompiService;

/**
 * Pruebas de integracion del contrato HTTP de {@link WompiController}
 * para el error 409 de stock insuficiente.
 * @author santiago
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WompiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WompiService wompiService;

    @MockitoBean
    private PedidoService pedidoService;

    @MockitoBean
    private ReservaStockService reservaStockService;

    @Test
    void testIniciarRapidoSinStock_Devuelve409ConDetalles() throws Exception {
        Pedido pedido = new Pedido();
        pedido.setId(7L);
        when(pedidoService.crearPedidoPendiente(any())).thenReturn(pedido);
        when(wompiService.iniciarPago(any(), anyString(), anyString(), anyBoolean()))
                .thenThrow(new StockInsuficienteException(List.of(
                        new StockInsuficienteException.DetalleStockInsuficiente(3L, "Ramo Clásico", 2, 1)
                )));

        String body = """
                {
                  "nombreCliente": "Cliente Prueba",
                  "emailCliente": "cliente@test.com",
                  "direccionEntrega": "Calle 1 #2-3",
                  "fechaEntrega": "%s",
                  "tipoPedido": "CATALOGO",
                  "tipoPago": "COMPLETO",
                  "ciudad": "Palmira",
                  "region": "Valle del Cauca",
                  "items": [{"idRamo": 3, "cantidad": 2}],
                  "responseUrl": "http://localhost/pago/resultado"
                }
                """.formatted(java.time.LocalDate.now().plusDays(1));

        mockMvc.perform(post("/api/pagos/wompi/iniciar-rapido")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value(StockInsuficienteException.CODIGO))
                .andExpect(jsonPath("$.mensaje").value(StockInsuficienteException.MENSAJE))
                .andExpect(jsonPath("$.detalles", hasSize(1)))
                .andExpect(jsonPath("$.detalles[0].ramoId").value(3))
                .andExpect(jsonPath("$.detalles[0].nombre").value("Ramo Clásico"))
                .andExpect(jsonPath("$.detalles[0].solicitado").value(2))
                .andExpect(jsonPath("$.detalles[0].disponible").value(1));
    }
}
