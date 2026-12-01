package test;

/*
        Mateus Gomes da Silva Matrícula: 202465565C
        Marcos José De Oliveira Júnior Matrícula: 202135011
        Sávio Machado Lima Matrícula: 202435014
 */

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import ufjf.dcc025.hospital.domain.documento.Atestado;
import ufjf.dcc025.hospital.domain.usuario.Especialidade;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.domain.usuario.Paciente;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;
import ufjf.dcc025.hospital.exception.DataInvalidaException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AtestadoTest {

    private static final LocalDate DATA = LocalDate.of(2025, 3, 10);

    private final Medico medico = new Medico("Médico Teste", "90000000001", "medico@example.com",
            "1234", Especialidade.CLINICA_GERAL);
    private final Paciente paciente = new Paciente("Paciente Teste", "90000000002", "paciente@example.com",
            "1234", "3200000000", "Cidade", "Bairro", "Rua", "10");

    @Test
    void armazenaReferenciasEDataDeEmissao() {
        Atestado atestado = new Atestado(medico, paciente, DATA, 14);

        assertEquals(14, atestado.getDiasAfastamento());
        assertSame(medico, atestado.getMedico());
        assertSame(paciente, atestado.getPaciente());
        assertEquals(DATA, atestado.getDataEmissao());
    }

    @Test
    void aceitaDuracaoMinimaDeUmDia() {
        Atestado atestado = new Atestado(medico, paciente, DATA, 1);

        assertEquals(1, atestado.getDiasAfastamento());
    }

    @Test
    void rejeitaDuracaoZero() {
        DadosInvalidosException erro = assertThrows(DadosInvalidosException.class,
                () -> new Atestado(medico, paciente, DATA, 0));

        assertTrue(erro.getMessage().contains("no minimo 1 dia"));
    }

    @Test
    void rejeitaDuracaoNegativa() {
        assertThrows(DadosInvalidosException.class, () -> new Atestado(medico, paciente, DATA, -1));
    }

    @Test
    void rejeitaMedicoNulo() {
        assertThrows(DadosInvalidosException.class, () -> new Atestado(null, paciente, DATA, 14));
    }

    @Test
    void rejeitaPacienteNulo() {
        assertThrows(DadosInvalidosException.class, () -> new Atestado(medico, null, DATA, 14));
    }

    @Test
    void rejeitaDataNula() {
        assertThrows(DataInvalidaException.class, () -> new Atestado(medico, paciente, null, 14));
    }

    @Test
    void rejeitaDataFutura() {
        assertThrows(DataInvalidaException.class, () -> new Atestado(medico, paciente, LocalDate.now().plusDays(1), 14));
    }
}
