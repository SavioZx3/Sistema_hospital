package test;

import org.junit.jupiter.api.Test;
import ufjf.dcc025.hospital.domain.value.Senha;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SenhaTest {

    @Test
    void aceitaSenhaValida() {
        assertEquals("senha123", new Senha("senha123").getInfo());
    }

    @Test
    void aceitaSenhaComQuatroCaracteres() {
        assertEquals("abcd", new Senha("abcd").getInfo());
    }

    @Test
    void rejeitaSenhaComMenosDeQuatroCaracteres() {
        assertThrows(DadosInvalidosException.class, () -> new Senha("abc"));
    }

    @Test
    void rejeitaSenhaNula() {
        assertThrows(DadosInvalidosException.class, () -> new Senha(null));
    }

    @Test
    void rejeitaSenhaVazia() {
        assertThrows(DadosInvalidosException.class, () -> new Senha(""));
    }

    @Test
    void rejeitaSenhaComApenasEspacos() {
        assertThrows(DadosInvalidosException.class, () -> new Senha("    "));
    }

    @Test
    void rejeitaSenhaAbaixoDoMinimoAposRemoverEspacosExternos() {
        assertThrows(DadosInvalidosException.class, () -> new Senha(" abc "));
    }

    @Test
    void aceitaTentativaComSenhaCorreta() {
        assertTrue(new Senha("senha123").verificar("senha123"));
    }

    @Test
    void rejeitaTentativaComSenhaIncorreta() {
        assertFalse(new Senha("senha123").verificar("senha456"));
    }

    @Test
    void rejeitaTentativaComSenhaNula() {
        assertFalse(new Senha("senha123").verificar(null));
    }

    @Test
    void preservaEspacosExternosNoValorENaComparacao() {
        Senha senha = new Senha(" abcd ");

        assertEquals(" abcd ", senha.getInfo());
        assertTrue(senha.verificar(" abcd "));
        assertFalse(senha.verificar("abcd"));
    }

    @Test
    void mascaraSenhaNaRepresentacaoTextual() {
        assertEquals("****", new Senha("senha123").toString());
    }
}
