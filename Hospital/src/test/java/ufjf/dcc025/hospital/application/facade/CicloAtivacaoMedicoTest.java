package ufjf.dcc025.hospital.application.facade;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ufjf.dcc025.hospital.domain.consulta.Consulta;
import ufjf.dcc025.hospital.domain.consulta.StatusConsulta;
import ufjf.dcc025.hospital.domain.notificacao.TipoNotificacao;
import ufjf.dcc025.hospital.domain.usuario.DisponibilidadeDiaSemana;
import ufjf.dcc025.hospital.domain.usuario.Especialidade;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.domain.usuario.Paciente;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;

import static org.junit.jupiter.api.Assertions.*;

class CicloAtivacaoMedicoTest {

    private static final LocalDate REFERENCIA = LocalDate.of(2026, 5, 6);
    private static final List<DisponibilidadeDiaSemana> GRADE = List.of(new DisponibilidadeDiaSemana(
            DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(16, 0), Duration.ofHours(1)));

    @TempDir
    Path pasta;
    private Path arquivo;
    private HospitalComContagem hospital;
    private Medico medico;
    private Paciente paciente;

    @BeforeEach
    void preparar() {
        arquivo = pasta.resolve("hospital.json");
        hospital = new HospitalComContagem(arquivo);
        medico = novoMedico("90000000001");
        paciente = new Paciente("Paciente Teste", "90000000002", "paciente@example.com",
                "1234", "3200000000", "Cidade", "Bairro", "Rua", "10");
        hospital.cadastrarMedico(medico);
        hospital.cadastrarPaciente(paciente);
        hospital.gravacoes = 0;
    }

    @Test
    void desativaMedicoSemConsultasEChamadasRepetidasNaoGravam() {
        hospital.ativarMedico(medico);
        assertEquals(0, hospital.gravacoes);

        hospital.desativarMedico(medico);
        hospital.desativarMedico(medico);

        assertFalse(medico.isAtivo());
        assertFalse(recarregarMedico().isAtivo());
        assertEquals(1, hospital.gravacoes);
    }

    @Test
    void removeHorariosELimpaTodasAsVigenciasPreservandoRegistrosClinicos() {
        hospital.configurarAgenda(medico, GRADE, REFERENCIA);
        hospital.configurarAgenda(medico, GRADE, REFERENCIA.plusWeeks(5));
        Consulta futuroLivre = adicionarHorario(LocalDate.now().plusDays(1), 7);
        // Cancela pelo domínio para manter propositalmente uma referência disponível na lista geral.
        hospital.agendarConsultaNaAgenda(paciente, medico, futuroLivre);
        futuroLivre.cancelarConsulta();
        assertTrue(hospital.getConsultas().contains(futuroLivre));

        Consulta realizada = adicionarHorario(futuroLivre.getData(), 8);
        hospital.agendarConsultaNaAgenda(paciente, medico, realizada);
        hospital.iniciarAtendimento(realizada);
        hospital.emitirReceita(realizada);
        hospital.concluirAtendimento(realizada);
        Consulta falta = adicionarHorario(futuroLivre.getData(), 9);
        hospital.agendarConsultaNaAgenda(paciente, medico, falta);
        falta.registrarFalta();

        Medico outro = novoMedico("90000000003");
        hospital.cadastrarMedico(outro);
        hospital.configurarAgenda(outro, GRADE, REFERENCIA);
        List<Consulta> agendaDoOutro = outro.getAgenda().getConsultas();
        var notificacoes = hospital.listarNotificacoes(medico.getCpf());
        assertTrue(notificacoes.stream().anyMatch(n -> n.getTipo() == TipoNotificacao.FALTA));
        List<Consulta> livres = medico.getAgenda().getConsultas().stream().filter(Consulta::isDisponivel).toList();
        var receita = realizada.getReceita();
        hospital.gravacoes = 0;

        hospital.desativarMedico(medico);

        assertFalse(medico.isAtivo());
        assertEquals(List.of(realizada, falta), medico.getAgenda().getConsultas());
        assertEquals(List.of(realizada, falta), hospital.getConsultas());
        assertFalse(hospital.getConsultasGerais().stream().anyMatch(livres::contains));
        for (Consulta livre : livres) {
            assertThrows(DadosInvalidosException.class, () -> livre.agendar(paciente));
        }
        assertEquals(StatusConsulta.REALIZADA, realizada.getStatus());
        assertEquals(StatusConsulta.FALTA, falta.getStatus());
        assertSame(paciente, falta.getPaciente());
        assertEquals(List.of(realizada), paciente.getHistorico().getConsultas());
        assertSame(receita, paciente.getReceitas().get(0));
        assertEquals(agendaDoOutro, outro.getAgenda().getConsultas());
        assertEquals(GRADE, outro.getDisponibilidadesProximaSemana(REFERENCIA));
        assertEquals(notificacoes, hospital.listarNotificacoes(medico.getCpf()));
        assertTrue(hospital.listarNotificacoes(outro.getCpf()).isEmpty());
        assertEquals(1, hospital.gravacoes);

        HospitalFacade recarregado = new HospitalFacade(arquivo);
        Medico carregado = recarregado.buscarMedicoPorCpf(medico.getCpf());
        assertFalse(carregado.isAtivo());
        assertTrue(medico.getDisponibilidadesProximaSemana(REFERENCIA).isEmpty());
        assertTrue(medico.getDisponibilidadesProximaSemana(REFERENCIA.plusWeeks(5)).isEmpty());
        assertTrue(carregado.getDisponibilidadesProximaSemana(REFERENCIA).isEmpty());
        assertTrue(carregado.getDisponibilidadesProximaSemana(REFERENCIA.plusWeeks(5)).isEmpty());
        assertEquals(List.of(StatusConsulta.REALIZADA, StatusConsulta.FALTA),
                carregado.getAgenda().getConsultas().stream().map(Consulta::getStatus).toList());
        Paciente carregadoPaciente = recarregado.buscarPacientePorCpf(paciente.getCpf());
        assertEquals(1, carregadoPaciente.getHistorico().getConsultas().size());
        assertEquals(1, carregadoPaciente.getReceitas().size());
        assertSame(carregado, carregadoPaciente.getReceitas().get(0).getMedico());
    }

    @Test
    void reativaSemRestaurarGradeEPermiteNovaConfiguracao() {
        hospital.configurarAgenda(medico, GRADE, REFERENCIA);
        Consulta antigo = medico.getAgenda().getConsultas().get(0);
        Consulta falta = adicionarHorario(LocalDate.now().plusDays(1), 9);
        hospital.agendarConsultaNaAgenda(paciente, medico, falta);
        falta.registrarFalta();
        hospital.desativarMedico(medico);
        hospital.gravacoes = 0;

        hospital.ativarMedico(medico);
        hospital.ativarMedico(medico);
        medico.getAgenda().gerarConsultasProximaSemana(REFERENCIA);

        assertTrue(medico.isAtivo());
        assertEquals(List.of(falta), medico.getAgenda().getConsultas());
        assertEquals(StatusConsulta.FALTA, falta.getStatus());
        assertTrue(medico.getDisponibilidadesProximaSemana(REFERENCIA).isEmpty());
        assertTrue(recarregarMedico().isAtivo());
        assertEquals(1, hospital.gravacoes);
        assertThrows(DadosInvalidosException.class, () -> antigo.agendar(paciente));

        hospital.configurarAgenda(medico, GRADE, REFERENCIA);
        LocalDate segunda = LocalDate.of(2026, 5, 11);
        assertEquals(8, medico.getAgenda().listarConsultasDoDia(segunda).size());
        assertFalse(medico.getAgenda().getConsultas().contains(antigo));
        assertThrows(DadosInvalidosException.class, () -> antigo.agendar(paciente));
    }

    @Test
    void rejeitaConfiguracaoEGeracaoParaMedicoInativo() throws IOException {
        hospital.desativarMedico(medico);
        byte[] antes = Files.readAllBytes(arquivo);
        hospital.gravacoes = 0;

        assertThrows(DadosInvalidosException.class, () -> hospital.configurarAgenda(medico, GRADE, REFERENCIA));
        assertThrows(DadosInvalidosException.class, () -> medico.atualizarDisponibilidadeSemanal(GRADE, REFERENCIA));
        assertThrows(DadosInvalidosException.class, () -> medico.getAgenda().carregarNovaGrade(GRADE, REFERENCIA));
        medico.getAgenda().gerarConsultasProximaSemana(REFERENCIA);

        assertTrue(medico.getAgenda().getConsultas().isEmpty());
        assertTrue(medico.getDisponibilidadesProximaSemana(REFERENCIA).isEmpty());
        assertEquals(0, hospital.gravacoes);
        assertArrayEquals(antes, Files.readAllBytes(arquivo));
    }

    @Test
    void rejeitaEntidadesNulasOuExternasNasDuasOperacoes() throws IOException {
        Medico externo = novoMedico("90000000003");
        externo.desativar();
        Medico mesmoCpf = novoMedico(medico.getCpf());
        Medico outraInstancia = recarregarMedico();
        byte[] antes = Files.readAllBytes(arquivo);

        assertThrows(DadosInvalidosException.class, () -> hospital.desativarMedico(null));
        assertThrows(DadosInvalidosException.class, () -> hospital.ativarMedico(null));
        for (Medico naoGerenciado : List.of(externo, mesmoCpf, outraInstancia)) {
            assertThrows(DadosInvalidosException.class, () -> hospital.desativarMedico(naoGerenciado));
            assertThrows(DadosInvalidosException.class, () -> hospital.ativarMedico(naoGerenciado));
        }

        assertFalse(externo.isAtivo());
        assertTrue(mesmoCpf.isAtivo());
        assertTrue(outraInstancia.isAtivo());
        assertTrue(medico.isAtivo());
        assertEquals(0, hospital.gravacoes);
        assertArrayEquals(antes, Files.readAllBytes(arquivo));
    }

    @Test
    void rejeitaConsultaAgendadaNoFuturoSemLimpezaParcial() throws IOException {
        verificaBloqueio(adicionarHorario(LocalDate.now().plusDays(1), 8), false);
    }

    @Test
    void rejeitaConsultaAgendadaHoje() throws IOException {
        verificaBloqueio(adicionarHorario(LocalDate.now(), 8), false);
    }

    @Test
    void rejeitaConsultaAgendadaNoPassado() throws IOException {
        medico.getAgenda().carregarNovaGrade(GRADE, REFERENCIA.minusWeeks(2));
        verificaBloqueio(medico.getAgenda().getConsultas().get(0), false);
    }

    @Test
    void rejeitaConsultaEmAndamentoMesmoEmChamadaDiretaAoDominio() throws IOException {
        verificaBloqueio(adicionarHorario(LocalDate.now().plusDays(1), 8), true);
    }

    private void verificaBloqueio(Consulta impeditiva, boolean iniciar) throws IOException {
        hospital.configurarAgenda(medico, GRADE, REFERENCIA);
        hospital.agendarConsultaNaAgenda(paciente, medico, impeditiva);
        if (iniciar) {
            hospital.iniciarAtendimento(impeditiva);
        }
        var agenda = medico.getAgenda().getConsultas();
        var status = agenda.stream().map(Consulta::getStatus).toList();
        var pacientes = agenda.stream().map(Consulta::getPaciente).toList();
        byte[] antes = Files.readAllBytes(arquivo);
        hospital.gravacoes = 0;

        assertThrows(DadosInvalidosException.class, () -> hospital.desativarMedico(medico));
        assertThrows(DadosInvalidosException.class, medico::desativar);

        assertTrue(medico.isAtivo());
        assertEquals(agenda, medico.getAgenda().getConsultas());
        assertEquals(status, agenda.stream().map(Consulta::getStatus).toList());
        for (int i = 0; i < agenda.size(); i++) {
            assertSame(pacientes.get(i), agenda.get(i).getPaciente());
        }
        assertEquals(GRADE, medico.getDisponibilidadesProximaSemana(REFERENCIA));
        assertEquals(List.of(impeditiva), hospital.getConsultas());
        assertTrue(paciente.getHistorico().getConsultas().isEmpty());
        assertEquals(List.of(TipoNotificacao.AGENDAMENTO), hospital.listarNotificacoesNaoLidas(medico.getCpf())
                .stream().map(n -> n.getTipo()).toList());
        assertEquals(0, hospital.gravacoes);
        assertArrayEquals(antes, Files.readAllBytes(arquivo));
    }

    private Consulta adicionarHorario(LocalDate data, int hora) {
        Consulta horario = new Consulta(data, LocalTime.of(hora, 0), LocalTime.of(hora, 30), medico);
        medico.getAgenda().adicionarConsultaManual(horario);
        return horario;
    }

    private Medico novoMedico(String cpf) {
        return new Medico("Médico Teste", cpf, cpf + "@example.com", "1234", Especialidade.CLINICA_GERAL);
    }

    private Medico recarregarMedico() {
        return new HospitalFacade(arquivo).buscarMedicoPorCpf(medico.getCpf());
    }

    private static class HospitalComContagem extends HospitalFacade {
        private int gravacoes;

        HospitalComContagem(Path arquivo) {
            super(arquivo);
        }

        @Override
        public void salvarAlteracoes() {
            gravacoes++;
            super.salvarAlteracoes();
        }
    }
}
