package test;

import org.junit.jupiter.api.Test;
import ufjf.dcc025.hospital.domain.usuario.Paciente;
import ufjf.dcc025.hospital.domain.usuario.StatusInternacao;
import ufjf.dcc025.hospital.domain.usuario.StatusVisita;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PacienteTest {

    private static final String TELEFONE = "32 91111-2222";

    @Test
    void armazenaTelefoneInformado() {
        assertEquals(TELEFONE, criarPaciente(TELEFONE).getTelefone());
    }

    @Test
    void rejeitaTelefoneNuloNaConstrucao() {
        assertThrows(DadosInvalidosException.class, () -> criarPaciente(null));
    }

    @Test
    void rejeitaTelefoneVazioNaConstrucao() {
        assertThrows(DadosInvalidosException.class, () -> criarPaciente(""));
    }

    @Test
    void rejeitaTelefoneComApenasEspacosNaConstrucao() {
        assertThrows(DadosInvalidosException.class, () -> criarPaciente("   "));
    }

    @Test
    void atualizaTelefoneValido() {
        Paciente paciente = criarPaciente(TELEFONE);
        String novoTelefone = "32 93333-4444";

        paciente.setTelefone(novoTelefone);

        assertEquals(novoTelefone, paciente.getTelefone());
    }

    @Test
    void preservaTelefoneAoRejeitarValorNulo() {
        verificarRejeicaoSemAlterarTelefone(null);
    }

    @Test
    void preservaTelefoneAoRejeitarValorVazio() {
        verificarRejeicaoSemAlterarTelefone("");
    }

    @Test
    void preservaTelefoneAoRejeitarValorComApenasEspacos() {
        verificarRejeicaoSemAlterarTelefone("   ");
    }

    @Test
    void controlaVisitasSomenteDuranteInternacao() {
        Paciente paciente = criarPaciente(TELEFONE);

        assertEquals(StatusInternacao.NAO_INTERNADO, paciente.getStatusInternacao());
        assertEquals(StatusVisita.APTO, paciente.getStatusVisita());
        assertFalse(paciente.podeReceberVisita());
        assertThrows(IllegalStateException.class, paciente::alternarStatusVisita);

        paciente.internar();
        assertEquals(StatusInternacao.INTERNADO, paciente.getStatusInternacao());
        assertTrue(paciente.podeReceberVisita());
        paciente.alternarStatusVisita();
        assertEquals(StatusVisita.INAPTO, paciente.getStatusVisita());
        assertFalse(paciente.podeReceberVisita());

        paciente.darAlta();
        assertEquals(StatusInternacao.ALTA, paciente.getStatusInternacao());
        assertFalse(paciente.podeReceberVisita());
        assertThrows(IllegalStateException.class, paciente::alternarStatusVisita);
        paciente.internar();
        assertEquals(StatusVisita.INAPTO, paciente.getStatusVisita());
        paciente.alternarStatusVisita();
        assertTrue(paciente.podeReceberVisita());
        paciente.darAlta();
        assertFalse(paciente.podeReceberVisita());
    }

    private void verificarRejeicaoSemAlterarTelefone(String novoTelefone) {
        Paciente paciente = criarPaciente(TELEFONE);

        assertThrows(DadosInvalidosException.class, () -> paciente.setTelefone(novoTelefone));

        assertEquals(TELEFONE, paciente.getTelefone());
    }

    private Paciente criarPaciente(String telefone) {
        return new Paciente("Paciente Teste", "90000000002", "paciente@example.com",
                "1234", telefone, "Cidade", "Bairro", "Rua", "10");
    }
}
