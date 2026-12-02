package test;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;
import ufjf.dcc025.hospital.application.facade.HospitalFacade;
import ufjf.dcc025.hospital.domain.consulta.Consulta;
import ufjf.dcc025.hospital.domain.consulta.StatusConsulta;
import ufjf.dcc025.hospital.domain.notificacao.TipoNotificacao;
import ufjf.dcc025.hospital.domain.usuario.Especialidade;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.domain.usuario.Paciente;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;
import ufjf.dcc025.hospital.infrastructure.persistence.HospitalData;
import ufjf.dcc025.hospital.infrastructure.persistence.Persistencia;

import static org.junit.jupiter.api.Assertions.*;

class IntegridadeAgendamentoTest extends CenarioConsulta {

    @TempDir
    Path pasta;
    private Path arquivo;
    private HospitalComContagem hospital;

    @BeforeEach
    void prepararHospital() {
        arquivo = pasta.resolve("hospital.json");
        HospitalData dados = new HospitalData();
        dados.getMedicos().add(medico);
        dados.getPacientes().addAll(List.of(paciente, outroPaciente));
        Persistencia.salvar(dados, arquivo);

        recarregarHospital();
    }

    private void recarregarHospital() {
        hospital = new HospitalComContagem(arquivo);
        medico = hospital.buscarMedicoPorCpf(medico.getCpf());
        paciente = hospital.buscarPacientePorCpf(paciente.getCpf());
        outroPaciente = hospital.buscarPacientePorCpf(outroPaciente.getCpf());
        consulta = medico.getAgenda().getConsultas().get(0);
    }

    @Test
    void rejeitaAgendamentoComPacienteNulo() throws IOException {
        rejeitaAgendamento(null, medico, consulta);
    }

    @Test
    void rejeitaAgendamentoComPacienteExterno() throws IOException {
        rejeitaAgendamento(pacienteExterno("90000000099"), medico, consulta);
    }

    @Test
    void rejeitaAgendamentoComPacienteExternoDeMesmoCpf() throws IOException {
        rejeitaAgendamento(pacienteExterno(paciente.getCpf()), medico, consulta);
    }

    @Test
    void rejeitaAgendamentoComMedicoNulo() throws IOException {
        rejeitaAgendamento(paciente, null, consulta);
    }

    @Test
    void rejeitaAgendamentoComMedicoExternoEAPropriaAgenda() throws IOException {
        Medico externo = outroMedico("90000000098");
        Consulta externa = horarioNaAgenda(externo);

        rejeitaAgendamento(paciente, externo, externa);
    }

    @Test
    void rejeitaAgendamentoComMedicoExternoDeMesmoCpf() throws IOException {
        Medico externo = outroMedico(medico.getCpf());
        Consulta externa = horarioNaAgenda(externo);

        rejeitaAgendamento(paciente, externo, externa);
    }

    @Test
    void rejeitaAgendamentoComMedicoInativo() throws IOException {
        recarregarMedicoInativoLegado();

        rejeitaAgendamento(paciente, medico, consulta);
    }

    @Test
    void rejeitaAgendamentoComConsultaNula() throws IOException {
        rejeitaAgendamento(paciente, medico, null);
    }

    @Test
    void rejeitaAgendamentoComConsultaForaDaAgenda() throws IOException {
        rejeitaAgendamento(paciente, medico, criarConsulta(12));
    }

    @Test
    void rejeitaAgendamentoComConsultaDeOutroMedicoGerenciado() throws IOException {
        Medico outro = cadastrarOutroMedico();

        rejeitaAgendamento(paciente, outro, consulta);
    }

    @Test
    void rejeitaAgendamentoMesmoQuandoConsultaDeOutroMedicoEstaTambemNaAgendaInformada() throws IOException {
        Medico outro = cadastrarOutroMedico();
        outro.getAgenda().adicionarConsultaManual(consulta);

        DadosInvalidosException erro = rejeitaAgendamento(paciente, outro, consulta);

        assertEquals("A consulta não pertence ao médico informado.", erro.getMessage());
    }

    @Test
    void rejeitaNovoAgendamentoDeConsultaJaAgendada() throws IOException {
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);

        rejeitaAgendamento(outroPaciente, medico, consulta);
    }

    @Test
    void rejeitaCancelamentoComConsultaNula() throws IOException {
        rejeitaCancelamento(DadosInvalidosException.class, null);
    }

    @Test
    void rejeitaCancelamentoDeConsultaDeMedicoExterno() throws IOException {
        Consulta externa = horarioNaAgenda(outroMedico("90000000098"));
        externa.agendar(paciente);

        rejeitaCancelamento(DadosInvalidosException.class, externa);
    }

    @Test
    void rejeitaCancelamentoDeConsultaDeOutraInstanciaDoMesmoHospital() throws IOException {
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        HospitalFacade outraInstancia = new HospitalFacade(arquivo);
        Consulta externa = outraInstancia.getConsultas().get(0);

        rejeitaCancelamento(DadosInvalidosException.class, externa);

        assertEquals(List.of(externa), outraInstancia.getConsultas());
    }

    @Test
    void rejeitaCancelamentoDeConsultaForaDaAgenda() throws IOException {
        Consulta foraDaAgenda = criarConsulta(12);
        foraDaAgenda.agendar(paciente);

        rejeitaCancelamento(DadosInvalidosException.class, foraDaAgenda);
    }

    @Test
    void rejeitaCancelamentoDeConsultaAgendadaApenasNoDominio() throws IOException {
        consulta.agendar(paciente);

        rejeitaCancelamento(DadosInvalidosException.class, consulta);
    }

    @Test
    void rejeitaCancelamentoRegistradoComPacienteExternoDeMesmoCpf() throws IOException {
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        Paciente externo = pacienteExterno(paciente.getCpf());
        consulta.reconstruirReferencias(List.of(medico), List.of(externo));

        rejeitaCancelamento(DadosInvalidosException.class, consulta);
    }

    @Test
    void rejeitaCancelamentoRegistradoSemPacienteAssociado() throws IOException {
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        consulta.reconstruirReferencias(List.of(medico), List.of());

        rejeitaCancelamento(DadosInvalidosException.class, consulta);
    }

    @Test
    void rejeitaCancelamentoDeConsultaDisponivel() throws IOException {
        rejeitaCancelamento(IllegalStateException.class, consulta);
    }

    @Test
    void rejeitaCancelamentoDeConsultaEmAndamento() throws IOException {
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        consulta.marcarInicioConsulta();

        rejeitaCancelamento(IllegalStateException.class, consulta);
    }

    @Test
    void rejeitaCancelamentoDeConsultaRealizada() throws IOException {
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        consulta.marcarInicioConsulta();
        consulta.marcarConcluida();

        rejeitaCancelamento(IllegalStateException.class, consulta);
    }

    @Test
    void rejeitaCancelamentoDeConsultaComFalta() throws IOException {
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        consulta.registrarFalta();

        rejeitaCancelamento(IllegalStateException.class, consulta);
    }

    @Test
    void cancelaEPersisteAgendamentoDeMedicoInativo() throws IOException {
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        recarregarMedicoInativoLegado();
        hospital.marcarTodasNotificacoesComoLidas(medico.getCpf());
        int gravacoesAntes = hospital.gravacoes;

        hospital.cancelarAgendamento(consulta);

        assertEquals(StatusConsulta.DISPONIVEL, consulta.getStatus());
        assertNull(consulta.getPaciente());
        assertEquals(List.of(consulta), medico.getAgenda().getConsultas());
        assertTrue(hospital.getConsultas().isEmpty());
        assertTrue(paciente.getHistorico().getConsultas().isEmpty());
        assertEquals(List.of(TipoNotificacao.CANCELAMENTO), hospital.listarNotificacoesNaoLidas(medico.getCpf())
                .stream().map(n -> n.getTipo()).toList());
        assertEquals(gravacoesAntes + 1, hospital.gravacoes);

        HospitalFacade recarregado = new HospitalFacade(arquivo);
        Medico recarregadoMedico = recarregado.buscarMedicoPorCpf(medico.getCpf());
        Consulta horario = recarregadoMedico.getAgenda().getConsultas().get(0);
        assertFalse(recarregadoMedico.isAtivo());
        assertTrue(horario.isDisponivel());
        assertNull(horario.getPaciente());
        assertTrue(recarregado.getConsultas().isEmpty());
    }

    private void recarregarMedicoInativoLegado() throws IOException {
        var json = JsonParser.parseString(Files.readString(arquivo)).getAsJsonObject();
        json.getAsJsonArray("medicos").get(0).getAsJsonObject().addProperty("ativo", false);
        Files.writeString(arquivo, json.toString());
        recarregarHospital();
        assertFalse(medico.isAtivo());
    }

    private DadosInvalidosException rejeitaAgendamento(Paciente candidato, Medico informado, Consulta alvo)
            throws IOException {
        return verificarRejeicao(DadosInvalidosException.class,
                () -> hospital.agendarConsultaNaAgenda(candidato, informado, alvo), alvo, informado, candidato);
    }

    private void rejeitaCancelamento(Class<? extends RuntimeException> excecao, Consulta alvo) throws IOException {
        verificarRejeicao(excecao, () -> hospital.cancelarAgendamento(alvo), alvo, null, null);
    }

    private <T extends RuntimeException> T verificarRejeicao(Class<T> tipo, Executable operacao,
            Consulta alvo, Medico informado, Paciente candidato) throws IOException {
        Medico responsavel = alvo == null ? null : alvo.getMedico();
        Paciente associado = alvo == null ? null : alvo.getPaciente();
        StatusConsulta status = alvo == null ? null : alvo.getStatus();
        List<Medico> medicos = new ArrayList<>(hospital.listarMedicos());
        if (informado != null && !medicos.contains(informado)) {
            medicos.add(informado);
        }
        if (responsavel != null && !medicos.contains(responsavel)) {
            medicos.add(responsavel);
        }
        List<Paciente> pacientes = new ArrayList<>(hospital.listarPacientes());
        if (candidato != null && !pacientes.contains(candidato)) {
            pacientes.add(candidato);
        }
        if (associado != null && !pacientes.contains(associado)) {
            pacientes.add(associado);
        }

        var agendas = medicos.stream().map(m -> m.getAgenda().getConsultas()).toList();
        var historicos = pacientes.stream().map(p -> p.getHistorico().getConsultas()).toList();
        var registradas = hospital.getConsultas();
        byte[] json = Files.readAllBytes(arquivo);
        int gravacoes = hospital.gravacoes;
        var notificacoes = medicos.stream().map(m -> hospital.listarNotificacoes(m.getCpf())).toList();

        T erro = assertThrows(tipo, operacao);

        if (alvo != null) {
            assertEquals(status, alvo.getStatus());
            assertSame(associado, alvo.getPaciente());
            assertSame(responsavel, alvo.getMedico());
        }
        assertEquals(agendas, medicos.stream().map(m -> m.getAgenda().getConsultas()).toList());
        assertEquals(historicos, pacientes.stream().map(p -> p.getHistorico().getConsultas()).toList());
        assertEquals(registradas, hospital.getConsultas());
        assertEquals(notificacoes, medicos.stream().map(m -> hospital.listarNotificacoes(m.getCpf())).toList());
        assertEquals(gravacoes, hospital.gravacoes);
        assertArrayEquals(json, Files.readAllBytes(arquivo));
        return erro;
    }

    private Medico cadastrarOutroMedico() {
        Medico outro = outroMedico("90000000098");
        hospital.cadastrarMedico(outro);
        return outro;
    }

    private Medico outroMedico(String cpf) {
        return new Medico("Outro Médico", cpf, "outro-medico@example.com", "1234", Especialidade.CLINICA_GERAL);
    }

    private Paciente pacienteExterno(String cpf) {
        return new Paciente("Paciente Externo", cpf, "externo@example.com", "1234",
                "3200000000", "Cidade", "Bairro", "Rua", "10");
    }

    private Consulta horarioNaAgenda(Medico profissional) {
        Consulta horario = new Consulta(consulta.getData(), LocalTime.of(12, 0), LocalTime.of(12, 30), profissional);
        profissional.getAgenda().adicionarConsultaManual(horario);
        return horario;
    }

    private static class HospitalComContagem extends HospitalFacade {
        private int gravacoes;

        HospitalComContagem(Path arquivo) {
            super(arquivo);
        }

        @Override
        public void salvarAlteracoes() {
            gravacoes++;
            super.salvarAlteracoes();
        }
    }
}
