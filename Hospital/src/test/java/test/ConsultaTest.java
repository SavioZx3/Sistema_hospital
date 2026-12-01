package test;

import java.util.List;
import org.junit.jupiter.api.Test;
import ufjf.dcc025.hospital.domain.consulta.StatusConsulta;

import static org.junit.jupiter.api.Assertions.*;

class ConsultaTest extends CenarioConsulta {

    @Test
    void agendamentoAssociaPaciente() {
        consulta.agendar(paciente);

        assertEquals(StatusConsulta.AGENDADA, consulta.getStatus());
        assertSame(paciente, consulta.getPaciente());
        assertTrue(paciente.getHistorico().getConsultas().isEmpty());
    }

    @Test
    void cancelamentoLiberaHorarioEImpedeRestauracaoDoPaciente() {
        consulta.agendar(paciente);

        consulta.cancelarConsulta();

        assertEquals(StatusConsulta.DISPONIVEL, consulta.getStatus());
        assertNull(consulta.getPaciente());
        consulta.reconstruirReferencias(List.of(medico), List.of(paciente));
        assertNull(consulta.getPaciente());
    }

    @Test
    void reagendamentoAssociaSomenteONovoPaciente() {
        consulta.agendar(paciente);
        consulta.cancelarConsulta();

        consulta.agendar(outroPaciente);
        consulta.reconstruirReferencias(List.of(medico), List.of(paciente, outroPaciente));

        assertSame(outroPaciente, consulta.getPaciente());
        assertTrue(paciente.getHistorico().getConsultas().isEmpty());
    }

    @Test
    void conclusaoRegistraConsultaRealizadaNoHistorico() {
        consulta.agendar(paciente);
        consulta.marcarInicioConsulta();

        consulta.marcarConcluida();

        assertEquals(StatusConsulta.REALIZADA, consulta.getStatus());
        assertEquals(List.of(consulta), paciente.getHistorico().getConsultas());
    }

    @Test
    void conclusaoSemPacienteReconstruidoPreservaEstado() {
        consulta.agendar(paciente);
        consulta.marcarInicioConsulta();
        consulta.reconstruirReferencias(List.of(medico), List.of());

        assertThrows(IllegalStateException.class, consulta::marcarConcluida);

        assertEquals(StatusConsulta.EM_ANDAMENTO, consulta.getStatus());
        assertTrue(paciente.getHistorico().getConsultas().isEmpty());
    }

    @Test
    void transicoesInvalidasContinuamRejeitadas() {
        assertThrows(IllegalStateException.class, consulta::cancelarConsulta);
        assertThrows(IllegalStateException.class, consulta::marcarInicioConsulta);
        assertThrows(IllegalStateException.class, consulta::marcarConcluida);
        assertThrows(IllegalStateException.class, consulta::registrarFalta);

        consulta.agendar(paciente);
        assertThrows(IllegalStateException.class, () -> consulta.agendar(outroPaciente));
        assertThrows(IllegalStateException.class, consulta::marcarConcluida);
        consulta.marcarInicioConsulta();
        assertThrows(IllegalStateException.class, consulta::cancelarConsulta);
        consulta.marcarConcluida();
        assertThrows(IllegalStateException.class, consulta::marcarConcluida);
    }
}
