package test;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import ufjf.dcc025.hospital.domain.documento.Exame;
import ufjf.dcc025.hospital.domain.usuario.Especialidade;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.domain.usuario.Paciente;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ExameTest {

    private static final LocalDate DATA = LocalDate.of(2025, 3, 10);

    private final Medico medico = new Medico("Médico Teste", "90000000001", "medico@example.com",
            "1234", Especialidade.CLINICA_GERAL);
    private final Paciente paciente = new Paciente("Paciente Teste", "90000000002", "paciente@example.com",
            "1234", "3200000000", "Cidade", "Bairro", "Rua", "10");

    @Test
    void armazenaReferenciasEDataDeEmissao() {
        Exame exame = new Exame(DATA, medico, paciente);

        assertSame(medico, exame.getMedico());
        assertSame(paciente, exame.getPaciente());
        assertEquals(DATA, exame.getDataEmissao());
    }

    @Test
    void rejeitaMedicoNulo() {
        assertThrows(IllegalArgumentException.class, () -> new Exame(DATA, null, paciente));
    }

    @Test
    void rejeitaPacienteNulo() {
        assertThrows(IllegalArgumentException.class, () -> new Exame(DATA, medico, null));
    }

    @Test
    void rejeitaDataNula() {
        assertThrows(IllegalArgumentException.class, () -> new Exame(null, medico, paciente));
    }

    @Test
    void rejeitaDataFutura() {
        assertThrows(IllegalArgumentException.class, () -> new Exame(LocalDate.now().plusDays(1), medico, paciente));
    }
}
