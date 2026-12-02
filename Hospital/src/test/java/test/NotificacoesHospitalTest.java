package test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ufjf.dcc025.hospital.application.facade.HospitalFacade;
import ufjf.dcc025.hospital.domain.consulta.Consulta;
import ufjf.dcc025.hospital.domain.consulta.ConsultaObserver;
import ufjf.dcc025.hospital.domain.consulta.EventoConsulta;
import ufjf.dcc025.hospital.domain.notificacao.Notificacao;
import ufjf.dcc025.hospital.domain.notificacao.TipoNotificacao;
import ufjf.dcc025.hospital.domain.usuario.DisponibilidadeDiaSemana;
import ufjf.dcc025.hospital.domain.usuario.Especialidade;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;
import ufjf.dcc025.hospital.infrastructure.persistence.HospitalData;
import ufjf.dcc025.hospital.infrastructure.persistence.Persistencia;

import static org.junit.jupiter.api.Assertions.*;

class NotificacoesHospitalTest extends CenarioConsulta {

    @TempDir
    Path pasta;

    private Path arquivo;
    private HospitalFacade hospital;

    @BeforeEach
    void iniciarHospital() {
        arquivo = pasta.resolve("hospital.json");
        HospitalData dados = new HospitalData();
        dados.getMedicos().add(medico);
        dados.getPacientes().add(paciente);
        Persistencia.salvar(dados, arquivo);
        hospital = new HospitalFacade(arquivo);
        medico = hospital.buscarMedicoPorCpf(medico.getCpf());
        paciente = hospital.buscarPacientePorCpf(paciente.getCpf());
        consulta = medico.getAgenda().getConsultas().get(0);
    }

    @Test
    void geraNotificacoesIndividuaisInclusiveParaEventosDoMesmoTipo() {
        Consulta nova = criarConsulta(11);
        medico.getAgenda().adicionarConsultaManual(nova);
        assertEquals(0, hospital.contarNotificacoesNaoLidas(medico.getCpf()));

        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        nova.agendar(paciente);

        List<Notificacao> agendamentos = hospital.listarNotificacoesNaoLidas(medico.getCpf());
        assertEquals(2, agendamentos.size());
        assertEquals(2, agendamentos.stream().map(Notificacao::getId).distinct().count());
        assertTrue(agendamentos.stream().allMatch(n -> n.getTipo() == TipoNotificacao.AGENDAMENTO));
        assertEquals(2, hospital.contarNotificacoesNaoLidas(medico.getCpf()));

        hospital.cancelarAgendamento(consulta);
        assertNull(consulta.getPaciente());
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        hospital.registrarFalta(consulta);

        List<Notificacao> historico = hospital.listarNotificacoes(medico.getCpf());
        assertEquals(5, historico.size());
        assertTrue(historico.containsAll(agendamentos));
        assertEquals(5, historico.stream().map(Notificacao::getId).distinct().count());
        String horario = consulta.getDataHoraInicio().format(DateTimeFormatter.ofPattern("dd/MM/uuuu 'às' HH:mm"));
        assertEquals(List.of("A consulta de " + horario + " foi cancelada."),
                mensagens(historico, TipoNotificacao.CANCELAMENTO));
        assertEquals(List.of("Foi registrada uma falta na consulta de " + horario + "."),
                mensagens(historico, TipoNotificacao.FALTA));
        for (Notificacao aviso : historico) {
            assertEquals(medico.getCpf(), aviso.getCpfDestinatario());
            assertFalse(aviso.getMensagem().contains(paciente.getNome()));
            assertFalse(aviso.getMensagem().contains(paciente.getCpf()));
        }
        assertThrows(IllegalStateException.class, () -> hospital.registrarFalta(consulta));
        assertEquals(5, hospital.listarNotificacoes(medico.getCpf()).size());

        nova.registrarFalta();
        hospital.salvarAlteracoes();
        HospitalFacade recarregado = new HospitalFacade(arquivo);
        assertEquals(2, recarregado.listarNotificacoes(medico.getCpf()).stream()
                .filter(n -> n.getTipo() == TipoNotificacao.FALTA).count());
    }

    @Test
    void carregaLegadoEPreservaNotificacaoComTodosOsCamposELeitura() throws IOException {
        JsonObject legado = lerJson();
        legado.remove("notificacoes");
        Files.writeString(arquivo, legado.toString());
        hospital = new HospitalFacade(arquivo);
        medico = hospital.buscarMedicoPorCpf(medico.getCpf());
        paciente = hospital.buscarPacientePorCpf(paciente.getCpf());
        consulta = medico.getAgenda().getConsultas().get(0);

        assertTrue(hospital.listarNotificacoes(medico.getCpf()).isEmpty());
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        Notificacao original = hospital.listarNotificacoes(medico.getCpf()).get(0);
        assertTrue(hospital.marcarNotificacaoComoLida(medico.getCpf(), original.getId()));
        assertFalse(hospital.marcarNotificacaoComoLida(medico.getCpf(), original.getId()));
        String json = Files.readString(arquivo);
        for (String propriedade : List.of("observadores", "observadorConsultas", "centralNotificacoes", "servicoNotificacao")) {
            assertFalse(json.contains("\"" + propriedade + "\""));
        }

        HospitalFacade recarregado = new HospitalFacade(arquivo);
        Medico dono = recarregado.buscarMedicoPorCpf(medico.getCpf());
        Consulta carregada = dono.getAgenda().getConsultas().get(0);
        assertSame(carregada, recarregado.getConsultas().get(0));
        Notificacao salva = recarregado.listarNotificacoes(dono.getCpf()).get(0);
        assertEquals(original.getId(), salva.getId());
        assertEquals(original.getCpfDestinatario(), salva.getCpfDestinatario());
        assertEquals(original.getTipo(), salva.getTipo());
        assertEquals(original.getMensagem(), salva.getMensagem());
        assertEquals(original.getDataHora(), salva.getDataHora());
        assertTrue(salva.isLida());

        recarregado.cancelarAgendamento(carregada);
        assertEquals(1, recarregado.marcarTodasNotificacoesComoLidas(dono.getCpf()));
        HospitalFacade reiniciado = new HospitalFacade(arquivo);
        assertEquals(0, reiniciado.contarNotificacoesNaoLidas(dono.getCpf()));
        assertEquals(2, reiniciado.listarNotificacoes(dono.getCpf()).size());
    }

    @Test
    void marcaLoteApenasParaOsIdsExibidosEDoDestinatario() {
        Medico outro = new Medico("Outro médico", "90000000004", "outro@example.com",
                "1234", Especialidade.CLINICA_GERAL);
        Consulta horarioDoOutro = criaHorario(outro, 12);
        outro.getAgenda().adicionarConsultaManual(horarioDoOutro);
        hospital.cadastrarMedico(outro);
        hospital.agendarConsultaNaAgenda(paciente, outro, horarioDoOutro);
        UUID idDoOutro = hospital.listarNotificacoes(outro.getCpf()).get(0).getId();

        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        hospital.cancelarAgendamento(consulta);
        var exibidas = hospital.listarNotificacoesNaoLidas(medico.getCpf()).stream()
                .map(Notificacao::getId).toList();
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        UUID posterior = hospital.listarNotificacoesNaoLidas(medico.getCpf()).stream()
                .map(Notificacao::getId).filter(id -> !exibidas.contains(id)).findFirst().orElseThrow();

        var ids = List.of(exibidas.get(0), exibidas.get(1), exibidas.get(0), idDoOutro, UUID.randomUUID());
        assertEquals(2, hospital.marcarNotificacoesComoLidas(medico.getCpf(), ids));
        assertEquals(0, hospital.marcarNotificacoesComoLidas(medico.getCpf(), ids));

        HospitalFacade recarregado = new HospitalFacade(arquivo);
        assertEquals(List.of(posterior), recarregado.listarNotificacoesNaoLidas(medico.getCpf())
                .stream().map(Notificacao::getId).toList());
        assertEquals(List.of(idDoOutro), recarregado.listarNotificacoesNaoLidas(outro.getCpf())
                .stream().map(Notificacao::getId).toList());
        assertEquals(3, recarregado.listarNotificacoes(medico.getCpf()).size());
    }

    @Test
    void inscreveHorariosGeradosEInvalidaOsRemovidosDaGrade() {
        LocalDate referencia = LocalDate.now();
        var grade = List.of(new DisponibilidadeDiaSemana(
                DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(16, 0), Duration.ofHours(1)));
        hospital.configurarAgenda(medico, grade);
        Consulta retirada = medico.getAgenda().listarConsultasDoDia(Medico.calcularProximaSegunda(referencia)).get(0);
        medico.getAgenda().gerarConsultasProximaSemana(referencia);
        assertThrows(DadosInvalidosException.class, () -> retirada.agendar(paciente));

        Consulta gerada = medico.getAgenda().listarConsultasDoDia(Medico.calcularProximaSegunda(referencia)).get(0);
        gerada.agendar(paciente);
        gerada.cancelarConsulta();
        hospital.desativarMedico(medico);
        assertThrows(DadosInvalidosException.class, () -> gerada.agendar(paciente));

        hospital.ativarMedico(medico);
        hospital.configurarAgenda(medico, grade);
        medico.getAgenda().listarConsultasDoDia(Medico.calcularProximaSegunda(referencia)).get(0).agendar(paciente);
        assertEquals(3, hospital.contarNotificacoesNaoLidas(medico.getCpf()));
    }

    @Test
    void respeitaIdentidadeECircunscreveEventosAoHospitalDono() {
        HospitalFacade outroHospital = new HospitalFacade(pasta.resolve("outro.json"));
        Medico outro = new Medico("Outro médico", "90000000004", "outro@example.com",
                "1234", Especialidade.CLINICA_GERAL);
        Consulta anteriorAoCadastro = criaHorario(outro, 12);
        outro.getAgenda().adicionarConsultaManual(anteriorAoCadastro);
        hospital.cadastrarMedico(outro);
        assertThrows(DadosInvalidosException.class, () -> outroHospital.cadastrarMedico(outro));
        assertEquals(1, outroHospital.listarMedicos().size());

        Consulta copia = criarConsulta(10);
        Consulta inconsistente = criarConsulta(11);
        outro.getAgenda().adicionarConsultaManual(inconsistente);
        copia.agendar(paciente);
        outro.getAgenda().marcarConsulta(inconsistente, paciente);
        anteriorAoCadastro.agendar(paciente);

        assertTrue(hospital.listarNotificacoes(medico.getCpf()).isEmpty());
        assertEquals(1, hospital.listarNotificacoes(outro.getCpf()).size());
        assertTrue(outroHospital.listarNotificacoes(outro.getCpf()).isEmpty());
    }

    @Test
    void repeticaoDaConfiguracaoNaoDuplicaObserver() {
        Medico externo = new Medico("Outro médico", "90000000004", "externo@example.com",
                "1234", Especialidade.CLINICA_GERAL);
        Consulta horario = criaHorario(externo, 12);
        externo.getAgenda().adicionarConsultaManual(horario);
        List<EventoConsulta> eventos = new ArrayList<>();
        ConsultaObserver observador = (origem, evento) -> eventos.add(evento);
        externo.getAgenda().configurarObservadorConsultas(observador);
        externo.getAgenda().configurarObservadorConsultas(observador);

        horario.agendar(paciente);

        assertEquals(List.of(EventoConsulta.AGENDAMENTO), eventos);
    }

    @Test
    void rejeitaNotificacoesInvalidasSemRegravarOArquivo() throws IOException {
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        JsonObject base = lerJson();
        JsonArray originais = base.getAsJsonArray("notificacoes");
        JsonObject valida = originais.get(0).getAsJsonObject();
        var colecoesInvalidas = new ArrayList<JsonElement>();
        colecoesInvalidas.add(JsonNull.INSTANCE);
        colecoesInvalidas.add(new JsonObject());
        JsonArray elementoNulo = new JsonArray();
        elementoNulo.add(JsonNull.INSTANCE);
        colecoesInvalidas.add(elementoNulo);
        JsonArray duplicadas = originais.deepCopy();
        duplicadas.add(valida.deepCopy());
        colecoesInvalidas.add(duplicadas);

        for (String campo : List.of("id", "cpfDestinatario", "tipo", "mensagem", "dataHora", "lida")) {
            JsonObject incompleta = valida.deepCopy();
            incompleta.remove(campo);
            JsonArray colecao = new JsonArray();
            colecao.add(incompleta);
            colecoesInvalidas.add(colecao);
            JsonObject invalida = valida.deepCopy();
            invalida.add(campo, new JsonPrimitive(campo.equals("mensagem") ? " " : "inválido"));
            JsonArray outraColecao = new JsonArray();
            outraColecao.add(invalida);
            colecoesInvalidas.add(outraColecao);
        }

        for (var invalidas : colecoesInvalidas) {
            JsonObject dados = base.deepCopy();
            dados.add("notificacoes", invalidas);
            String conteudo = dados.toString();
            Files.writeString(arquivo, conteudo);
            assertThrows(JsonParseException.class, () -> Persistencia.carregar(arquivo), invalidas.toString());
            assertEquals(conteudo, Files.readString(arquivo));
        }
    }

    @Test
    void falhaDeGravacaoPropagaMesmoComAlteracoesEmMemoria() throws IOException {
        byte[] dadosAnteriores = Files.readAllBytes(arquivo);
        Files.delete(arquivo);
        Files.createDirectory(arquivo);

        assertThrows(UncheckedIOException.class, () -> hospital.agendarConsultaNaAgenda(paciente, medico, consulta));
        assertTrue(consulta.isAgendada());
        UUID id = hospital.listarNotificacoes(medico.getCpf()).get(0).getId();
        assertThrows(UncheckedIOException.class, () -> hospital.marcarNotificacaoComoLida(medico.getCpf(), id));
        assertTrue(hospital.listarNotificacoes(medico.getCpf()).get(0).isLida());
        assertTrue(Files.isDirectory(arquivo));

        Files.delete(arquivo);
        Files.write(arquivo, dadosAnteriores);
        assertTrue(new HospitalFacade(arquivo).listarNotificacoes(medico.getCpf()).isEmpty());
        hospital.salvarAlteracoes();
        assertTrue(new HospitalFacade(arquivo).listarNotificacoes(medico.getCpf()).get(0).isLida());
    }

    @Test
    void publicaFluxoCompletoApenasDepoisDePersistirEComAgrupamentoPorMedico() throws IOException {
        String cpf = medico.getCpf();
        List<List<TipoNotificacao>> historicos = new ArrayList<>();
        hospital.adicionarObservadorNotificacoes(cpf, destinatario -> historicos.add(
                Persistencia.carregar(arquivo).getCentralNotificacoes().listarNotificacoes(destinatario)
                        .stream().map(Notificacao::getTipo).toList()));

        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        assertEquals(List.of(List.of(TipoNotificacao.AGENDAMENTO)), historicos);
        hospital.cancelarAgendamento(consulta);
        assertEquals(2, historicos.size());
        assertTrue(historicos.get(1).contains(TipoNotificacao.CANCELAMENTO));

        Consulta segunda = criarConsulta(11);
        medico.getAgenda().adicionarConsultaManual(segunda);
        Medico outro = new Medico("Outro médico", "90000000004", "outro@example.com",
                "1234", Especialidade.CLINICA_GERAL);
        Consulta horarioDoOutro = criaHorario(outro, 12);
        outro.getAgenda().adicionarConsultaManual(horarioDoOutro);
        hospital.cadastrarMedico(outro);
        List<String> outrosEventos = new ArrayList<>();
        hospital.adicionarObservadorNotificacoes(outro.getCpf(), outrosEventos::add);
        consulta.agendar(paciente);
        segunda.agendar(paciente);
        horarioDoOutro.agendar(paciente);
        assertThrows(IllegalStateException.class, () -> consulta.agendar(paciente));
        criarConsulta(13).agendar(paciente);
        assertEquals(2, historicos.size());
        assertTrue(outrosEventos.isEmpty());

        hospital.registrarFalta(consulta);
        assertEquals(3, historicos.size());
        assertEquals(5, historicos.get(2).size());
        assertTrue(historicos.get(2).contains(TipoNotificacao.FALTA));
        assertEquals(List.of(outro.getCpf()), outrosEventos);
        hospital.salvarAlteracoes();
        assertEquals(3, historicos.size());

        JsonObject json = lerJson();
        assertFalse(json.has("centralNotificacoes"));
        assertFalse(json.has("destinatariosPendentes"));
        assertFalse(json.toString().contains("\"observadores\""));
        HospitalFacade recarregado = new HospitalFacade(arquivo);
        List<String> aposReinicio = new ArrayList<>();
        recarregado.adicionarObservadorNotificacoes(cpf, aposReinicio::add);
        assertEquals(5, recarregado.listarNotificacoes(cpf).size());
        recarregado.salvarAlteracoes();
        assertTrue(aposReinicio.isEmpty());
    }

    @Test
    void publicaLeiturasEfetivasERecuperaMudancaPendenteAposFalha() throws IOException {
        String cpf = medico.getCpf();
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        UUID primeira = hospital.listarNotificacoes(cpf).get(0).getId();
        List<Long> naoLidasPersistidas = new ArrayList<>();
        hospital.adicionarObservadorNotificacoes(cpf, d -> naoLidasPersistidas.add(
                Persistencia.carregar(arquivo).getCentralNotificacoes().contarNaoLidas(d)));

        byte[] dados = Files.readAllBytes(arquivo);
        Files.delete(arquivo);
        Files.createDirectory(arquivo);
        assertThrows(UncheckedIOException.class, () -> hospital.marcarNotificacaoComoLida(cpf, primeira));
        assertTrue(naoLidasPersistidas.isEmpty());
        assertEquals(0, hospital.contarNotificacoesNaoLidas(cpf));
        Files.delete(arquivo);
        Files.write(arquivo, dados);
        hospital.salvarAlteracoes();
        assertEquals(List.of(0L), naoLidasPersistidas);
        assertFalse(hospital.marcarNotificacaoComoLida(cpf, primeira));
        assertFalse(hospital.marcarNotificacaoComoLida(cpf, UUID.randomUUID()));
        assertFalse(hospital.marcarNotificacaoComoLida("90000000004", primeira));
        assertEquals(0, hospital.marcarTodasNotificacoesComoLidas(cpf));
        hospital.salvarAlteracoes();
        assertEquals(List.of(0L), naoLidasPersistidas);

        hospital.cancelarAgendamento(consulta);
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        var pendentes = hospital.listarNotificacoesNaoLidas(cpf);
        assertTrue(hospital.marcarNotificacaoComoLida(cpf, pendentes.get(0).getId()));
        assertEquals(1, hospital.marcarNotificacoesComoLidas(cpf, List.of(pendentes.get(1).getId())));
        hospital.registrarFalta(consulta);
        assertEquals(1, hospital.marcarTodasNotificacoesComoLidas(cpf));
        assertEquals(List.of(0L, 1L, 2L, 1L, 0L, 1L, 0L), naoLidasPersistidas);
        assertEquals(4, new HospitalFacade(arquivo).listarNotificacoes(cpf).size());
    }

    @Test
    void preservaMudancaDoMesmoDestinatarioCriadaDuranteAPublicacao() {
        String cpf = medico.getCpf();
        List<List<TipoNotificacao>> confirmadas = new ArrayList<>();
        hospital.adicionarObservadorNotificacoes(cpf, destinatario -> {
            confirmadas.add(tiposPersistidos(destinatario));
            if (confirmadas.size() == 1) {
                consulta.cancelarConsulta();
            }
        });

        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        assertEquals(List.of(List.of(TipoNotificacao.AGENDAMENTO)), confirmadas);
        assertTrue(consulta.isDisponivel());
        assertEquals(2, hospital.listarNotificacoes(cpf).size());
        assertEquals(List.of(TipoNotificacao.AGENDAMENTO), tiposPersistidos(cpf));

        hospital.salvarAlteracoes();
        assertEquals(2, confirmadas.size());
        assertEquals(2, confirmadas.get(1).size());
        assertTrue(confirmadas.get(1).contains(TipoNotificacao.CANCELAMENTO));
        hospital.salvarAlteracoes();
        assertEquals(2, confirmadas.size());
    }

    @Test
    void publicaNotificacaoCriadaEmGravacaoFalhaApenasAposSalvarNovamente() throws IOException {
        String cpf = medico.getCpf();
        List<List<UUID>> publicacoes = new ArrayList<>();
        hospital.adicionarObservadorNotificacoes(cpf, destinatario -> publicacoes.add(
                Persistencia.carregar(arquivo).getCentralNotificacoes().listarNotificacoes(destinatario)
                        .stream().map(Notificacao::getId).toList()));

        Path original = pasta.resolve("original.json");
        Files.move(arquivo, original);
        Files.createDirectory(arquivo);
        assertThrows(UncheckedIOException.class, () -> hospital.agendarConsultaNaAgenda(paciente, medico, consulta));
        assertTrue(publicacoes.isEmpty());
        assertTrue(consulta.isAgendada());
        var notificacao = assertDoesNotThrow(() -> hospital.listarNotificacoes(cpf).get(0));
        assertEquals(1, hospital.listarNotificacoes(cpf).size());
        assertTrue(Persistencia.carregar(original).getCentralNotificacoes().listarNotificacoes(cpf).isEmpty());

        Files.delete(arquivo);
        Files.move(original, arquivo);
        hospital.salvarAlteracoes();
        assertEquals(List.of(List.of(notificacao.getId())), publicacoes);
        var recarregado = new HospitalFacade(arquivo);
        assertTrue(recarregado.getConsultas().get(0).isAgendada());
        assertEquals(notificacao.getId(), recarregado.listarNotificacoes(cpf).get(0).getId());
        hospital.salvarAlteracoes();
        assertEquals(1, publicacoes.size());
    }

    private List<TipoNotificacao> tiposPersistidos(String cpf) {
        return Persistencia.carregar(arquivo).getCentralNotificacoes().listarNotificacoes(cpf)
                .stream().map(Notificacao::getTipo).toList();
    }

    private JsonObject lerJson() throws IOException {
        return JsonParser.parseString(Files.readString(arquivo)).getAsJsonObject();
    }

    private List<String> mensagens(List<Notificacao> notificacoes, TipoNotificacao tipo) {
        return notificacoes.stream().filter(n -> n.getTipo() == tipo).map(Notificacao::getMensagem).toList();
    }

    private Consulta criaHorario(Medico dono, int hora) {
        LocalTime inicio = LocalTime.of(hora, 0);
        return new Consulta(LocalDate.now().plusDays(1), inicio, inicio.plusMinutes(30), dono);
    }
}
