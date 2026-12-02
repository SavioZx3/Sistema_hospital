package ufjf.dcc025.hospital.application.facade;

import com.google.gson.JsonParser;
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
import ufjf.dcc025.hospital.domain.usuario.DisponibilidadeDiaSemana;
import ufjf.dcc025.hospital.domain.usuario.Especialidade;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.domain.usuario.Paciente;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;

import static org.junit.jupiter.api.Assertions.*;

class AgendaPersistenciaTest {

    private static final LocalDate QUARTA = LocalDate.of(2026, 5, 6);
    private static final LocalDate SEGUNDA = LocalDate.of(2026, 5, 11);

    @TempDir
    Path pasta;
    private Path arquivo;
    private HospitalComContagemDeGravacoes hospital;
    private Medico medico;
    private Paciente paciente;

    @BeforeEach
    void cadastrarUsuarios() {
        arquivo = pasta.resolve("hospital.json");
        hospital = new HospitalComContagemDeGravacoes(arquivo);
        medico = new Medico("Médico Teste", "90000000001", "medico@example.com",
                "1234", Especialidade.CLINICA_GERAL);
        paciente = new Paciente("Paciente Teste", "90000000002", "paciente@example.com",
                "1234", "3200000000", "Cidade", "Bairro", "Rua", "10");
        hospital.cadastrarMedico(medico);
        hospital.cadastrarPaciente(paciente);
        hospital.gravacoes = 0;
    }

    @Test
    void persisteGradeRegeneradaComVigenciaEConsultaPreservada() {
        hospital.configurarAgenda(medico, List.of(disponibilidade(DayOfWeek.MONDAY, 8, 60)), QUARTA);
        Consulta marcada = medico.getAgenda().listarConsultasDoDia(SEGUNDA).get(0);
        hospital.agendarConsultaNaAgenda(paciente, medico, marcada);
        hospital.gravacoes = 0;
        DisponibilidadeDiaSemana novaGrade = disponibilidade(DayOfWeek.SUNDAY, 9, 30);

        hospital.configurarAgenda(medico, List.of(novaGrade), QUARTA);

        assertEquals(1, hospital.gravacoes);
        HospitalFacade reaberto = new HospitalFacade(arquivo);
        Medico recarregado = reaberto.buscarMedicoPorCpf(medico.getCpf());
        Paciente pacienteRecarregado = reaberto.buscarPacientePorCpf(paciente.getCpf());
        List<DisponibilidadeDiaSemana> disponibilidade = recarregado.getDisponibilidadesProximaSemana(QUARTA);
        assertEquals(List.of(novaGrade), disponibilidade);
        assertEquals(SEGUNDA, disponibilidade.get(0).getDataInicioVigencia());

        Consulta agendada = recarregado.getAgenda().listarConsultasDoDia(SEGUNDA).get(0);
        assertEquals(List.of(agendada), recarregado.getAgenda().listarConsultasDoDia(SEGUNDA));
        assertEquals(StatusConsulta.AGENDADA, agendada.getStatus());
        assertSame(recarregado, agendada.getMedico());
        assertSame(pacienteRecarregado, agendada.getPaciente());
        assertEquals(List.of(agendada), reaberto.getConsultas());
        assertEquals(65, reaberto.getConsultasGerais().size());

        List<Consulta> ultimoDomingo = recarregado.getAgenda().listarConsultasDoDia(SEGUNDA.plusDays(27));
        assertEquals(16, ultimoDomingo.size());
        assertEquals(LocalTime.of(9, 0), ultimoDomingo.get(0).getDataHoraInicio().toLocalTime());
        assertEquals(LocalTime.of(9, 30), ultimoDomingo.get(0).getDataHoraFim().toLocalTime());
    }

    @Test
    void rejeitaCargaHorariaInsuficienteSemAlterarMemoriaOuArquivo() throws IOException {
        List<DisponibilidadeDiaSemana> grade = List.of(disponibilidade(DayOfWeek.MONDAY, 8, 60));
        hospital.configurarAgenda(medico, grade, QUARTA);
        List<Consulta> consultasAnteriores = medico.getAgenda().getConsultas();
        String jsonAnterior = Files.readString(arquivo);
        hospital.gravacoes = 0;
        DisponibilidadeDiaSemana curta = new DisponibilidadeDiaSemana(DayOfWeek.FRIDAY,
                LocalTime.of(8, 0), LocalTime.of(15, 59), Duration.ofMinutes(30));

        assertThrows(IllegalArgumentException.class, () -> hospital.configurarAgenda(medico, List.of(curta), QUARTA));

        assertEquals(consultasAnteriores, medico.getAgenda().getConsultas());
        assertEquals(grade, medico.getDisponibilidadesProximaSemana(QUARTA));
        assertEquals(0, hospital.gravacoes);
        assertEquals(jsonAnterior, Files.readString(arquivo));
    }

    @Test
    void rejeitaMedicoDeOutraInstanciaMesmoComCpfCadastrado() {
        Medico medicoExterno = new HospitalFacade(arquivo).buscarMedicoPorCpf(medico.getCpf());
        List<DisponibilidadeDiaSemana> grade = List.of(disponibilidade(DayOfWeek.MONDAY, 8, 60));

        assertThrows(DadosInvalidosException.class, () -> hospital.configurarAgenda(medicoExterno, grade));

        assertEquals(0, hospital.gravacoes);
        assertTrue(medicoExterno.getAgenda().getConsultas().isEmpty());
        assertTrue(medico.getAgenda().getConsultas().isEmpty());
    }

    @Test
    void rejeitaMedicoInativoSemAlterarMemoriaOuArquivo() throws IOException {
        List<DisponibilidadeDiaSemana> grade = List.of(disponibilidade(DayOfWeek.MONDAY, 8, 60));
        hospital.configurarAgenda(medico, grade, QUARTA);
        var json = JsonParser.parseString(Files.readString(arquivo)).getAsJsonObject();
        for (var usuario : json.getAsJsonArray("medicos")) {
            var cadastro = usuario.getAsJsonObject();
            if (medico.getNome().equals(cadastro.get("nome").getAsString())) {
                cadastro.addProperty("ativo", false);
            }
        }
        Files.writeString(arquivo, json.toString());
        hospital = new HospitalComContagemDeGravacoes(arquivo);
        medico = hospital.buscarMedicoPorCpf(medico.getCpf());

        assertSame(medico, hospital.buscarMedicoPorCpf(medico.getCpf()));
        assertFalse(medico.isAtivo());

        List<DisponibilidadeDiaSemana> novaGrade = List.of(disponibilidade(DayOfWeek.FRIDAY, 9, 30));
        List<Consulta> consultasAnteriores = List.copyOf(medico.getAgenda().getConsultas());
        List<StatusConsulta> statusAnteriores = consultasAnteriores.stream().map(Consulta::getStatus).toList();
        List<LocalDate> vigenciasAnteriores = medico.getDisponibilidadesProximaSemana(QUARTA).stream()
                .map(DisponibilidadeDiaSemana::getDataInicioVigencia).toList();
        String jsonAnterior = Files.readString(arquivo);
        int gravacoesAnteriores = hospital.gravacoes;

        DadosInvalidosException erro = assertThrows(DadosInvalidosException.class,
                () -> hospital.configurarAgenda(medico, novaGrade, QUARTA));

        List<Consulta> consultasAtuais = medico.getAgenda().getConsultas();
        List<DisponibilidadeDiaSemana> disponibilidadeAtual = medico.getDisponibilidadesProximaSemana(QUARTA);
        assertAll(
                () -> assertEquals("O médico está inativo.", erro.getMessage()),
                () -> assertSame(medico, hospital.buscarMedicoPorCpf(medico.getCpf())),
                () -> assertFalse(medico.isAtivo()),
                () -> assertEquals(grade, disponibilidadeAtual),
                () -> assertEquals(vigenciasAnteriores, disponibilidadeAtual.stream()
                        .map(DisponibilidadeDiaSemana::getDataInicioVigencia).toList()),
                () -> assertEquals(consultasAnteriores, consultasAtuais),
                () -> assertEquals(statusAnteriores, consultasAtuais.stream().map(Consulta::getStatus).toList()),
                () -> assertEquals(jsonAnterior, Files.readString(arquivo)),
                () -> assertEquals(gravacoesAnteriores, hospital.gravacoes));
    }

    private DisponibilidadeDiaSemana disponibilidade(DayOfWeek dia, int inicio, int minutos) {
        return new DisponibilidadeDiaSemana(dia, LocalTime.of(inicio, 0),
                LocalTime.of(inicio + 8, 0), Duration.ofMinutes(minutos));
    }

    private static class HospitalComContagemDeGravacoes extends HospitalFacade {
        private int gravacoes;

        HospitalComContagemDeGravacoes(Path arquivo) {
            super(arquivo);
        }

        @Override
        public void salvarAlteracoes() {
            super.salvarAlteracoes();
            gravacoes++;
        }
    }
}
