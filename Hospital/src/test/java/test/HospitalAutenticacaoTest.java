package test;

import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ufjf.dcc025.hospital.application.facade.HospitalFacade;
import ufjf.dcc025.hospital.domain.usuario.Especialidade;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.domain.usuario.Paciente;
import ufjf.dcc025.hospital.domain.usuario.Recepcionista;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;
import ufjf.dcc025.hospital.exception.UsuarioNaoEncontradoException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class HospitalAutenticacaoTest {

    private static final String SENHA_PACIENTE = "paciente123";
    private static final String SENHA_MEDICO = "medico456";

    @TempDir
    Path pasta;
    private HospitalFacade hospital;
    private Paciente paciente;
    private Medico medico;

    @BeforeEach
    void cadastrarUsuarios() {
        hospital = new HospitalFacade(pasta.resolve("hospital.json"));
        paciente = new Paciente("Paciente Teste", "90000000002", "paciente-auth@example.com",
                SENHA_PACIENTE, "3200000000", "Cidade", "Bairro", "Rua", "10");
        medico = new Medico("Médico Teste", "90000000001", "medico-auth@example.com",
                SENHA_MEDICO, Especialidade.CLINICA_GERAL);
        hospital.cadastrarPaciente(paciente);
        hospital.cadastrarMedico(medico);
    }

    @Test
    void autenticaPacienteCadastrado() {
        assertSame(paciente, hospital.autenticar(paciente.getEnderecoEmail(), SENHA_PACIENTE));
    }

    @Test
    void autenticaMedicoCadastrado() {
        assertSame(medico, hospital.autenticar(medico.getEnderecoEmail(), SENHA_MEDICO));
    }

    @Test
    void autenticaRecepcionistaCriadoComOsDadosPadrao() {
        Recepcionista recepcionista = assertInstanceOf(Recepcionista.class,
                hospital.autenticar("recep@hospital.com", "1234"));

        assertEquals("22222222222", recepcionista.getCpf());
        assertEquals("recep@hospital.com", recepcionista.getEnderecoEmail());
    }

    @Test
    void autenticaComEmailEmCapitalizacaoDiferente() {
        assertSame(paciente, hospital.autenticar("Paciente-AUTH@Example.COM", SENHA_PACIENTE));
    }

    @Test
    void autenticaComEspacosExternosNoEmail() {
        assertSame(paciente, hospital.autenticar("  " + paciente.getEnderecoEmail() + "  ", SENHA_PACIENTE));
    }

    @Test
    void rejeitaSenhaIncorretaParaEmailCadastrado() {
        assertThrows(DadosInvalidosException.class,
                () -> hospital.autenticar(paciente.getEnderecoEmail(), SENHA_MEDICO));
    }

    @Test
    void rejeitaSenhaVaziaParaEmailCadastrado() {
        assertThrows(DadosInvalidosException.class,
                () -> hospital.autenticar(paciente.getEnderecoEmail(), ""));
    }

    @Test
    void rejeitaSenhaNulaParaEmailCadastrado() {
        assertThrows(DadosInvalidosException.class,
                () -> hospital.autenticar(paciente.getEnderecoEmail(), null));
    }

    @Test
    void rejeitaEmailNaoCadastrado() {
        assertThrows(UsuarioNaoEncontradoException.class,
                () -> hospital.autenticar("ausente-auth@example.com", SENHA_PACIENTE));
    }

    @Test
    void rejeitaEmailNulo() {
        verificaEmailAusente(null);
    }

    @Test
    void rejeitaEmailVazio() {
        verificaEmailAusente("");
    }

    @Test
    void rejeitaEmailComApenasEspacos() {
        verificaEmailAusente("   ");
    }

    @Test
    void bloqueiaMedicoDesativadoMesmoAposRecarregarELiberaAposReativar() {
        Path arquivo = pasta.resolve("hospital.json");
        String email = medico.getEnderecoEmail();
        hospital.desativarMedico(medico);

        DadosInvalidosException erro = assertThrows(DadosInvalidosException.class,
                () -> hospital.autenticar(email, SENHA_MEDICO));
        assertEquals("O médico está inativo.", erro.getMessage());

        HospitalFacade recarregado = new HospitalFacade(arquivo);
        DadosInvalidosException erroAposRecarga = assertThrows(DadosInvalidosException.class,
                () -> recarregado.autenticar(email, SENHA_MEDICO));
        assertEquals("O médico está inativo.", erroAposRecarga.getMessage());

        Medico carregado = recarregado.buscarMedicoPorCpf(medico.getCpf());
        recarregado.ativarMedico(carregado);
        assertSame(carregado, recarregado.autenticar(email, SENHA_MEDICO));
    }

    @Test
    void validaSenhaAntesDeInformarQueOMedicoEstaInativo() {
        hospital.desativarMedico(medico);

        DadosInvalidosException erro = assertThrows(DadosInvalidosException.class,
                () -> hospital.autenticar(medico.getEnderecoEmail(), "senha-incorreta"));
        assertEquals("Senha incorreta.", erro.getMessage());
    }

    private void verificaEmailAusente(String email) {
        DadosInvalidosException erro = assertThrows(DadosInvalidosException.class,
                () -> hospital.autenticar(email, SENHA_PACIENTE));
        assertEquals("O email deve ser informado.", erro.getMessage());
    }
}
