package com.facturation.restaurant.application.service;

import com.facturation.restaurant.domain.exception.DomainException;
import com.facturation.restaurant.domain.model.DatosCliente;
import com.facturation.restaurant.domain.port.out.ConsultaDocumentoPort;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConsultarDocumentoServiceTest {

    private static final String DNI = "12345678";
    private static final String RUC = "20123456789";

    @Mock
    private ConsultaDocumentoPort consultaDocumentoPort;
    @InjectMocks
    private ConsultarDocumentoService service;

    @Test
    void deberia_devolver_los_datos_cuando_el_documento_existe() {
        DatosCliente persona = new DatosCliente(DNI, "PERSONA DE PRUEBA", null);
        DatosCliente empresa = new DatosCliente(RUC, "ACME S.A.C.", "Lima");
        when(consultaDocumentoPort.consultarDni(DNI)).thenReturn(Optional.of(persona));
        when(consultaDocumentoPort.consultarRuc(RUC)).thenReturn(Optional.of(empresa));

        assertThat(service.consultarDni(DNI)).isSameAs(persona);
        assertThat(service.consultarRuc(RUC)).isSameAs(empresa);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "1234567", "123456789", "1234567A"})
    void deberia_rechazar_sin_gastar_consulta_cuando_el_dni_es_invalido(String dni) {
        assertCodigo("DNI_INVALIDO", () -> service.consultarDni(dni));
        verifyNoInteractions(consultaDocumentoPort);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "2012345678", "201234567890", "2012345678A"})
    void deberia_rechazar_sin_gastar_consulta_cuando_el_ruc_es_invalido(String ruc) {
        assertCodigo("RUC_INVALIDO", () -> service.consultarRuc(ruc));
        verifyNoInteractions(consultaDocumentoPort);
    }

    @Test
    void deberia_informar_cuando_el_documento_no_existe() {
        when(consultaDocumentoPort.consultarDni(DNI)).thenReturn(Optional.empty());
        when(consultaDocumentoPort.consultarRuc(RUC)).thenReturn(Optional.empty());

        assertCodigo("DNI_NO_ENCONTRADO", () -> service.consultarDni(DNI));
        assertCodigo("RUC_NO_ENCONTRADO", () -> service.consultarRuc(RUC));
    }

    private static void assertCodigo(String codigo, ThrowingCallable accion) {
        assertThatThrownBy(accion)
                .isInstanceOf(DomainException.class)
                .extracting("codigo").isEqualTo(codigo);
    }
}
