package test;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import ufjf.dcc025.hospital.domain.value.Email;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;

public class EmailTest {

    @Test
    public void emailValido() throws DadosInvalidosException {
        Email email = new Email("ana@example.com");

        Assertions.assertEquals("ana@example.com", email.getEmail());
    }

    @Test
    public void normalizaEmailParaMinusculas() throws DadosInvalidosException {
        Email email = new Email("ANA@EXAMPLE.COM");

        Assertions.assertEquals("ana@example.com", email.getEmail());
    }

    @Test
    void removeEspacosExternos() {
        Assertions.assertEquals("ana@example.com", new Email("  ana@example.com  ").getEmail());
    }

    @Test
    void usaEnderecoNormalizadoNaIgualdadeENoHashCode() {
        Email original = new Email("ana@example.com");
        Email equivalente = new Email("  ANA@EXAMPLE.COM  ");

        Assertions.assertEquals(original, equivalente);
        Assertions.assertEquals(original.hashCode(), equivalente.hashCode());
        Assertions.assertNotEquals(original, new Email("bia@example.com"));
    }

    @Test
    public void rejeitaEmailSemArroba() {
        Assertions.assertThrows(DadosInvalidosException.class, () -> new Email("ana.example.com"));
    }

    @Test
    public void rejeitaEmailSemDominio() {
        Assertions.assertThrows(DadosInvalidosException.class, () -> new Email("ana@"));
    }

    @Test
    public void rejeitaEmailVazio() {
        Assertions.assertThrows(DadosInvalidosException.class, () -> new Email(""));
    }

    @Test
    public void rejeitaEmailNulo() {
        Assertions.assertThrows(DadosInvalidosException.class, () -> new Email(null));
    }
}
