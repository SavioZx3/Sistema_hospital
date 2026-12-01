package test;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import ufjf.dcc025.hospital.domain.consulta.Agenda;
import ufjf.dcc025.hospital.domain.consulta.Consulta;
import ufjf.dcc025.hospital.domain.consulta.StatusConsulta;
import ufjf.dcc025.hospital.domain.usuario.DisponibilidadeDiaSemana;
import ufjf.dcc025.hospital.domain.usuario.Especialidade;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.domain.usuario.Paciente;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;

import static org.junit.jupiter.api.Assertions.*;

class AgendaTest {

    private static final LocalDate QUARTA_REFERENCIA = LocalDate.of(2026, 5, 6);
    private static final LocalDate SEGUNDA_SEGUINTE = LocalDate.of(2026, 5, 11);

    private final Medico medico = new Medico("Médico Teste", "90000000001", "medico@example.com",
            "1234", Especialidade.CLINICA_GERAL);

    @Test
    void carregarNovaGradeRemoveDiaQueDeixouDeSerConfigurado() {
        Agenda agenda = medico.getAgenda();
        agenda.carregarNovaGrade(List.of(disponibilidade(DayOfWeek.MONDAY, 8, 60)), QUARTA_REFERENCIA);
        assertFalse(agenda.listarConsultasDoDia(SEGUNDA_SEGUINTE).isEmpty());

        agenda.carregarNovaGrade(List.of(disponibilidade(DayOfWeek.TUESDAY, 8, 60)), QUARTA_REFERENCIA);

        assertTrue(agenda.listarConsultasDoDia(SEGUNDA_SEGUINTE).isEmpty());
    }

    @Test
    void rejeitaReferenciaLivreRemovidaMesmoQuandoExisteNovoHorarioIdentico() {
        Agenda agenda = medico.getAgenda();
        Paciente paciente = criarPaciente();
        medico.atualizarDisponibilidadeSemanal(
                List.of(disponibilidade(DayOfWeek.MONDAY, 8, 60)), QUARTA_REFERENCIA);
        agenda.gerarConsultasProximaSemana(QUARTA_REFERENCIA);
        Consulta removida = agenda.listarConsultasDoDia(SEGUNDA_SEGUINTE).get(0);

        agenda.gerarConsultasProximaSemana(QUARTA_REFERENCIA);

        assertNotSame(removida, agenda.listarConsultasDoDia(SEGUNDA_SEGUINTE).get(0));
        assertThrows(DadosInvalidosException.class, () -> agenda.marcarConsulta(removida, paciente));
        assertThrows(DadosInvalidosException.class, () -> removida.agendar(paciente));
        assertNull(removida.getPaciente());
        Consulta novoHorario = agenda.listarConsultasDoDia(SEGUNDA_SEGUINTE).get(0);
        agenda.marcarConsulta(novoHorario, paciente);
        assertSame(paciente, novoHorario.getPaciente());
    }

    @Test
    void geraQuatroSemanasCompletasERegeneraSemDuplicatas() {
        Agenda agenda = medico.getAgenda();
        List<DisponibilidadeDiaSemana> grade = List.of(
                disponibilidade(DayOfWeek.MONDAY, 8, 60),
                disponibilidade(DayOfWeek.SUNDAY, 8, 60));

        for (int tentativa = 0; tentativa < 2; tentativa++) {
            agenda.carregarNovaGrade(grade, QUARTA_REFERENCIA);
            List<Consulta> geradas = agenda.getConsultas();

            assertEquals(64, geradas.size());
            assertEquals(64, geradas.stream().map(Consulta::getDataHoraInicio).distinct().count());
            Set<LocalDate> diasGerados = geradas.stream().map(Consulta::getData).collect(Collectors.toSet());
            assertEquals(Set.of(
                    SEGUNDA_SEGUINTE, SEGUNDA_SEGUINTE.plusDays(6),
                    SEGUNDA_SEGUINTE.plusDays(7), SEGUNDA_SEGUINTE.plusDays(13),
                    SEGUNDA_SEGUINTE.plusDays(14), SEGUNDA_SEGUINTE.plusDays(20),
                    SEGUNDA_SEGUINTE.plusDays(21), SEGUNDA_SEGUINTE.plusDays(27)), diasGerados);
        }
    }

    @Test
    void substituiHorarioEDuracaoSomenteDentroDosLimitesDaGrade() {
        Agenda agenda = medico.getAgenda();
        // Os horários manuais usam o construtor público, que rejeita datas passadas.
        LocalDate quarta = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.WEDNESDAY));
        LocalDate segunda = quarta.plusDays(5);
        Consulta domingoAtual = adicionarHorario(segunda.minusDays(1), LocalTime.of(8, 0));
        Consulta segundaAposGrade = adicionarHorario(segunda.plusWeeks(4), LocalTime.of(8, 0));
        Consulta domingoFinal = adicionarHorario(segunda.plusDays(27), LocalTime.of(8, 0));
        agenda.carregarNovaGrade(List.of(disponibilidade(DayOfWeek.MONDAY, 8, 60)), quarta);
        List<Consulta> antigos = agenda.listarConsultasDoDia(segunda);

        agenda.carregarNovaGrade(List.of(disponibilidade(DayOfWeek.MONDAY, 9, 30)), quarta);

        assertTrue(agenda.getConsultas().containsAll(List.of(domingoAtual, segundaAposGrade)));
        assertFalse(agenda.getConsultas().contains(domingoFinal));
        assertTrue(antigos.stream().noneMatch(agenda.getConsultas()::contains));
        for (int semana = 0; semana < 4; semana++) {
            List<Consulta> horarios = agenda.listarConsultasDoDia(segunda.plusWeeks(semana));
            assertEquals(16, horarios.size());
            assertEquals(LocalTime.of(9, 0), horarios.get(0).getDataHoraInicio().toLocalTime());
            assertEquals(LocalTime.of(17, 0), horarios.get(15).getDataHoraFim().toLocalTime());
            assertTrue(horarios.stream().allMatch(c ->
                    Duration.between(c.getDataHoraInicio(), c.getDataHoraFim()).equals(Duration.ofMinutes(30))));
        }
    }

    @Test
    void preservaTodosOsEstadosOcupadosEBloqueiaSobreposicoes() {
        Agenda agenda = medico.getAgenda();
        Paciente paciente = criarPaciente();
        // O domínio também impede iniciar um atendimento após o horário de término.
        LocalDate segunda = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        Consulta agendada = adicionarHorario(segunda, LocalTime.of(8, 30));
        Consulta emAndamento = adicionarHorario(segunda, LocalTime.of(10, 30));
        Consulta realizada = adicionarHorario(segunda, LocalTime.of(12, 30));
        Consulta falta = adicionarHorario(segunda.plusDays(1), LocalTime.of(8, 30));
        for (Consulta ocupada : List.of(agendada, emAndamento, realizada, falta)) {
            agenda.marcarConsulta(ocupada, paciente);
        }
        emAndamento.marcarInicioConsulta();
        realizada.marcarInicioConsulta();
        realizada.marcarConcluida();
        falta.registrarFalta();

        agenda.carregarNovaGrade(List.of(disponibilidade(DayOfWeek.MONDAY, 8, 60)), segunda.minusDays(1));

        assertTrue(agenda.getConsultas().containsAll(List.of(agendada, emAndamento, realizada, falta)));
        assertEquals(StatusConsulta.AGENDADA, agendada.getStatus());
        assertEquals(StatusConsulta.EM_ANDAMENTO, emAndamento.getStatus());
        assertEquals(StatusConsulta.REALIZADA, realizada.getStatus());
        assertEquals(StatusConsulta.FALTA, falta.getStatus());
        assertEquals(List.of(falta), agenda.listarConsultasDoDia(segunda.plusDays(1)));
        assertEquals(List.of(LocalTime.of(14, 0), LocalTime.of(15, 0)),
                agenda.listarConsultasDoDia(segunda).stream().filter(Consulta::isDisponivel)
                        .map(c -> c.getDataHoraInicio().toLocalTime()).toList());
    }

    @Test
    void avancarParaSegundaNaoRenovaGradeEReconfigurarPreservaSemanaEVigenciaAnteriores() {
        Agenda agenda = medico.getAgenda();
        LocalDate domingo = LocalDate.of(2026, 5, 10);
        LocalDate segunda = domingo.plusDays(1);
        List<DisponibilidadeDiaSemana> grade = List.of(disponibilidade(DayOfWeek.MONDAY, 8, 60));
        medico.atualizarDisponibilidadeSemanal(grade, domingo);
        agenda.carregarNovaGrade(grade, domingo);
        List<Consulta> horariosDaSemanaAtual = agenda.listarConsultasDoDia(segunda);

        agenda.gerarConsultasProximaSemana(segunda);
        assertTrue(agenda.listarConsultasDoDia(segunda.plusWeeks(4)).isEmpty());
        assertTrue(medico.getDisponibilidadesProximaSemana(segunda).isEmpty());

        // Reutilizar a mesma configuração em outra vigência deve preservar a anterior.
        List<DisponibilidadeDiaSemana> gradeAnterior = medico.getDisponibilidadesProximaSemana(domingo);
        medico.atualizarDisponibilidadeSemanal(gradeAnterior, segunda);
        medico.atualizarDisponibilidadeSemanal(grade, segunda);
        assertEquals(segunda, medico.getDisponibilidadesProximaSemana(domingo).get(0).getDataInicioVigencia());
        assertEquals(segunda.plusWeeks(1),
                medico.getDisponibilidadesProximaSemana(segunda).get(0).getDataInicioVigencia());

        agenda.carregarNovaGrade(grade, segunda);
        assertEquals(horariosDaSemanaAtual, agenda.listarConsultasDoDia(segunda));
        assertEquals(8, agenda.listarConsultasDoDia(segunda.plusWeeks(4)).size());
        assertTrue(agenda.listarConsultasDoDia(segunda.plusWeeks(5)).isEmpty());
    }

    @Test
    void paraAoAtingirFimDoDiaSemDarVoltaNaMeiaNoite() {
        LocalDate domingo = LocalDate.of(2026, 5, 10);
        DisponibilidadeDiaSemana tarde = new DisponibilidadeDiaSemana(DayOfWeek.MONDAY,
                LocalTime.of(14, 0), LocalTime.of(23, 59), Duration.ofHours(8));

        medico.getAgenda().carregarNovaGrade(List.of(tarde), domingo);

        List<Consulta> primeiroDia = medico.getAgenda().listarConsultasDoDia(domingo.plusDays(1));
        assertEquals(1, primeiroDia.size());
        assertEquals(LocalTime.of(22, 0), primeiroDia.get(0).getDataHoraFim().toLocalTime());
    }

    private Paciente criarPaciente() {
        return new Paciente("Paciente Teste", "90000000002", "paciente@example.com",
                "1234", "3200000000", "Cidade", "Bairro", "Rua", "10");
    }

    private Consulta adicionarHorario(LocalDate data, LocalTime inicio) {
        Consulta horario = new Consulta(data, inicio, inicio.plusHours(1), medico);
        medico.getAgenda().adicionarConsultaManual(horario);
        return horario;
    }

    private DisponibilidadeDiaSemana disponibilidade(DayOfWeek dia, int inicio, int minutos) {
        return new DisponibilidadeDiaSemana(dia, LocalTime.of(inicio, 0),
                LocalTime.of(inicio + 8, 0), Duration.ofMinutes(minutos));
    }
}
