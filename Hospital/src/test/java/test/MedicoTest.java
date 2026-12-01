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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MedicoTest {

    private static final LocalDate DATA_REFERENCIA = LocalDate.of(2025, 3, 12);

    @Test
    void rejeitaEspecialidadeNula() {
        assertThrows(DadosInvalidosException.class, () -> criarMedico(null));
    }

    @Test
    void rejeitaDisponibilidadeNulaEPreservaConfiguracao() {
        verificarRejeicaoSemAlterarConfiguracao(null);
    }

    @Test
    void rejeitaDisponibilidadeVaziaEPreservaConfiguracao() {
        verificarRejeicaoSemAlterarConfiguracao(List.of());
    }

    @Test
    void rejeitaDiaDuplicadoMesmoComOitoHorasEPreservaConfiguracao() {
        List<DisponibilidadeDiaSemana> diasDuplicados = List.of(
                criarDisponibilidade(DayOfWeek.MONDAY, 8, 12),
                criarDisponibilidade(DayOfWeek.MONDAY, 13, 17));

        IllegalArgumentException erro = verificarRejeicaoSemAlterarConfiguracao(diasDuplicados);

        assertTrue(erro.getMessage().contains("Dia duplicado"));
    }

    private IllegalArgumentException verificarRejeicaoSemAlterarConfiguracao(
            List<DisponibilidadeDiaSemana> novaDisponibilidade) {
        Medico medico = criarMedico(Especialidade.CLINICA_GERAL);
        List<DisponibilidadeDiaSemana> anterior = List.of(
                criarDisponibilidade(DayOfWeek.WEDNESDAY, 8, 16));
        medico.atualizarDisponibilidadeSemanal(anterior, DATA_REFERENCIA);

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> medico.atualizarDisponibilidadeSemanal(novaDisponibilidade, DATA_REFERENCIA));

        assertEquals(anterior, medico.getDisponibilidadesProximaSemana(DATA_REFERENCIA));
        return erro;
    }

    private Medico criarMedico(Especialidade especialidade) {
        return new Medico("Médico Teste", "90000000001", "medico@example.com", "1234", especialidade);
    }

    private DisponibilidadeDiaSemana criarDisponibilidade(DayOfWeek dia, int inicio, int fim) {
        return new DisponibilidadeDiaSemana(dia, LocalTime.of(inicio, 0), LocalTime.of(fim, 0),
                Duration.ofMinutes(30));
    }
}
