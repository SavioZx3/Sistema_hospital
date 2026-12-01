package test;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import ufjf.dcc025.hospital.domain.consulta.Consulta;
import ufjf.dcc025.hospital.domain.documento.Exame;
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

    @Test
    void exibeLaudoEmHistoricoComApenasUmExame() {
        historico.adicionaExame(new Exame(LocalDate.of(2025, 3, 10), medico, paciente));

        String texto = historico.toString();

        assertAll(
                () -> assertTrue(texto.contains("--- EXAMES ---")),
                () -> assertTrue(texto.contains("LAUDO DE EXAME")),
                () -> assertTrue(texto.contains("PACIENTE: " + paciente.getNome())),
                () -> assertTrue(texto.contains("MÉDICO RESPONSAVEL: " + medico.getNome())),
                () -> assertTrue(texto.contains("DATA: 10/03/2025")),
                () -> assertTrue(texto.contains("EXAME: SANGUE")),
                () -> assertTrue(texto.contains("PLAQUETAS: 250.000 /mm³")),
                () -> assertTrue(texto.contains("HEMOGLOBINA: 14 g/dL")));
    }

    @Test
    void exibeTodosOsExamesComDatasDistintas() {
        historico.adicionaExame(new Exame(LocalDate.of(2025, 3, 10), medico, paciente));
        historico.adicionaExame(new Exame(LocalDate.of(2025, 3, 11), medico, paciente));

        String texto = historico.toString();

        assertAll(
                () -> assertTrue(texto.contains("DATA: 10/03/2025")),
                () -> assertTrue(texto.contains("DATA: 11/03/2025")));
    }

    @Test
    void exibeConsultasAtestadosReceitasEExames() {
        realizar(consulta);
        consulta.emitirAtestado(2);
        consulta.emitirReceita();
        consulta.emitirExame();

        String texto = paciente.getHistorico().toString();

        assertAll(
                () -> assertTrue(texto.contains("--- CONSULTAS REALIZADAS ---")),
                () -> assertTrue(texto.contains("--- ATESTADOS ---")),
                () -> assertTrue(texto.contains("--- RECEITAS ---")),
                () -> assertTrue(texto.contains("--- EXAMES ---")));
    }

    @Test
    void preservaMensagemDoHistoricoVazio() {
        assertEquals("Nenhum registro encontrado no histórico.", historico.toString());
    }

    @Test
    void omiteSecaoDeExamesQuandoHaApenasConsulta() {
        realizar(consulta);
        historico.adicionaConsulta(consulta);

        String texto = historico.toString();

        assertTrue(texto.contains("--- CONSULTAS REALIZADAS ---"));
        assertFalse(texto.contains("--- EXAMES ---"));
    }

    private void realizar(Consulta atendimento) {
        atendimento.agendar(paciente);
        atendimento.marcarInicioConsulta();
        atendimento.marcarConcluida();
    }
}
