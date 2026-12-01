package test;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import ufjf.dcc025.hospital.domain.usuario.DisponibilidadeDiaSemana;
import ufjf.dcc025.hospital.domain.usuario.Especialidade;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DisponibilidadeDiaSemanaTest {

    private static final DayOfWeek DIA = DayOfWeek.MONDAY;
    private static final LocalTime INICIO = LocalTime.of(8, 0);
    private static final LocalTime FIM = LocalTime.of(12, 0);
    private static final Duration DURACAO = Duration.ofMinutes(30);

    @Test
    void armazenaAtributosECalculaCargaHorariaEQuantidadeDeHorarios() {
        DisponibilidadeDiaSemana disponibilidade = criarDisponibilidade();

        assertEquals(DIA, disponibilidade.getDiaSemana());
        assertEquals(INICIO, disponibilidade.getHorarioInicio());
        assertEquals(FIM, disponibilidade.getHorarioFim());
        assertEquals(DURACAO, disponibilidade.getDuracaoConsulta());
        assertEquals(Duration.ofHours(4), disponibilidade.getCargaHorariaDia());
        assertEquals(8, disponibilidade.getQuantidadeSlots());
    }

    @Test
    void desconsideraIntervaloRestanteQueNaoComportaConsulta() {
        DisponibilidadeDiaSemana disponibilidade = new DisponibilidadeDiaSemana(
                DIA, INICIO, LocalTime.of(10, 15), DURACAO);

        assertEquals(4, disponibilidade.getQuantidadeSlots());
    }

    @Test
    void aceitaUmaConsultaComDuracaoIgualAoIntervalo() {
        DisponibilidadeDiaSemana disponibilidade = new DisponibilidadeDiaSemana(
                DIA, INICIO, LocalTime.of(9, 0), Duration.ofHours(1));

        assertEquals(1, disponibilidade.getQuantidadeSlots());
    }

    @Test
    void rejeitaDiaDaSemanaNulo() {
        assertThrows(DadosInvalidosException.class,
                () -> new DisponibilidadeDiaSemana(null, INICIO, FIM, DURACAO));
    }

    @Test
    void rejeitaHorarioInicialNulo() {
        assertThrows(DadosInvalidosException.class,
                () -> new DisponibilidadeDiaSemana(DIA, null, FIM, DURACAO));
    }

    @Test
    void rejeitaHorarioFinalNulo() {
        assertThrows(DadosInvalidosException.class,
                () -> new DisponibilidadeDiaSemana(DIA, INICIO, null, DURACAO));
    }

    @Test
    void rejeitaHorariosIguais() {
        DadosInvalidosException erro = assertThrows(DadosInvalidosException.class,
                () -> new DisponibilidadeDiaSemana(DIA, INICIO, INICIO, DURACAO));

        assertEquals("Horário inválido.", erro.getMessage());
    }

    @Test
    void rejeitaInicioPosteriorAoFim() {
        DadosInvalidosException erro = assertThrows(DadosInvalidosException.class,
                () -> new DisponibilidadeDiaSemana(DIA, FIM, INICIO, DURACAO));

        assertEquals("Horário inválido.", erro.getMessage());
    }

    @Test
    void rejeitaDuracaoNula() {
        assertThrows(DadosInvalidosException.class,
                () -> new DisponibilidadeDiaSemana(DIA, INICIO, FIM, null));
    }

    @Test
    void rejeitaDuracaoZero() {
        assertThrows(DadosInvalidosException.class,
                () -> new DisponibilidadeDiaSemana(DIA, INICIO, FIM, Duration.ZERO));
    }

    @Test
    void rejeitaDuracaoNegativa() {
        assertThrows(DadosInvalidosException.class,
                () -> new DisponibilidadeDiaSemana(DIA, INICIO, FIM, Duration.ofMinutes(-1)));
    }

    @Test
    void rejeitaDuracaoMaiorQueOIntervalo() {
        assertThrows(DadosInvalidosException.class,
                () -> new DisponibilidadeDiaSemana(DIA, INICIO, FIM, Duration.ofMinutes(241)));
    }

    @Test
    void usaOsQuatroAtributosNaIgualdade() {
        DisponibilidadeDiaSemana original = criarDisponibilidade();
        DisponibilidadeDiaSemana equivalente = criarDisponibilidade();

        assertEquals(original, equivalente);
        assertEquals(original.hashCode(), equivalente.hashCode());
        assertNotEquals(original, new DisponibilidadeDiaSemana(DayOfWeek.TUESDAY, INICIO, FIM, DURACAO));
        assertNotEquals(original, new DisponibilidadeDiaSemana(DIA, INICIO.plusHours(1), FIM, DURACAO));
        assertNotEquals(original, new DisponibilidadeDiaSemana(DIA, INICIO, FIM.plusHours(1), DURACAO));
        assertNotEquals(original, new DisponibilidadeDiaSemana(DIA, INICIO, FIM, Duration.ofHours(1)));
    }

    @Test
    void rejeitaDuracaoInferiorAUmMinuto() {
        assertThrows(DadosInvalidosException.class,
                () -> new DisponibilidadeDiaSemana(DIA, INICIO, FIM, Duration.ofSeconds(30)));
    }

    @Test
    void rejeitaDuracaoDeCincoMinutos() {
        assertThrows(DadosInvalidosException.class,
                () -> new DisponibilidadeDiaSemana(DIA, INICIO, FIM, Duration.ofMinutes(5)));
    }

    @Test
    void rejeitaDuracaoDeNoveMinutos() {
        assertThrows(DadosInvalidosException.class,
                () -> new DisponibilidadeDiaSemana(DIA, INICIO, FIM, Duration.ofMinutes(9)));
    }

    @Test
    void rejeitaDuracaoLogoAbaixoDeDezMinutos() {
        assertThrows(DadosInvalidosException.class,
                () -> new DisponibilidadeDiaSemana(DIA, INICIO, FIM, Duration.ofMinutes(10).minusNanos(1)));
    }

    @Test
    void rejeitaDuracaoComSegundosResiduais() {
        assertThrows(DadosInvalidosException.class,
                () -> new DisponibilidadeDiaSemana(DIA, INICIO, FIM, Duration.ofMinutes(10).plusSeconds(30)));
    }

    @Test
    void rejeitaDuracaoComNanossegundosResiduais() {
        assertThrows(DadosInvalidosException.class,
                () -> new DisponibilidadeDiaSemana(DIA, INICIO, FIM, Duration.ofMinutes(10).plusNanos(1)));
    }

    @Test
    void calculaVinteEQuatroHorariosComDuracaoMinima() {
        assertQuantidadeCalculadaEGerada(FIM, Duration.ofMinutes(10), 24);
    }

    @Test
    void calculaSeisHorariosEmUmaHoraComDuracaoMinima() {
        assertQuantidadeCalculadaEGerada(LocalTime.of(9, 0), Duration.ofMinutes(10), 6);
    }

    @Test
    void desconsideraCincoMinutosRestantesComDuracaoMinima() {
        assertQuantidadeCalculadaEGerada(LocalTime.of(9, 5), Duration.ofMinutes(10), 6);
    }

    @Test
    void aceitaOnzeMinutosEContaApenasHorariosCompletos() {
        assertQuantidadeCalculadaEGerada(LocalTime.of(9, 0), Duration.ofMinutes(11), 5);
    }

    @Test
    void aceitaUmUnicoHorarioDeDezMinutos() {
        assertQuantidadeCalculadaEGerada(LocalTime.of(8, 10), Duration.ofMinutes(10), 1);
    }

    private void assertQuantidadeCalculadaEGerada(LocalTime fim, Duration duracao, int quantidade) {
        DisponibilidadeDiaSemana disponibilidade = new DisponibilidadeDiaSemana(DIA, INICIO, fim, duracao);
        Medico medico = new Medico("Médico Teste", "90000000001", "medico@example.com",
                "1234", Especialidade.CLINICA_GERAL);
        LocalDate domingo = LocalDate.of(2026, 5, 10);

        medico.getAgenda().carregarNovaGrade(List.of(disponibilidade), domingo);

        assertEquals(duracao, disponibilidade.getDuracaoConsulta());
        assertEquals(quantidade, disponibilidade.getQuantidadeSlots());
        assertEquals(quantidade, medico.getAgenda().listarConsultasDoDia(domingo.plusDays(1)).size());
    }

    private DisponibilidadeDiaSemana criarDisponibilidade() {
        return new DisponibilidadeDiaSemana(DIA, INICIO, FIM, DURACAO);
    }
}
