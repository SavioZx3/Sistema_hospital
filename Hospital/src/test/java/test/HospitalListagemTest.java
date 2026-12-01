package test;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ufjf.dcc025.hospital.application.facade.HospitalFacade;
import ufjf.dcc025.hospital.domain.usuario.Especialidade;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.domain.usuario.Paciente;
import ufjf.dcc025.hospital.exception.UsuarioNaoEncontradoException;

import static org.junit.jupiter.api.Assertions.*;

class HospitalListagemTest {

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
    void listarMedicosRetornaCopia() {
        List<Medico> medicos = hospital.listarMedicos();
        Medico cadastrado = medicos.get(0);

        medicos.clear();

        assertTrue(medicos.isEmpty());
        assertEquals(List.of(cadastrado), hospital.listarMedicos());
    }

    @Test
    void listarPacientesRetornaCopia() {
        List<Paciente> pacientes = hospital.listarPacientes();
        Paciente cadastrado = pacientes.get(0);

        pacientes.clear();

        assertTrue(pacientes.isEmpty());
        assertEquals(List.of(cadastrado), hospital.listarPacientes());
    }

    @Test
    void adicionarMedicoNaListaNaoEfetuaCadastro() {
        Medico medico = novoMedico();
        List<Medico> medicos = hospital.listarMedicos();

        medicos.add(medico);

        assertAll(
                () -> assertTrue(medicos.contains(medico)),
                () -> assertFalse(hospital.listarMedicos().contains(medico)),
                () -> assertThrows(UsuarioNaoEncontradoException.class,
                        () -> hospital.buscarMedicoPorCpf(medico.getCpf())));
    }

    @Test
    void adicionarPacienteNaListaNaoEfetuaCadastro() {
        Paciente paciente = novoPaciente();
        List<Paciente> pacientes = hospital.listarPacientes();

        pacientes.add(paciente);

        assertAll(
                () -> assertTrue(pacientes.contains(paciente)),
                () -> assertFalse(hospital.listarPacientes().contains(paciente)),
                () -> assertThrows(UsuarioNaoEncontradoException.class,
                        () -> hospital.buscarPacientePorCpf(paciente.getCpf())));
    }

    @Test
    void medicoCadastradoApareceNaListagem() {
        Medico medico = novoMedico();

        hospital.cadastrarMedico(medico);
        HospitalFacade recarregado = new HospitalFacade(arquivo);

        assertTrue(hospital.listarMedicos().stream().anyMatch(cadastrado -> cadastrado == medico));
        assertEquals(medico.getEmail(), recarregado.buscarMedicoPorCpf(medico.getCpf()).getEmail());
        assertTrue(recarregado.listarMedicos().stream()
                .anyMatch(cadastrado -> cadastrado.getCpf().equals(medico.getCpf())));
    }

    @Test
    void pacienteCadastradoApareceNaListagem() {
        Paciente paciente = novoPaciente();

        hospital.cadastrarPaciente(paciente);
        HospitalFacade recarregado = new HospitalFacade(arquivo);

        assertTrue(hospital.listarPacientes().stream().anyMatch(cadastrado -> cadastrado == paciente));
        assertEquals(paciente.getEmail(), recarregado.buscarPacientePorCpf(paciente.getCpf()).getEmail());
        assertTrue(recarregado.listarPacientes().stream()
                .anyMatch(cadastrado -> cadastrado.getCpf().equals(paciente.getCpf())));
    }

    private Medico novoMedico() {
        return new Medico("Médico", "12345678901", "listagem-medico@example.com",
                "1234", Especialidade.CLINICA_GERAL);
    }

    private Paciente novoPaciente() {
        return new Paciente("Paciente", "12345678900", "listagem-paciente@example.com",
                "1234", "32988880000", "Cidade", "Bairro", "Rua", "27");
    }
}
