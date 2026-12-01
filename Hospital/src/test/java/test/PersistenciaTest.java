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
import java.util.List;

import com.google.gson.JsonParseException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ufjf.dcc025.hospital.domain.value.Cpf;
import ufjf.dcc025.hospital.domain.value.Email;
import ufjf.dcc025.hospital.infrastructure.persistence.HospitalData;
import ufjf.dcc025.hospital.infrastructure.persistence.Persistencia;

import static org.junit.jupiter.api.Assertions.*;

class PersistenciaTest {

    @TempDir
    Path pasta;
    private Path arquivo;

    @BeforeEach
    void preparar() {
        limparCadastros();
        arquivo = pasta.resolve("hospital.json");
    }

    @AfterEach
    void limparCadastros() {
        Cpf.limparCpfCadastrados();
        Email.limparEmailsCadastrados();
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
        originais.getEmailsCadastrados().add("teste@hospital.com");
        Persistencia.salvar(originais, arquivo);

        HospitalData carregados = Persistencia.carregar(arquivo);

        assertEquals(List.of("teste@hospital.com"), carregados.getEmailsCadastrados());
        assertTrue(carregados.getMedicos().isEmpty());
        assertTrue(carregados.getPacientes().isEmpty());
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
    void preservaArquivoComEmailsCadastradosNulos() throws IOException {
        assertRejeitaEPreserva("{\"emailsCadastrados\":null}");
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

    private void assertRejeitaEPreserva(String conteudo) throws IOException {
        Files.writeString(arquivo, conteudo);
        byte[] original = Files.readAllBytes(arquivo);

        assertThrows(JsonParseException.class, () -> Persistencia.carregar(arquivo));

        assertArrayEquals(original, Files.readAllBytes(arquivo));
    }
}
