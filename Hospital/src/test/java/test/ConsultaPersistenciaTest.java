package test;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ufjf.dcc025.hospital.application.facade.HospitalFacade;
import ufjf.dcc025.hospital.domain.consulta.Consulta;
import ufjf.dcc025.hospital.domain.consulta.StatusConsulta;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.domain.usuario.Paciente;
import ufjf.dcc025.hospital.infrastructure.persistence.HospitalData;
import ufjf.dcc025.hospital.infrastructure.persistence.Persistencia;

import static org.junit.jupiter.api.Assertions.*;

class ConsultaPersistenciaTest extends CenarioConsulta {

    @TempDir
    Path pasta;
    private Path arquivo;
    private HospitalFacade hospital;

    @BeforeEach
    void salvarCenario() {
        arquivo = pasta.resolve("hospital.json");
        HospitalData dados = new HospitalData();
        dados.getMedicos().add(medico);
        dados.getPacientes().addAll(List.of(paciente, outroPaciente));
        Persistencia.salvar(dados, arquivo);
        hospital = new HospitalFacade(arquivo);
        medico = hospital.buscarMedicoPorCpf(medico.getCpf());
        paciente = hospital.buscarPacientePorCpf(paciente.getCpf());
        outroPaciente = hospital.buscarPacientePorCpf(outroPaciente.getCpf());
        consulta = consultaDaAgenda(medico);
    }

    @Test
    void agendamentoPelaFacadeNaoEntraNoHistorico() throws IOException {
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);

        assertSame(consulta, hospital.getConsultas().get(0));
        assertTrue(paciente.getHistorico().getConsultas().isEmpty());
        assertTrue(consultasNoHistorico(lerJson()).isEmpty());
    }

    @Test
    void cancelamentoLiberaAgendaERemoveConsultaDaListaPersistida() throws IOException {
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);

        hospital.cancelarAgendamento(consulta);

        assertSame(consulta, consultaDaAgenda(medico));
        assertTrue(consulta.isDisponivel());
        assertNull(consulta.getPaciente());
        assertTrue(hospital.getConsultasGerais().contains(consulta));
        assertTrue(hospital.getConsultas().isEmpty());
        JsonObject json = lerJson();
        assertTrue(json.getAsJsonArray("consultas").isEmpty());
        assertFalse(consultaDaAgenda(json).has("pacienteCpf"));
        assertNull(consultaDaAgenda(Persistencia.carregar(arquivo).getMedicos().get(0)).getPaciente());
        assertTrue(new HospitalFacade(arquivo).getConsultas().isEmpty());
    }

    @Test
    void carregamentoIgnoraCpfResidualEmHorarioDisponivel() throws IOException {
        JsonObject json = lerJson();
        consultaDaAgenda(json).addProperty("pacienteCpf", paciente.getCpf());
        Files.writeString(arquivo, json.toString());

        HospitalData dados = Persistencia.carregar(arquivo);
        Consulta carregada = consultaDaAgenda(dados.getMedicos().get(0));
        Persistencia.salvar(dados, arquivo);

        assertTrue(carregada.isDisponivel());
        assertNull(carregada.getPaciente());
        assertFalse(consultaDaAgenda(lerJson()).has("pacienteCpf"));
    }

    @Test
    void cancelaConsultaCarregadaEReagendaParaOutroPaciente() throws IOException {
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        JsonObject json = lerJson();
        // Simula uma entrada criada pela regra anterior, no histórico do dono do agendamento.
        consultasNoHistorico(json).add(consultaDaAgenda(json).deepCopy());
        Files.writeString(arquivo, json.toString());
        HospitalFacade recarregado = new HospitalFacade(arquivo);
        Medico medicoCarregado = recarregado.buscarMedicoPorCpf(medico.getCpf());
        Paciente anterior = recarregado.buscarPacientePorCpf(paciente.getCpf());
        Paciente novo = recarregado.buscarPacientePorCpf(outroPaciente.getCpf());
        Consulta carregada = recarregado.getConsultas().get(0);

        assertSame(consultaDaAgenda(medicoCarregado), carregada);
        recarregado.cancelarAgendamento(carregada);
        assertTrue(recarregado.getConsultas().isEmpty());
        assertTrue(consultasNoHistorico(lerJson()).isEmpty());
        recarregado.agendarConsultaNaAgenda(novo, medicoCarregado, carregada);
        carregada.marcarInicioConsulta();
        carregada.marcarConcluida();

        assertSame(novo, carregada.getPaciente());
        assertTrue(anterior.getHistorico().getConsultas().isEmpty());
        assertEquals(List.of(carregada), novo.getHistorico().getConsultas());
    }

    @Test
    void historicoLegadoOcultaAgendamentoSemApagarORegistroNaCarga() throws IOException {
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        JsonObject json = lerJson();
        consultasNoHistorico(json).add(consultaDaAgenda(json).deepCopy());
        Files.writeString(arquivo, json.toString());

        HospitalData dados = Persistencia.carregar(arquivo);
        Persistencia.salvar(dados, arquivo);

        assertTrue(dados.getPacientes().get(0).getHistorico().getConsultas().isEmpty());
        assertEquals(json, lerJson());
    }

    @Test
    void concluiConsultaCarregadaEPreservaHistoricoSemDuplicar() throws IOException {
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        consulta.marcarInicioConsulta();
        hospital.salvarAlteracoes();
        HospitalData dados = Persistencia.carregar(arquivo);
        Consulta carregada = consultaDaAgenda(dados.getMedicos().get(0));

        carregada.marcarConcluida();

        assertSame(carregada, dados.getConsultas().get(0));
        assertEquals(StatusConsulta.REALIZADA, dados.getConsultas().get(0).getStatus());
        assertEquals(List.of(carregada), dados.getPacientes().get(0).getHistorico().getConsultas());

        Persistencia.salvar(dados, arquivo);
        HospitalData concluido = Persistencia.carregar(arquivo);
        Consulta geral = concluido.getConsultas().get(0);
        Paciente dono = concluido.getPacientes().get(0);
        List<Consulta> historico = dono.getHistorico().getConsultas();

        assertEquals(1, historico.size());
        assertTrue(historico.get(0).isRealizada());
        assertSame(dono, historico.get(0).getPaciente());
        // A outra carga fornece uma instância distinta do mesmo atendimento.
        Consulta outraInstancia = Persistencia.carregar(arquivo).getConsultas().get(0);
        assertNotSame(geral, outraInstancia);
        dono.getHistorico().adicionaConsulta(outraInstancia);
        assertEquals(1, dono.getHistorico().getConsultas().size());
        Persistencia.salvar(concluido, arquivo);
        assertEquals(1, consultasNoHistorico(lerJson()).size());
    }

    private JsonObject lerJson() throws IOException {
        return JsonParser.parseString(Files.readString(arquivo)).getAsJsonObject();
    }

    private JsonArray consultasNoHistorico(JsonObject json) {
        return json.getAsJsonArray("pacientes").get(0).getAsJsonObject()
                .getAsJsonObject("historico").getAsJsonArray("consultas");
    }

    private JsonObject consultaDaAgenda(JsonObject json) {
        return json.getAsJsonArray("medicos").get(0).getAsJsonObject()
                .getAsJsonObject("agenda").getAsJsonArray("consultas").get(0).getAsJsonObject();
    }

    private Consulta consultaDaAgenda(Medico profissional) {
        return profissional.getAgenda().getConsultas().get(0);
    }
}
