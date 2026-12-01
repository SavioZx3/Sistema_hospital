/*
        Mateus Gomes da Silva Matrícula: 202465565C 
        Marcos José De Oliveira Júnior Matrícula: 202135011 
        Sávio Machado Lima Matrícula: 202435014
 */
package test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ufjf.dcc025.hospital.domain.usuario.Paciente;
import ufjf.dcc025.hospital.infrastructure.persistence.HospitalData;
import ufjf.dcc025.hospital.infrastructure.persistence.Persistencia;

import static org.junit.jupiter.api.Assertions.*;

class PersistenciaTest {

    @TempDir
    Path pasta;
    private Path arquivo;

    @BeforeEach
    void preparar() {
        arquivo = pasta.resolve("hospital.json");
    }

    @Test
    void criaArquivoInexistenteComDadosPadrao() {
        HospitalData dados = Persistencia.carregar(arquivo);

        assertTrue(Files.isRegularFile(arquivo));
        assertEquals("Adm Médico", dados.getMedicos().get(0).getNome());
        assertEquals("Adm Paciente", dados.getPacientes().get(0).getNome());
        assertEquals("Adm Recepcionista", dados.getRecepcionistas().get(0).getNome());
        assertEquals(dados.getMedicos().get(0).getCpf(),
                Persistencia.carregar(arquivo).getMedicos().get(0).getCpf());
    }

    @Test
    void carregaDadosValidosGravados() {
        HospitalData originais = new HospitalData();
        originais.getPacientes().add(new Paciente("Teste", "12345678900", "teste@hospital.com",
                "1234", "32988880000", "Cidade", "Bairro", "Rua", "27"));
        Persistencia.salvar(originais, arquivo);

        HospitalData carregados = Persistencia.carregar(arquivo);

        assertEquals(1, carregados.getPacientes().size());
        assertEquals("teste@hospital.com", carregados.getPacientes().get(0).getEnderecoEmail());
        assertEquals("12345678900", carregados.getPacientes().get(0).getCpf());
        assertTrue(carregados.getMedicos().isEmpty());
        assertTrue(carregados.getRecepcionistas().isEmpty());
        assertTrue(carregados.getConsultas().isEmpty());
    }

    @Test
    void preservaArquivoVazio() throws IOException {
        assertRejeitaEPreserva("");
    }

    @Test
    void preservaArquivoComEspacos() throws IOException {
        assertRejeitaEPreserva("   \t\n");
    }

    @Test
    void preservaArquivoComJsonNulo() throws IOException {
        assertRejeitaEPreserva("null");
    }

    @Test
    void preservaArquivoComJsonTruncado() throws IOException {
        assertRejeitaEPreserva("{\"medicos\": [");
    }

    @Test
    void preservaArquivoComChaveSemAspas() throws IOException {
        assertRejeitaEPreserva("{medicos: []}");
    }

    @Test
    void preservaArquivoComMedicosNulos() throws IOException {
        assertRejeitaEPreserva("{\"medicos\":null}");
    }

    @Test
    void preservaArquivoComPacientesNulos() throws IOException {
        assertRejeitaEPreserva("{\"pacientes\":null}");
    }

    @Test
    void preservaArquivoComRecepcionistasNulos() throws IOException {
        assertRejeitaEPreserva("{\"recepcionistas\":null}");
    }

    @Test
    void preservaArquivoComConsultasNulas() throws IOException {
        assertRejeitaEPreserva("{\"consultas\":null}");
    }

    @Test
    void carregaArquivoComCampoLegadoDeEmails() throws IOException {
        JsonObject dados = lerDadosPadrao();
        dados.add("emailsCadastrados", JsonParser.parseString("[\"antigo@example.com\"]"));
        Files.writeString(arquivo, dados.toString());

        assertEquals("pac@hospital.com", Persistencia.carregar(arquivo).getPacientes().get(0).getEnderecoEmail());
        assertEquals(dados.toString(), Files.readString(arquivo));
    }

    @Test
    void criaDadosPadraoEmArquivosIndependentes() {
        HospitalData primeiro = Persistencia.carregar(arquivo);
        HospitalData segundo = Persistencia.carregar(pasta.resolve("outro.json"));

        assertEquals(primeiro.getMedicos().get(0).getCpf(), segundo.getMedicos().get(0).getCpf());
        assertEquals(primeiro.getPacientes().get(0).getEmail(), segundo.getPacientes().get(0).getEmail());
        assertEquals(primeiro.getRecepcionistas().get(0).getCpf(), segundo.getRecepcionistas().get(0).getCpf());
    }

    @Test
    void normalizaValoresCarregadosSemReescreverArquivo() throws IOException {
        JsonObject dados = lerDadosPadrao();
        alterarCampoDoPaciente(dados, "cpf", "numero", " 111.111.111-11 ");
        alterarCampoDoPaciente(dados, "email", "endereco", " PAC@HOSPITAL.COM ");
        Files.writeString(arquivo, dados.toString());

        Paciente paciente = Persistencia.carregar(arquivo).getPacientes().get(0);
        assertEquals("11111111111", paciente.getCpf());
        assertEquals("pac@hospital.com", paciente.getEnderecoEmail());
        assertEquals(dados.toString(), Files.readString(arquivo));
    }

    @Test
    void rejeitaCpfDuplicadoComMascaraDiferente() throws IOException {
        JsonObject dados = lerDadosPadrao();
        alterarCampoDoPaciente(dados, "cpf", "numero", " 222.222.222-22 ");
        assertRejeitaEPreserva(dados.toString());
    }

    @Test
    void rejeitaEmailDuplicadoComCapitalizacaoDiferente() throws IOException {
        JsonObject dados = lerDadosPadrao();
        alterarCampoDoPaciente(dados, "email", "endereco", " RECEP@HOSPITAL.COM ");
        assertRejeitaEPreserva(dados.toString());
    }

    @Test
    void rejeitaCpfEstruturalmenteInvalido() throws IOException {
        JsonObject dados = lerDadosPadrao();
        alterarCampoDoPaciente(dados, "cpf", "numero", "11111111111abc");
        assertTrue(assertRejeitaEPreserva(dados.toString()).getMessage().contains("CPF cadastral inválido"));
    }

    @Test
    void rejeitaEmailInvalido() throws IOException {
        JsonObject dados = lerDadosPadrao();
        alterarCampoDoPaciente(dados, "email", "endereco", "pac@");
        assertTrue(assertRejeitaEPreserva(dados.toString()).getMessage().contains("E-mail cadastral inválido"));
    }

    @Test
    void rejeitaCpfOuEmailAusente() throws IOException {
        JsonObject dados = lerDadosPadrao();
        JsonObject paciente = dados.getAsJsonArray("pacientes").get(0).getAsJsonObject();
        for (String campo : new String[]{"cpf", "email"}) {
            JsonElement valor = paciente.remove(campo);
            assertRejeitaEPreserva(dados.toString());
            paciente.add(campo, valor);
        }
    }

    private JsonObject lerDadosPadrao() throws IOException {
        Persistencia.carregar(arquivo);
        return JsonParser.parseString(Files.readString(arquivo)).getAsJsonObject();
    }

    private void alterarCampoDoPaciente(JsonObject dados, String objeto, String campo, String valor) {
        dados.getAsJsonArray("pacientes").get(0).getAsJsonObject()
                .getAsJsonObject(objeto).addProperty(campo, valor);
    }

    @Test
    void comunicaFalhaDeLeituraAoReceberUmDiretorio() throws IOException {
        Files.createDirectory(arquivo);
        Path marcador = Files.writeString(arquivo.resolve("marcador.txt"), "preservar");

        UncheckedIOException erro = assertThrows(UncheckedIOException.class,
                () -> Persistencia.carregar(arquivo));

        assertTrue(erro.getMessage().contains("carregar"));
        assertNotNull(erro.getCause());
        assertEquals("preservar", Files.readString(marcador));
    }

    private JsonParseException assertRejeitaEPreserva(String conteudo) throws IOException {
        Files.writeString(arquivo, conteudo);
        byte[] original = Files.readAllBytes(arquivo);

        JsonParseException erro = assertThrows(JsonParseException.class, () -> Persistencia.carregar(arquivo));

        assertArrayEquals(original, Files.readAllBytes(arquivo));
        return erro;
    }
}
