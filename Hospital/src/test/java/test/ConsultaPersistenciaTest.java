package test;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ufjf.dcc025.hospital.application.facade.HospitalFacade;
import ufjf.dcc025.hospital.domain.consulta.Consulta;
import ufjf.dcc025.hospital.domain.consulta.EventoConsulta;
import ufjf.dcc025.hospital.domain.consulta.StatusConsulta;
import ufjf.dcc025.hospital.domain.notificacao.Notificacao;
import ufjf.dcc025.hospital.domain.notificacao.TipoNotificacao;
import ufjf.dcc025.hospital.domain.documento.DocumentoMedico;
import ufjf.dcc025.hospital.domain.usuario.DisponibilidadeDiaSemana;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.domain.usuario.StatusInternacao;
import ufjf.dcc025.hospital.domain.usuario.StatusVisita;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;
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
    void ignoraFlagsLegadasEPreservaNotificacoesEObserverNoHorarioGerado() throws IOException {
        hospital.configurarAgenda(medico, List.of(new DisponibilidadeDiaSemana(
                DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(16, 0), Duration.ofHours(1))));
        Consulta horario = medico.getAgenda().getConsultas().stream()
                .filter(c -> c.getDataHoraInicio().toLocalTime().equals(LocalTime.of(8, 0)))
                .findFirst().orElseThrow();
        hospital.agendarConsultaNaAgenda(paciente, medico, horario);
        hospital.cancelarAgendamento(horario);
        hospital.agendarConsultaNaAgenda(paciente, medico, horario);
        horario.registrarFalta();
        hospital.salvarAlteracoes();

        var originais = hospital.listarNotificacoes(medico.getCpf());
        assertEquals(4, originais.size());
        assertEquals(Set.of(TipoNotificacao.AGENDAMENTO, TipoNotificacao.CANCELAMENTO, TipoNotificacao.FALTA),
                originais.stream().map(Notificacao::getTipo).collect(Collectors.toSet()));
        var lida = originais.get(0).getId();
        assertTrue(hospital.marcarNotificacaoComoLida(medico.getCpf(), lida));
        JsonObject json = lerJson();
        JsonObject agenda = json.getAsJsonArray("medicos").get(0).getAsJsonObject().getAsJsonObject("agenda");
        var flags = List.of("houveAgendamento", "houveCancelamento", "houveFalta");
        for (String flag : flags) {
            assertFalse(agenda.has(flag));
            agenda.addProperty(flag, true);
        }
        for (var horarioJson : agenda.getAsJsonArray("consultas")) {
            assertFalse(horarioJson.getAsJsonObject().has("observadores"));
        }
        assertFalse(json.getAsJsonArray("consultas").get(0).getAsJsonObject().has("observadores"));
        Files.writeString(arquivo, json.toString());

        HospitalFacade carregado = new HospitalFacade(arquivo);
        Medico recarregado = carregado.buscarMedicoPorCpf(medico.getCpf());
        Consulta falta = carregado.getConsultas().get(0);
        assertSame(recarregado.getAgenda().getConsultas().stream()
                .filter(c -> c.getStatus() == StatusConsulta.FALTA).findFirst().orElseThrow(), falta);
        assertEquals(originais.stream().map(Notificacao::getId).toList(),
                carregado.listarNotificacoes(recarregado.getCpf()).stream().map(Notificacao::getId).toList());
        assertEquals(List.of(lida), carregado.listarNotificacoes(recarregado.getCpf()).stream()
                .filter(Notificacao::isLida).map(Notificacao::getId).toList());

        Consulta livre = recarregado.getAgenda().getConsultas().stream()
                .filter(c -> c.isDisponivel() && c.getDataHoraInicio().toLocalTime().equals(LocalTime.of(9, 0)))
                .findFirst().orElseThrow();
        carregado.agendarConsultaNaAgenda(carregado.buscarPacientePorCpf(paciente.getCpf()), recarregado, livre);

        assertEquals(4, carregado.contarNotificacoesNaoLidas(recarregado.getCpf()));
        var agendaGravada = lerJson().getAsJsonArray("medicos").get(0).getAsJsonObject().getAsJsonObject("agenda");
        for (String flag : flags) {
            assertFalse(agendaGravada.has(flag));
        }
    }

    @Test
    void carregamentoSemAvisosPermitePublicarNaConsultaManualPelaFacade() {
        assertTrue(hospital.listarNotificacoes(medico.getCpf()).isEmpty());
        List<EventoConsulta> eventos = new ArrayList<>();
        consulta.adicionarObservador((origem, evento) -> eventos.add(evento));

        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        assertSame(consulta, hospital.getConsultas().get(0));
        hospital.cancelarAgendamento(consulta);

        assertEquals(List.of(EventoConsulta.AGENDAMENTO, EventoConsulta.CANCELAMENTO), eventos);
        assertEquals(Set.of(TipoNotificacao.AGENDAMENTO, TipoNotificacao.CANCELAMENTO),
                hospital.listarNotificacoes(medico.getCpf()).stream()
                        .map(Notificacao::getTipo).collect(Collectors.toSet()));
    }

    @Test
    void agendamentoPelaFacadeNaoEntraNoHistorico() throws IOException {
        assertTrue(hospital.getConsultas().isEmpty());

        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);

        assertEquals(StatusConsulta.AGENDADA, consulta.getStatus());
        assertSame(paciente, consulta.getPaciente());
        assertEquals(List.of(consulta), medico.getAgenda().getConsultas());
        assertEquals(List.of(consulta), hospital.getConsultas());
        assertEquals(List.of(TipoNotificacao.AGENDAMENTO), hospital.listarNotificacoesNaoLidas(medico.getCpf())
                .stream().map(Notificacao::getTipo).toList());
        assertEquals(1, lerJson().getAsJsonArray("consultas").size());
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

    @Test
    void persisteCadaEtapaERetomaAtendimentoSemDuplicacoes() {
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        hospital.iniciarAtendimento(consulta);
        assertTrue(Persistencia.carregar(arquivo).getConsultas().get(0).isEmAndamento());

        hospital.emitirReceita(consulta);
        assertEquals(1, Persistencia.carregar(arquivo).getPacientes().get(0).getReceitas().size());

        hospital.emitirAtestado(consulta, 2);
        assertEquals(1, Persistencia.carregar(arquivo).getPacientes().get(0).getAtestados().size());

        hospital.emitirExame(consulta);
        assertEquals(1, Persistencia.carregar(arquivo).getPacientes().get(0).getExames().size());

        HospitalFacade recarregado = new HospitalFacade(arquivo);
        Medico medicoCarregado = recarregado.buscarMedicoPorCpf(medico.getCpf());
        Paciente pacienteCarregado = recarregado.buscarPacientePorCpf(paciente.getCpf());
        Consulta retomada = recarregado.getConsultas().get(0);

        assertSame(medicoCarregado, retomada.getMedico());
        assertSame(pacienteCarregado, retomada.getPaciente());
        assertTrue(retomada.isEmAndamento());
        assertTrue(pacienteCarregado.getHistorico().getConsultas().isEmpty());
        for (DocumentoMedico documento : List.of(retomada.getReceita(), retomada.getAtestado(),
                retomada.getExame(), pacienteCarregado.getReceitas().get(0),
                pacienteCarregado.getAtestados().get(0), pacienteCarregado.getExames().get(0))) {
            assertSame(medicoCarregado, documento.getMedico());
            assertSame(pacienteCarregado, documento.getPaciente());
        }

        String historicoRetomado = pacienteCarregado.getHistorico().toString();

        recarregado.iniciarAtendimento(retomada);
        assertThrows(IllegalStateException.class, () -> recarregado.emitirReceita(retomada));
        assertThrows(IllegalStateException.class, () -> recarregado.emitirAtestado(retomada, 3));
        assertThrows(IllegalStateException.class, () -> recarregado.emitirExame(retomada));
        recarregado.concluirAtendimento(retomada);

        HospitalData concluido = Persistencia.carregar(arquivo);
        Paciente dono = concluido.getPacientes().get(0);
        assertTrue(concluido.getConsultas().get(0).isRealizada());
        assertEquals(1, dono.getReceitas().size());
        assertEquals(1, dono.getAtestados().size());
        assertEquals(1, dono.getExames().size());
        assertEquals(1, dono.getHistorico().getConsultas().size());
        Consulta historica = dono.getHistorico().getConsultas().get(0);
        for (DocumentoMedico documento : List.of(historica.getReceita(), historica.getAtestado(), historica.getExame())) {
            assertSame(dono, documento.getPaciente());
            assertSame(concluido.getMedicos().get(0), documento.getMedico());
        }

        String historicoConcluido = dono.getHistorico().toString();
        String dataEmissao = historica.getExame().getDataEmissao()
                .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

        assertAll(
                () -> assertTrue(historicoRetomado.contains("--- EXAMES ---")),
                () -> assertTrue(historicoRetomado.contains("LAUDO DE EXAME")),
                () -> assertTrue(historicoConcluido.contains("--- CONSULTAS REALIZADAS ---")),
                () -> assertTrue(historicoConcluido.contains("Status: REALIZADA")),
                () -> assertTrue(historicoConcluido.contains("--- ATESTADOS ---")),
                () -> assertTrue(historicoConcluido.contains("Dias: 2")),
                () -> assertTrue(historicoConcluido.contains("--- RECEITAS ---")),
                () -> assertTrue(historicoConcluido.contains("--- EXAMES ---")),
                () -> assertTrue(historicoConcluido.contains("LAUDO DE EXAME")),
                () -> assertTrue(historicoConcluido.contains("PACIENTE: " + dono.getNome())),
                () -> assertTrue(historicoConcluido.contains("MÉDICO RESPONSAVEL: " + medicoCarregado.getNome())),
                () -> assertTrue(historicoConcluido.contains("DATA: " + dataEmissao)),
                () -> assertTrue(historicoConcluido.contains("EXAME: SANGUE")),
                () -> assertTrue(historicoConcluido.contains("HEMOGLOBINA: 14 g/dL")));
    }

    @Test
    void persisteInternacaoVisitaEAlta() {
        hospital.internar(paciente);
        assertEquals(StatusInternacao.INTERNADO, Persistencia.carregar(arquivo)
                .getPacientes().get(0).getStatusInternacao());

        hospital.alternarStatusVisita(paciente);
        assertEquals(StatusVisita.INAPTO, Persistencia.carregar(arquivo)
                .getPacientes().get(0).getStatusVisita());

        hospital.darAlta(paciente);
        Paciente carregado = Persistencia.carregar(arquivo).getPacientes().get(0);
        assertEquals(StatusInternacao.ALTA, carregado.getStatusInternacao());
        assertEquals(StatusVisita.INAPTO, carregado.getStatusVisita());
    }

    @Test
    void propagaFalhaDeGravacaoComCausa() throws IOException {
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        Files.delete(arquivo);
        Files.createDirectory(arquivo);

        UncheckedIOException erro = assertThrows(UncheckedIOException.class,
                () -> hospital.iniciarAtendimento(consulta));
        assertNotNull(erro.getCause());
        assertTrue(consulta.isEmAndamento());
    }

    @Test
    void retomaAtendimentoPersistidoSemEscreverNoArquivo() throws IOException {
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        hospital.iniciarAtendimento(consulta);

        HospitalFacade recarregado = new HospitalFacade(arquivo);
        Consulta retomada = recarregado.getConsultas().get(0);
        Path copia = Files.move(arquivo, pasta.resolve("hospital-salvo.json"));
        Files.createDirectory(arquivo);

        assertDoesNotThrow(() -> hospital.iniciarAtendimento(consulta));
        assertDoesNotThrow(() -> recarregado.iniciarAtendimento(retomada));
        assertTrue(Files.isDirectory(arquivo));
        assertTrue(Persistencia.carregar(copia).getConsultas().get(0).isEmAndamento());
    }

    @Test
    void tentaGravarNovamenteQuandoInicioAnteriorFalhou() throws IOException {
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        Path copia = Files.move(arquivo, pasta.resolve("hospital-salvo.json"));
        Files.createDirectory(arquivo);

        UncheckedIOException erro = assertThrows(UncheckedIOException.class,
                () -> hospital.iniciarAtendimento(consulta));
        assertTrue(erro.getMessage().contains("apenas em memória"));
        assertTrue(consulta.isEmAndamento());
        assertTrue(Persistencia.carregar(copia).getConsultas().get(0).isAgendada());
        assertThrows(UncheckedIOException.class, () -> hospital.iniciarAtendimento(consulta));

        Files.delete(arquivo);
        Files.move(copia, arquivo);
        hospital.iniciarAtendimento(consulta);

        assertTrue(Persistencia.carregar(arquivo).getConsultas().get(0).isEmAndamento());
    }

    @Test
    void rejeitaInicioEmEstadosInvalidos() {
        assertThrows(IllegalStateException.class, () -> hospital.iniciarAtendimento(consulta));
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        hospital.iniciarAtendimento(consulta);
        hospital.concluirAtendimento(consulta);

        assertThrows(IllegalStateException.class, () -> hospital.iniciarAtendimento(consulta));
        assertTrue(Persistencia.carregar(arquivo).getConsultas().get(0).isRealizada());
    }

    @Test
    void rejeitaEntidadesNaoGerenciadasSemAlterarDados() throws IOException {
        HospitalFacade outraInstancia = new HospitalFacade(arquivo);
        Consulta consultaExterna = consultaDaAgenda(outraInstancia.buscarMedicoPorCpf(medico.getCpf()));
        Paciente pacienteExterno = outraInstancia.buscarPacientePorCpf(paciente.getCpf());
        JsonObject antes = lerJson();

        assertThrows(DadosInvalidosException.class, () -> hospital.iniciarAtendimento(consultaExterna));
        assertThrows(DadosInvalidosException.class, () -> hospital.iniciarAtendimento(criarConsulta(12)));
        assertThrows(DadosInvalidosException.class, () -> hospital.internar(pacienteExterno));
        assertEquals(StatusInternacao.NAO_INTERNADO, pacienteExterno.getStatusInternacao());
        assertEquals(antes, lerJson());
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
