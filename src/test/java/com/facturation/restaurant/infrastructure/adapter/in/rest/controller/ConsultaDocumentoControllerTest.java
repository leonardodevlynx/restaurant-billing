package com.facturation.restaurant.infrastructure.adapter.in.rest.controller;

import com.facturation.restaurant.application.mapper.DatosClienteMapperImpl;
import com.facturation.restaurant.domain.exception.ConsultaLimiteExcedidoException;
import com.facturation.restaurant.domain.exception.ConsultaNoDisponibleException;
import com.facturation.restaurant.domain.model.DatosCliente;
import com.facturation.restaurant.domain.port.in.ConsultarDocumentoUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ConsultaDocumentoController.class)
@Import(DatosClienteMapperImpl.class)
class ConsultaDocumentoControllerTest {

    private static final String RUC = "20123456789";

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private ConsultarDocumentoUseCase consultarDocumentoUseCase;

    @Test
    void deberia_responder_200_cuando_el_documento_existe() throws Exception {
        when(consultarDocumentoUseCase.consultarRuc(RUC)).thenReturn(new DatosCliente(RUC, "ACME S.A.C.", "Lima"));

        mockMvc.perform(get("/consultas/ruc/{ruc}", RUC))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("ACME S.A.C."));
    }

    @Test
    void deberia_responder_503_cuando_el_proveedor_no_esta_disponible() throws Exception {
        when(consultarDocumentoUseCase.consultarRuc(RUC))
                .thenThrow(new ConsultaNoDisponibleException("CONSULTA_TOKEN_INVALIDO", "Token inválido"));

        mockMvc.perform(get("/consultas/ruc/{ruc}", RUC))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.codigo").value("CONSULTA_TOKEN_INVALIDO"));
    }

    @Test
    void deberia_responder_429_cuando_se_agota_la_cuota() throws Exception {
        when(consultarDocumentoUseCase.consultarRuc(RUC)).thenThrow(new ConsultaLimiteExcedidoException());

        mockMvc.perform(get("/consultas/ruc/{ruc}", RUC))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.codigo").value("CONSULTA_LIMITE_EXCEDIDO"));
    }
}
