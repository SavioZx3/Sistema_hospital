package test;

/*
        Mateus Gomes da Silva Matrícula: 202465565C
        Marcos José De Oliveira Júnior Matrícula: 202135011
        Sávio Machado Lima Matrícula: 202435014
 */

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import ufjf.dcc025.hospital.domain.documento.Receita;
import ufjf.dcc025.hospital.domain.usuario.Especialidade;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.domain.usuario.Paciente;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;
import ufjf.dcc025.hospital.exception.DataInvalidaException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReceitaTest {

    private static final LocalDate DATA = LocalDate.of(2025, 3, 10);

    private final Medico medico = new Medico("Médico Teste", "90000000001", "medico@example.com",
            "1234", Especialidade.CLINICA_GERAL);
    private final Paciente paciente = new Paciente("Paciente Teste", "90000000002", "paciente@example.com",
            "1234", "3200000000", "Cidade", "Bairro", "Rua", "10");

    @Test
    void armazenaReferenciasEDataDeEmissao() {
        Receita receita = new Receita(paciente, medico, DATA);

        assertSame(medico, receita.getMedico());
        assertSame(paciente, receita.getPaciente());
        assertEquals(DATA, receita.getDataEmissao());
    }

    @Test
    void incluiDadosEssenciaisNaRepresentacaoTextual() {
        String texto = new Receita(paciente, medico, DATA).toString();

        assertTrue(texto.contains("PACIENTE: " + paciente.getNome()));
        assertTrue(texto.contains(medico.getNome()));
        assertTrue(texto.contains("DATA DE EMISSÃO: " + DATA));
        assertTrue(texto.contains("MEDICAMENTO: Dipirona"));
        assertTrue(texto.contains("QUANTIDADE: 100mg 2x ao dia"));
    }

    @Test
    void rejeitaPacienteNulo() {
        assertThrows(DadosInvalidosException.class, () -> new Receita(null, medico, DATA));
    }

    @Test
    void rejeitaMedicoNulo() {
        assertThrows(DadosInvalidosException.class, () -> new Receita(paciente, null, DATA));
    }

    @Test
    void rejeitaDataNula() {
        assertThrows(DataInvalidaException.class, () -> new Receita(paciente, medico, null));
    }

    @Test
    void aceitaDataDeEmissaoAtual() {
        LocalDate hoje = LocalDate.now();

        Receita receita = new Receita(paciente, medico, hoje);

        assertEquals(hoje, receita.getDataEmissao());
    }

    @Test
    void rejeitaDataDeEmissaoFutura() {
        LocalDate amanha = LocalDate.now().plusDays(1);

        assertThrows(DataInvalidaException.class, () -> new Receita(paciente, medico, amanha));
    }
}
