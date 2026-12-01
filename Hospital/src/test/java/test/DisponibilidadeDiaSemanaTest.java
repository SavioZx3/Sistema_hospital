package test;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;
import ufjf.dcc025.hospital.domain.usuario.DisponibilidadeDiaSemana;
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

    private DisponibilidadeDiaSemana criarDisponibilidade() {
        return new DisponibilidadeDiaSemana(DIA, INICIO, FIM, DURACAO);
    }
}
