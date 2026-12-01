/*
    Mateus Gomes da Silva Matrícula: 202465565C 
    Marcos José De Oliveira Júnior Matrícula: 202135011 
    Sávio Machado Lima Matrícula: 202435014
*/
package test;

import org.junit.jupiter.api.Test;
import ufjf.dcc025.hospital.domain.value.Cpf;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;

import static org.junit.jupiter.api.Assertions.*;

class ValidadorCpfTest {

    @Test
    void aceitaENormalizaCpfComOuSemMascaraEEspacosExternos() {
        assertEquals("12345678900", new Cpf("12345678900").getNumero());
        assertEquals("12345678900", new Cpf("123.456.789-00").getNumero());
        assertEquals("12345678900", new Cpf("  123.456.789-00  ").toString());
    }

    @Test
    void aceitaCpfsFicticiosComDigitosRepetidosOuSemDigitosVerificadoresValidos() {
        assertEquals("00000000000", new Cpf("000.000.000-00").getNumero());
        assertEquals("11111111111", new Cpf("111.111.111-11").getNumero());
        assertEquals("22222222222", new Cpf("222.222.222-22").getNumero());
        assertEquals("12345678900", new Cpf("12345678900").getNumero());
    }

    @Test
    void rejeitaCpfAusenteOuComFormatoInvalido() {
        assertThrows(DadosInvalidosException.class, () -> new Cpf(null));
        for (String entrada : new String[]{"", "  ", "1234567890", "123456789000",
                "12345678900abc", "+12345678900", "123-456-789.00", "123 456 789 00"}) {
            assertThrows(DadosInvalidosException.class, () -> new Cpf(entrada), entrada);
        }
    }

    @Test
    void usaValorNormalizadoNaIgualdadeENoHashCode() {
        Cpf semMascara = new Cpf("12345678900");
        Cpf comMascara = new Cpf("123.456.789-00");
        assertEquals(semMascara, comMascara);
        assertEquals(semMascara.hashCode(), comMascara.hashCode());
        assertNotEquals(semMascara, new Cpf("12345678901"));
    }
}
