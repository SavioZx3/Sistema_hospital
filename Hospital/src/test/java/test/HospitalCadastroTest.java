package test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ufjf.dcc025.hospital.application.facade.HospitalFacade;
import ufjf.dcc025.hospital.domain.usuario.Especialidade;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.domain.usuario.Paciente;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;
import ufjf.dcc025.hospital.exception.UsuarioNaoEncontradoException;

import static org.junit.jupiter.api.Assertions.*;

class HospitalCadastroTest {

    @TempDir
    Path pasta;
    private Path arquivo;
    private HospitalFacade hospital;

    @BeforeEach
    void preparar() {
        arquivo = pasta.resolve("hospital.json");
        hospital = new HospitalFacade(arquivo);
    }

    @Test
    void cadastraPacienteEMedicoEPreservaOsCadastrosAoRecarregar() {
        Paciente paciente = paciente("12345678900", "novo-paciente@example.com");
        Medico medico = medico("12345678901", "novo-medico@example.com");

        hospital.cadastrarPaciente(paciente);
        hospital.cadastrarMedico(medico);

        assertSame(paciente, hospital.buscarPacientePorCpf(paciente.getCpf()));
        assertSame(medico, hospital.buscarMedicoPorCpf(medico.getCpf()));

        HospitalFacade recarregado = new HospitalFacade(arquivo);
        assertEquals(paciente.getEmail(), recarregado.buscarPacientePorCpf(paciente.getCpf()).getEmail());
        assertEquals(paciente.getCpf(), recarregado.autenticar(paciente.getEnderecoEmail(), "1234").getCpf());
        assertEquals(medico.getEmail(), recarregado.buscarMedicoPorCpf(medico.getCpf()).getEmail());
        assertThrows(DadosInvalidosException.class,
                () -> recarregado.cadastrarMedico(medico("123.456.789-00", "outro@example.com")));
        assertThrows(DadosInvalidosException.class,
                () -> recarregado.cadastrarPaciente(paciente("12345678902", "NOVO-MEDICO@EXAMPLE.COM")));
    }

    @Test
    void rejeitaCpfDuplicadoComOutraMascaraEntreTiposDeUsuario() {
        hospital.cadastrarPaciente(paciente("12345678900", "novo@example.com"));

        assertThrows(DadosInvalidosException.class,
                () -> hospital.cadastrarMedico(medico("123.456.789-00", "medico@example.com")));
        assertEquals(1, hospital.listarMedicos().size());
        assertEquals(2, hospital.listarPacientes().size());
    }

    @Test
    void rejeitaEmailDuplicadoComOutraCapitalizacaoEPermiteNovaTentativa() throws IOException {
        byte[] original = Files.readAllBytes(arquivo);
        Paciente novo = paciente("12345678900", "MED@HOSPITAL.COM");

        assertThrows(DadosInvalidosException.class, () -> hospital.cadastrarPaciente(novo));
        assertEquals(1, hospital.listarPacientes().size());
        assertEquals(1, hospital.listarMedicos().size());
        assertArrayEquals(original, Files.readAllBytes(arquivo));

        novo.setEmail("disponivel@example.com");
        hospital.cadastrarPaciente(novo);
        assertSame(novo, hospital.buscarPacientePorCpf(novo.getCpf()));
    }

    @Test
    void rejeitaCpfOuEmailDaRecepcionistaEPermiteReutilizarDadosDisponiveis() {
        assertThrows(DadosInvalidosException.class,
                () -> hospital.cadastrarPaciente(paciente("222.222.222-22", "livre@example.com")));
        assertThrows(DadosInvalidosException.class,
                () -> hospital.cadastrarMedico(medico("12345678900", "RECEP@HOSPITAL.COM")));

        hospital.cadastrarMedico(medico("12345678900", "livre@example.com"));
        assertEquals(2, hospital.listarMedicos().size());
        assertEquals(1, hospital.listarPacientes().size());
    }

    @Test
    void falhaNaConstrucaoNaoReservaCpfOuEmail() {
        assertThrows(DadosInvalidosException.class, () -> new Paciente(
                "Paciente", "12345678900", "livre@example.com", "1", "32988880000",
                "Cidade", "Bairro", "Rua", "27"));

        hospital.cadastrarPaciente(paciente("12345678900", "livre@example.com"));
        assertEquals(2, hospital.listarPacientes().size());
    }

    @Test
    void permiteMesmoCadastroEmHospitaisComArquivosDistintos() {
        HospitalFacade outro = new HospitalFacade(pasta.resolve("outro.json"));

        hospital.cadastrarPaciente(paciente("12345678900", "novo@example.com"));
        outro.cadastrarPaciente(paciente("12345678900", "novo@example.com"));

        assertEquals(2, hospital.listarPacientes().size());
        assertEquals(2, outro.listarPacientes().size());
    }

    @Test
    void alteraEmailPersisteAutenticaELiberaEnderecoAnterior() {
        Paciente paciente = hospital.listarPacientes().get(0);

        hospital.alterarEmail(paciente, "  NOVO@EXAMPLE.COM  ");

        assertEquals("novo@example.com", paciente.getEnderecoEmail());
        assertSame(paciente, hospital.autenticar("novo@example.com", "1234"));
        assertThrows(UsuarioNaoEncontradoException.class,
                () -> hospital.autenticar("pac@hospital.com", "1234"));
        HospitalFacade recarregado = new HospitalFacade(arquivo);
        assertEquals(paciente.getCpf(), recarregado.autenticar("novo@example.com", "1234").getCpf());
        hospital.cadastrarMedico(medico("12345678900", "pac@hospital.com"));
        assertEquals(2, hospital.listarMedicos().size());
    }

    @Test
    void permiteManterProprioEmailInclusiveComCapitalizacaoDiferente() {
        Paciente paciente = hospital.listarPacientes().get(0);
        hospital.alterarEmail(paciente, "pac@hospital.com");
        hospital.alterarEmail(paciente, "PAC@HOSPITAL.COM");
        assertEquals("pac@hospital.com", paciente.getEnderecoEmail());
    }

    @Test
    void preservaEmailEArquivoQuandoNovoEnderecoEInvalidoOuDuplicado() throws IOException {
        Paciente paciente = hospital.listarPacientes().get(0);
        byte[] original = Files.readAllBytes(arquivo);

        assertThrows(DadosInvalidosException.class, () -> hospital.alterarEmail(paciente, "invalido"));
        assertThrows(DadosInvalidosException.class, () -> hospital.alterarEmail(paciente, "med@hospital.com"));
        assertThrows(DadosInvalidosException.class, () -> hospital.alterarEmail(paciente, "RECEP@HOSPITAL.COM"));
        assertEquals("pac@hospital.com", paciente.getEnderecoEmail());
        assertArrayEquals(original, Files.readAllBytes(arquivo));
    }

    @Test
    void rejeitaAlteracaoEmPacienteNaoGerenciadoMesmoComMesmoCpf() {
        Paciente externo = paciente("11111111111", "pac@hospital.com");
        assertThrows(DadosInvalidosException.class, () -> hospital.alterarEmail(externo, "novo@example.com"));
        assertEquals("pac@hospital.com", externo.getEnderecoEmail());
    }

    @Test
    void rejeitaEdicaoComEmailDuplicadoSemAlterarEnderecoOuSenha() throws IOException {
        Paciente paciente = hospital.listarPacientes().get(0);
        var enderecoOriginal = paciente.getEndereco();
        byte[] original = Files.readAllBytes(arquivo);

        assertThrows(DadosInvalidosException.class, () -> hospital.atualizarDadosPaciente(
                paciente, "recep@hospital.com", "Rua Nova", "54", "Bairro", "Cidade", "4321"));

        assertSame(enderecoOriginal, paciente.getEndereco());
        assertTrue(paciente.validarSenha("1234"));
        assertEquals("pac@hospital.com", paciente.getEnderecoEmail());
        assertArrayEquals(original, Files.readAllBytes(arquivo));
    }

    @Test
    void persisteEdicaoConjuntaDeEmailEnderecoESenha() {
        Paciente paciente = hospital.listarPacientes().get(0);

        hospital.atualizarDadosPaciente(paciente, "NOVO@EXAMPLE.COM",
                "Rua Nova", "54", "Bairro", "Cidade", "4321");

        HospitalFacade recarregado = new HospitalFacade(arquivo);
        Paciente atualizado = (Paciente) recarregado.autenticar("novo@example.com", "4321");
        assertEquals("Rua Nova", atualizado.getEndereco().getRua());
        assertEquals("54", atualizado.getEndereco().getNumero());
        assertEquals("Bairro", atualizado.getEndereco().getBairro());
        assertEquals("Cidade", atualizado.getEndereco().getCidade());
    }

    @Test
    void rejeitaEdicaoComEnderecoInvalidoSemAlterarDados() throws IOException {
        Paciente paciente = hospital.listarPacientes().get(0);
        var enderecoOriginal = paciente.getEndereco();
        byte[] original = Files.readAllBytes(arquivo);

        assertThrows(DadosInvalidosException.class, () -> hospital.atualizarDadosPaciente(
                paciente, "novo@example.com", "Rua Nova", "54", "Bairro", "", "4321"));

        assertSame(enderecoOriginal, paciente.getEndereco());
        assertEquals("pac@hospital.com", paciente.getEnderecoEmail());
        assertTrue(paciente.validarSenha("1234"));
        assertThrows(DadosInvalidosException.class,
                () -> hospital.autenticar("pac@hospital.com", "4321"));
        assertArrayEquals(original, Files.readAllBytes(arquivo));
    }

    @Test
    void rejeitaEdicaoComSenhaInvalidaSemAlterarDados() throws IOException {
        verificaRejeicaoDeNovaSenha("123");
    }

    @Test
    void rejeitaEdicaoComSenhaSoComEspacosSemAlterarDados() throws IOException {
        verificaRejeicaoDeNovaSenha("   ");
    }

    private void verificaRejeicaoDeNovaSenha(String novaSenha) throws IOException {
        Paciente paciente = hospital.listarPacientes().get(0);
        var enderecoOriginal = paciente.getEndereco();
        byte[] original = Files.readAllBytes(arquivo);

        assertThrows(DadosInvalidosException.class, () -> hospital.atualizarDadosPaciente(
                paciente, "novo@example.com", "Rua Nova", "54", "Bairro", "Cidade", novaSenha));

        assertSame(enderecoOriginal, paciente.getEndereco());
        assertEquals("pac@hospital.com", paciente.getEnderecoEmail());
        assertTrue(paciente.validarSenha("1234"));
        assertArrayEquals(original, Files.readAllBytes(arquivo));
    }

    @Test
    void persisteEdicaoDeEmailEEnderecoPreservandoSenha() {
        verificaEdicaoPreservandoSenha(hospital.listarPacientes().get(0), "");
    }

    @Test
    void persisteEdicaoComNovaSenhaNulaPreservandoSenhaAnterior() {
        Paciente paciente = paciente("12345678900", "paciente@example.com");
        hospital.cadastrarPaciente(paciente);

        verificaEdicaoPreservandoSenha(paciente, null);
    }

    private void verificaEdicaoPreservandoSenha(Paciente paciente, String novaSenha) {
        hospital.atualizarDadosPaciente(paciente, "  NOVO@EXAMPLE.COM  ",
                "Rua Nova", "54", "Bairro Novo", "Cidade Nova", novaSenha);

        assertEquals("novo@example.com", paciente.getEnderecoEmail());
        assertEquals("Rua Nova", paciente.getEndereco().getRua());
        assertEquals("54", paciente.getEndereco().getNumero());
        assertEquals("Bairro Novo", paciente.getEndereco().getBairro());
        assertEquals("Cidade Nova", paciente.getEndereco().getCidade());
        assertTrue(paciente.validarSenha("1234"));

        HospitalFacade recarregado = new HospitalFacade(arquivo);
        Paciente atualizado = (Paciente) recarregado.autenticar("novo@example.com", "1234");
        assertEquals(paciente.getCpf(), atualizado.getCpf());
        assertEquals("novo@example.com", atualizado.getEnderecoEmail());
        assertEquals("Rua Nova", atualizado.getEndereco().getRua());
        assertEquals("54", atualizado.getEndereco().getNumero());
        assertEquals("Bairro Novo", atualizado.getEndereco().getBairro());
        assertEquals("Cidade Nova", atualizado.getEndereco().getCidade());
    }

    private Paciente paciente(String cpf, String email) {
        return new Paciente("Paciente", cpf, email, "1234", "32988880000",
                "Cidade", "Bairro", "Rua", "27");
    }

    private Medico medico(String cpf, String email) {
        return new Medico("Médico", cpf, email, "1234", Especialidade.CLINICA_GERAL);
    }
}
