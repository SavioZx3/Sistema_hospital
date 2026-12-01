package test;
/*
        Mateus Gomes da Silva Matrícula: 202465565C 
        Marcos José De Oliveira Júnior Matrícula: 202135011 
        Sávio Machado Lima Matrícula: 202435014
 */
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;
import ufjf.dcc025.hospital.domain.usuario.Paciente;

public class UsuarioTest {
    
    private final String nomePadrao = "Ana";
    private final String cpfPadrao = "123.456.789-00";
    private final String emailPadrao = "ana@email.com";
    private final String senhaPadrao = "senha123";
    private final String telPadrao = "32 98888-0000";
    
    private final String cidadePadrao = "Juiz de Fora";
    private final String bairroPadrao = "Centro";
    private final String ruaPadrao = "Rua A";
    private final String numPadrao = "100";

    /**
     * Método auxiliar seguindo a assinatura do Paciente:
     * (nome, cpf, email, senha, telefone, cidade, bairro, rua, numero)
     */
    private Paciente criarPacientePadrao() throws DadosInvalidosException {
        return new Paciente(nomePadrao, cpfPadrao, emailPadrao, senhaPadrao, 
                           telPadrao, cidadePadrao, bairroPadrao, ruaPadrao, numPadrao);
    }

    @Test
    public void usuarioValido() throws DadosInvalidosException {
        Paciente p = criarPacientePadrao();
        
        Assertions.assertEquals(nomePadrao, p.getNome());
        Assertions.assertEquals("12345678900", p.getCpf());
        Assertions.assertEquals(emailPadrao, p.getEnderecoEmail());
        Assertions.assertEquals("PACIENTE", p.getTipo());
        
        Assertions.assertEquals(cidadePadrao, p.getEndereco().getCidade());
    }
   
    @Test
    public void testCpfLimpo() throws DadosInvalidosException {
        Paciente p = criarPacientePadrao();
        Assertions.assertEquals("12345678900", p.getCpf(), "O CPF deve conter apenas números");
    }
     
    @Test
    public void testCpfInvalido() {
        DadosInvalidosException erro = Assertions.assertThrows(DadosInvalidosException.class,
                () -> new Paciente(nomePadrao, "123.456", emailPadrao, senhaPadrao,
                        telPadrao, cidadePadrao, bairroPadrao, ruaPadrao, numPadrao));

        Assertions.assertTrue(erro.getMessage().contains("11 dígitos"));
    }

    @Test
    public void testSetNomeVazio() throws DadosInvalidosException {
        Paciente p = criarPacientePadrao();

        DadosInvalidosException erro = Assertions.assertThrows(DadosInvalidosException.class,
                () -> p.setNome("  "));

        Assertions.assertTrue(erro.getMessage().toLowerCase().contains("não informado")
                || erro.getMessage().toLowerCase().contains("inválido"));
        Assertions.assertEquals(nomePadrao, p.getNome());
    }

    @Test
    public void testValidarSenhaCorreta() throws DadosInvalidosException {
        Paciente p = criarPacientePadrao();
        Assertions.assertTrue(p.validarSenha(senhaPadrao));
        Assertions.assertFalse(p.validarSenha("senha Errada"));
    }

    @Test
    public void testEmailInvalido() {
        DadosInvalidosException erro = Assertions.assertThrows(DadosInvalidosException.class,
                () -> new Paciente(nomePadrao, cpfPadrao, "emailInvalido", senhaPadrao,
                        telPadrao, cidadePadrao, bairroPadrao, ruaPadrao, numPadrao));

        Assertions.assertTrue(erro.getMessage().toLowerCase().contains("e-mail")
                || erro.getMessage().toLowerCase().contains("formato"));
    }

    @Test
    public void testSetEmailVazio() throws DadosInvalidosException {
        Paciente p = criarPacientePadrao();

        DadosInvalidosException erro = Assertions.assertThrows(DadosInvalidosException.class,
                () -> p.setEmail(" "));

        Assertions.assertTrue(erro.getMessage().toLowerCase().contains("e-mail"));
        Assertions.assertEquals(emailPadrao, p.getEnderecoEmail());
    }

    @Test
    public void preservaSenhaAposTentativaDeAlteracaoInvalida() {
        Paciente p = criarPacientePadrao();

        Assertions.assertThrows(DadosInvalidosException.class, () -> p.setSenha("abc"));

        Assertions.assertTrue(p.validarSenha(senhaPadrao));
    }
}
