package test;

import org.junit.jupiter.api.Test;
import ufjf.dcc025.hospital.domain.value.Endereco;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EnderecoTest {

    private static final String CIDADE = "Juiz de Fora";
    private static final String BAIRRO = "Centro";
    private static final String RUA = "Rua Halfeld";
    private static final String NUMERO = "100";

    private static final String NOVA_CIDADE = "Belo Horizonte";
    private static final String NOVO_BAIRRO = "Savassi";
    private static final String NOVA_RUA = "Rua Pernambuco";
    private static final String NOVO_NUMERO = "250";

    @Test
    void armazenaCidadeBairroRuaENumero() {
        verificarCampos(criarEndereco(), CIDADE, BAIRRO, RUA, NUMERO);
    }

    @Test
    void rejeitaCidadeInvalidaNaConstrucao() {
        for (String entrada : new String[]{null, "", "   "}) {
            assertThrows(DadosInvalidosException.class, () -> new Endereco(entrada, BAIRRO, RUA, NUMERO));
        }
    }

    @Test
    void rejeitaBairroInvalidoNaConstrucao() {
        for (String entrada : new String[]{null, "", "   "}) {
            assertThrows(DadosInvalidosException.class, () -> new Endereco(CIDADE, entrada, RUA, NUMERO));
        }
    }

    @Test
    void rejeitaRuaInvalidaNaConstrucao() {
        for (String entrada : new String[]{null, "", "   "}) {
            assertThrows(DadosInvalidosException.class, () -> new Endereco(CIDADE, BAIRRO, entrada, NUMERO));
        }
    }

    @Test
    void rejeitaNumeroInvalidoNaConstrucao() {
        for (String entrada : new String[]{null, "", "   "}) {
            assertThrows(DadosInvalidosException.class, () -> new Endereco(CIDADE, BAIRRO, RUA, entrada));
        }
    }

    @Test
    void atualizaCidadeBairroRuaENumero() {
        Endereco endereco = criarEndereco();

        endereco.setLogradouro(NOVA_CIDADE, NOVO_BAIRRO, NOVA_RUA, NOVO_NUMERO);

        verificarCampos(endereco, NOVA_CIDADE, NOVO_BAIRRO, NOVA_RUA, NOVO_NUMERO);
    }

    @Test
    void preservaEnderecoAoTentarAtualizarComCidadeInvalida() {
        for (String entrada : new String[]{null, "", "   "}) {
            verificarRejeicaoDaAtualizacao(entrada, NOVO_BAIRRO, NOVA_RUA, NOVO_NUMERO);
        }
    }

    @Test
    void preservaEnderecoAoTentarAtualizarComBairroInvalido() {
        for (String entrada : new String[]{null, "", "   "}) {
            verificarRejeicaoDaAtualizacao(NOVA_CIDADE, entrada, NOVA_RUA, NOVO_NUMERO);
        }
    }

    @Test
    void preservaEnderecoAoTentarAtualizarComRuaInvalida() {
        for (String entrada : new String[]{null, "", "   "}) {
            verificarRejeicaoDaAtualizacao(NOVA_CIDADE, NOVO_BAIRRO, entrada, NOVO_NUMERO);
        }
    }

    @Test
    void preservaEnderecoAoTentarAtualizarComNumeroInvalido() {
        for (String entrada : new String[]{null, "", "   "}) {
            verificarRejeicaoDaAtualizacao(NOVA_CIDADE, NOVO_BAIRRO, NOVA_RUA, entrada);
        }
    }

    private Endereco criarEndereco() {
        // OBS-03: a ordem efetiva é cidade, bairro, rua e número.
        return new Endereco(CIDADE, BAIRRO, RUA, NUMERO);
    }

    private void verificarRejeicaoDaAtualizacao(String cidade, String bairro, String rua, String numero) {
        Endereco endereco = criarEndereco();

        assertThrows(DadosInvalidosException.class, () -> endereco.setLogradouro(cidade, bairro, rua, numero));

        verificarCampos(endereco, CIDADE, BAIRRO, RUA, NUMERO);
    }

    private void verificarCampos(Endereco endereco, String cidade, String bairro, String rua, String numero) {
        assertAll(
                () -> assertEquals(cidade, endereco.getCidade(), "cidade"),
                () -> assertEquals(bairro, endereco.getBairro(), "bairro"),
                () -> assertEquals(rua, endereco.getRua(), "rua"),
                () -> assertEquals(numero, endereco.getNumero(), "número")
        );
    }
}
