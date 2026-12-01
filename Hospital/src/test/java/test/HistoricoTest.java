package test;

import java.util.List;
import org.junit.jupiter.api.Test;
import ufjf.dcc025.hospital.domain.consulta.Consulta;
import ufjf.dcc025.hospital.domain.usuario.Historico;

import static org.junit.jupiter.api.Assertions.*;

class HistoricoTest extends CenarioConsulta {

    private final Historico historico = new Historico();

    @Test
    void incluiApenasUmaVezAMesmaConsultaMesmoComOutraInstancia() {
        Consulta copia = criarConsulta(10);
        realizar(consulta);
        realizar(copia);

        historico.adicionaConsulta(consulta);
        historico.adicionaConsulta(consulta);
        historico.adicionaConsulta(copia);

        assertEquals(List.of(consulta), historico.getConsultas());
    }

    @Test
    void incluiConsultasRealizadasDistintas() {
        Consulta outra = criarConsulta(11);
        realizar(consulta);
        realizar(outra);

        historico.adicionaConsulta(consulta);
        historico.adicionaConsulta(outra);

        assertEquals(List.of(consulta, outra), historico.getConsultas());
    }

    @Test
    void mesmoHorarioComPacientesDiferentesNaoIdentificaOMesmoAtendimento() {
        Consulta outra = criarConsulta(10);
        realizar(consulta);
        outra.agendar(outroPaciente);
        outra.marcarInicioConsulta();
        outra.marcarConcluida();

        assertFalse(consulta.mesmoAtendimento(outra));
    }

    @Test
    void ignoraConsultaNula() {
        historico.adicionaConsulta(null);

        assertTrue(historico.getConsultas().isEmpty());
    }

    @Test
    void ignoraConsultaDisponivel() {
        historico.adicionaConsulta(consulta);

        assertTrue(historico.getConsultas().isEmpty());
    }

    @Test
    void ignoraConsultaAgendada() {
        consulta.agendar(paciente);

        historico.adicionaConsulta(consulta);

        assertTrue(historico.getConsultas().isEmpty());
    }

    @Test
    void ignoraConsultaEmAndamento() {
        consulta.agendar(paciente);
        consulta.marcarInicioConsulta();

        historico.adicionaConsulta(consulta);

        assertTrue(historico.getConsultas().isEmpty());
    }

    @Test
    void ignoraFalta() {
        consulta.agendar(paciente);
        consulta.registrarFalta();

        historico.adicionaConsulta(consulta);

        assertTrue(historico.getConsultas().isEmpty());
    }

    private void realizar(Consulta atendimento) {
        atendimento.agendar(paciente);
        atendimento.marcarInicioConsulta();
        atendimento.marcarConcluida();
    }
}
