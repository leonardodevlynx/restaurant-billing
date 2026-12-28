package com.facturation.restaurant.infrastructure.adapter.in.rest.controller;

import com.facturation.restaurant.application.mapper.PedidoMapperImpl;
import com.facturation.restaurant.domain.exception.DomainException;
import com.facturation.restaurant.domain.exception.PedidoNotFoundException;
import com.facturation.restaurant.domain.model.EstadoMesa;
import com.facturation.restaurant.domain.model.EstadoPedido;
import com.facturation.restaurant.domain.model.Mesa;
import com.facturation.restaurant.domain.model.Pedido;
import com.facturation.restaurant.domain.port.in.AutenticarUsuarioUseCase;
import com.facturation.restaurant.domain.port.in.GestionPedidoUseCase;
import com.facturation.restaurant.infrastructure.config.JwtConfig;
import com.facturation.restaurant.infrastructure.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PedidoController.class)
@Import({PedidoMapperImpl.class, SecurityConfig.class, JwtConfig.class})
@WithMockUser(roles = "MOZO")
class PedidoControllerTest {

    private static final UUID MESA_ID = UUID.randomUUID();
    private static final UUID PEDIDO_ID = UUID.randomUUID();

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private GestionPedidoUseCase gestionPedidoUseCase;
    @MockitoBean
    private AutenticarUsuarioUseCase autenticarUsuarioUseCase;

    @Test
    void deberia_responder_201_cuando_se_crea_el_pedido() throws Exception {
        Mesa mesa = new Mesa(MESA_ID, 7, 4, EstadoMesa.OCUPADA, "Salón", true);
        when(gestionPedidoUseCase.crearPedido(MESA_ID, null))
                .thenReturn(new Pedido(PEDIDO_ID, mesa, EstadoPedido.PENDIENTE, LocalDateTime.now()));

        mockMvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mesaId\":\"" + MESA_ID + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(PEDIDO_ID.toString()))
                .andExpect(jsonPath("$.mesaId").value(MESA_ID.toString()))
                .andExpect(jsonPath("$.numeroMesa").value(7))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"));
    }

    @Test
    void deberia_responder_400_con_codigo_cuando_se_viola_una_regla_de_negocio() throws Exception {
        when(gestionPedidoUseCase.crearPedido(MESA_ID, null))
                .thenThrow(new DomainException("MESA_CON_PEDIDO_ACTIVO", "La mesa 7 ya tiene un pedido en curso"));

        mockMvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mesaId\":\"" + MESA_ID + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("MESA_CON_PEDIDO_ACTIVO"))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void deberia_responder_400_cuando_falta_la_mesa() throws Exception {
        mockMvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mesaId").value("El ID de mesa es obligatorio"));
        verifyNoInteractions(gestionPedidoUseCase);
    }

    @Test
    void deberia_responder_400_cuando_la_observacion_es_demasiado_larga() throws Exception {
        String cuerpo = "{\"productoId\":\"%s\",\"cantidad\":1,\"observacion\":\"%s\"}"
                .formatted(UUID.randomUUID(), "a".repeat(256));

        mockMvc.perform(post("/pedidos/{id}/detalles", PEDIDO_ID).contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.observacion").exists());
        verifyNoInteractions(gestionPedidoUseCase);
    }

    @Test
    void deberia_responder_el_pedido_actualizado_cuando_se_quita_un_detalle() throws Exception {
        UUID detalleId = UUID.randomUUID();
        Mesa mesa = new Mesa(MESA_ID, 7, 4, EstadoMesa.OCUPADA, "Salón", true);
        when(gestionPedidoUseCase.quitarDetalle(PEDIDO_ID, detalleId))
                .thenReturn(new Pedido(PEDIDO_ID, mesa, EstadoPedido.PENDIENTE, LocalDateTime.now()));

        mockMvc.perform(delete("/pedidos/{id}/detalles/{detalleId}", PEDIDO_ID, detalleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.detalles").isEmpty());
    }

    @Test
    void deberia_responder_404_cuando_el_pedido_no_existe() throws Exception {
        when(gestionPedidoUseCase.obtenerPedidoPorId(PEDIDO_ID)).thenThrow(new PedidoNotFoundException(PEDIDO_ID));

        mockMvc.perform(get("/pedidos/{id}", PEDIDO_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("PEDIDO_NOT_FOUND"));
    }

    @Test
    void deberia_responder_400_cuando_el_id_no_es_un_uuid() throws Exception {
        mockMvc.perform(get("/pedidos/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("SOLICITUD_INVALIDA"));
    }

    @Test
    void deberia_responder_500_sin_detalles_internos_cuando_ocurre_un_error_inesperado() throws Exception {
        when(gestionPedidoUseCase.avanzarEstado(PEDIDO_ID)).thenThrow(new IllegalStateException("detalle interno"));

        mockMvc.perform(patch("/pedidos/{id}/avanzar-estado", PEDIDO_ID))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.codigo").value("ERROR_INTERNO"))
                .andExpect(jsonPath("$.mensaje").value("Ocurrió un error inesperado"));
    }
}
