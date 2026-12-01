package test;

import java.util.List;
import org.junit.jupiter.api.Test;
import ufjf.dcc025.hospital.domain.consulta.StatusConsulta;
import ufjf.dcc025.hospital.domain.usuario.StatusInternacao;
import ufjf.dcc025.hospital.domain.usuario.StatusVisita;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;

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

        assertEquals(StatusConsulta.EM_ANDAMENTO, consulta.getStatus());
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

    @Test
    void registraDocumentosImediatamenteSemDuplicarNaConclusao() {
        consulta.agendar(paciente);
        assertThrows(IllegalStateException.class, consulta::emitirReceita);
        assertThrows(IllegalStateException.class, () -> consulta.emitirAtestado(1));
        assertThrows(IllegalStateException.class, consulta::emitirExame);
        consulta.marcarInicioConsulta();

        assertThrows(DadosInvalidosException.class, () -> consulta.emitirAtestado(0));
        assertThrows(DadosInvalidosException.class, () -> consulta.emitirAtestado(-1));
        assertNull(consulta.getAtestado());
        assertTrue(paciente.getAtestados().isEmpty());

        consulta.emitirReceita();
        assertEquals(List.of(consulta.getReceita()), paciente.getReceitas());
        consulta.emitirAtestado(2);
        assertEquals(List.of(consulta.getAtestado()), paciente.getAtestados());
        consulta.emitirExame();
        assertEquals(List.of(consulta.getExame()), paciente.getExames());
        assertTrue(paciente.getHistorico().getConsultas().isEmpty());

        assertThrows(IllegalStateException.class, consulta::emitirReceita);
        assertThrows(IllegalStateException.class, () -> consulta.emitirAtestado(3));
        assertThrows(IllegalStateException.class, consulta::emitirExame);
        consulta.marcarConcluida();

        assertEquals(List.of(consulta), paciente.getHistorico().getConsultas());
        assertEquals(List.of(consulta.getReceita()), paciente.getReceitas());
        assertEquals(List.of(consulta.getAtestado()), paciente.getAtestados());
        assertEquals(List.of(consulta.getExame()), paciente.getExames());
    }

    @Test
    void permiteEmitirDocumentosAposConclusao() {
        consulta.agendar(paciente);
        consulta.marcarInicioConsulta();
        consulta.marcarConcluida();

        consulta.emitirReceita();
        consulta.emitirAtestado(1);
        consulta.emitirExame();

        assertEquals(List.of(consulta.getReceita()), paciente.getReceitas());
        assertEquals(List.of(consulta.getAtestado()), paciente.getAtestados());
        assertEquals(List.of(consulta.getExame()), paciente.getExames());
    }

    @Test
    void emissaoSemPacienteReconstruidoNaoAssociaDocumentos() {
        consulta.agendar(paciente);
        consulta.marcarInicioConsulta();
        consulta.reconstruirReferencias(List.of(medico), List.of());

        assertThrows(IllegalStateException.class, consulta::emitirReceita);
        assertThrows(IllegalStateException.class, () -> consulta.emitirAtestado(1));
        assertThrows(IllegalStateException.class, consulta::emitirExame);
        assertNull(consulta.getReceita());
        assertNull(consulta.getAtestado());
        assertNull(consulta.getExame());
    }

    @Test
    void controlaVisitasSomenteDuranteInternacao() {
        assertEquals(StatusInternacao.NAO_INTERNADO, paciente.getStatusInternacao());
        assertEquals(StatusVisita.APTO, paciente.getStatusVisita());
        assertThrows(IllegalStateException.class, paciente::alternarStatusVisita);

        paciente.internar();
        assertTrue(paciente.podeReceberVisita());
        paciente.alternarStatusVisita();
        assertEquals(StatusVisita.INAPTO, paciente.getStatusVisita());
        assertFalse(paciente.podeReceberVisita());

        paciente.darAlta();
        assertEquals(StatusInternacao.ALTA, paciente.getStatusInternacao());
        assertThrows(IllegalStateException.class, paciente::alternarStatusVisita);
        paciente.internar();
        assertEquals(StatusVisita.INAPTO, paciente.getStatusVisita());
        paciente.alternarStatusVisita();
        assertTrue(paciente.podeReceberVisita());
    }
}
