package ufjf.dcc025.hospital.application.facade;

/*
    Mateus Gomes da Silva Matrícula: 202465565C 
    Marcos José De Oliveira Júnior Matrícula: 202135011 
    Sávio Machado Lima Matrícula: 202435014
*/

import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import ufjf.dcc025.hospital.application.service.ServicoNotificacao;
import ufjf.dcc025.hospital.domain.notificacao.CentralNotificacoes;
import ufjf.dcc025.hospital.domain.notificacao.Notificacao;
import ufjf.dcc025.hospital.domain.notificacao.NotificacaoObserver;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;
import ufjf.dcc025.hospital.exception.UsuarioNaoEncontradoException;
import ufjf.dcc025.hospital.infrastructure.persistence.HospitalData;
import ufjf.dcc025.hospital.infrastructure.persistence.Persistencia;
import ufjf.dcc025.hospital.domain.consulta.Consulta;
import ufjf.dcc025.hospital.domain.usuario.Usuario;
import ufjf.dcc025.hospital.domain.usuario.DisponibilidadeDiaSemana;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.domain.usuario.Paciente;
import ufjf.dcc025.hospital.domain.value.Email;
import ufjf.dcc025.hospital.domain.value.Senha;

public class HospitalFacade {

    private final HospitalData dados;
    private final Path caminhoDados;
    private final CentralNotificacoes centralNotificacoes;
    private final ServicoNotificacao servicoNotificacao;
    private final Set<Consulta> atendimentosEmAndamentoSalvos = new HashSet<>();

    public HospitalFacade() {
        this(Persistencia.CAMINHO_ARQUIVO);
    }

    public HospitalFacade(Path caminhoDados) {
        this.caminhoDados = caminhoDados;
        this.dados = Persistencia.carregar(caminhoDados);
        this.centralNotificacoes = dados.getCentralNotificacoes();
        this.servicoNotificacao = new ServicoNotificacao(centralNotificacoes, this::consultaGerenciada);

        for (Medico medico : dados.getMedicos()) {
            medico.getAgenda().configurarObservadorConsultas(servicoNotificacao);
        }
        sincronizarConsultas();
        registrarAtendimentosSalvos();
    }

    private void sincronizarConsultas() {
        dados.getConsultas().clear();

        for (Medico m : dados.getMedicos()) {
            atualizarConsultasHospital(m);
        }
    }

    // ========================== GESTÃO DE DOCUMENTOS ==========================
    public void salvarAlteracoes() {
        try {
            Persistencia.salvar(dados, caminhoDados);
        } catch (UncheckedIOException e) {
            // Uma falha de escrita pode deixar o arquivo incompleto.
            atendimentosEmAndamentoSalvos.clear();
            throw e;
        }
        registrarAtendimentosSalvos();
        centralNotificacoes.publicarMudancasPersistidas();
    }

    private void registrarAtendimentosSalvos() {
        atendimentosEmAndamentoSalvos.clear();
        for (Medico medico : dados.getMedicos()) {
            for (Consulta consulta : medico.getAgenda().getConsultas()) {
                if (consulta.isEmAndamento()) {
                    atendimentosEmAndamentoSalvos.add(consulta);
                }
            }
        }
    }

    // ========================== BUSCAS E GESTAO ==========================
    private List<Usuario> getTodosUsuarios() {
        List<Usuario> todos = new ArrayList<>();
        todos.addAll(dados.getMedicos());
        todos.addAll(dados.getPacientes());
        todos.addAll(dados.getRecepcionistas());
        return todos;
    }

    public Paciente buscarPacientePorCpf(String cpf) {
        if (cpf == null) {
            throw new DadosInvalidosException("CPF não pode ser nulo.");
        }

        String cpfLimpo = cpf.replaceAll("[^0-9]", "");

        for (Usuario u : getTodosUsuarios()) {
            if (u instanceof Paciente && u.getCpf().replaceAll("[^0-9]", "").equals(cpfLimpo)) {
                return (Paciente) u;
            }
        }

        throw new UsuarioNaoEncontradoException("Paciente com CPF " + cpf + " não encontrado.");
    }

    public Medico buscarMedicoPorCpf(String cpf) {
        if (cpf == null) {
            throw new DadosInvalidosException("CPF não pode ser nulo.");
        }

        String cpfLimpo = cpf.replaceAll("[^0-9]", "");

        for (Usuario u : getTodosUsuarios()) {
            if (u instanceof Medico && u.getCpf().replaceAll("[^0-9]", "").equals(cpfLimpo)) {
                return (Medico) u;
            }
        }

        throw new UsuarioNaoEncontradoException("Médico com CPF " + cpf + " não encontrado.");
    }

    // ========================== GESTÃO DE USUÁRIOS ==========================
    public void cadastrarMedico(Medico medico) {
        validarUnicidadeCpf(medico.getCpf());
        validarUnicidadeEmail(medico.getEmail(), null);
        medico.getAgenda().configurarObservadorConsultas(servicoNotificacao);
        dados.getMedicos().add(medico);
        sincronizarConsultas();
        salvarAlteracoes();
    }

    public void cadastrarPaciente(Paciente paciente) {
        validarUnicidadeCpf(paciente.getCpf());
        validarUnicidadeEmail(paciente.getEmail(), null);
        dados.getPacientes().add(paciente);
        salvarAlteracoes();
    }

    public void alterarEmail(Paciente paciente, String novoEmail) {
        Email email = validarNovoEmail(paciente, novoEmail);
        paciente.setEmail(email.getEmail());
        salvarAlteracoes();
    }

    public void atualizarDadosPaciente(Paciente paciente, String novoEmail,
            String rua, String numero, String bairro, String cidade, String novaSenha) {
        Email email = validarNovoEmail(paciente, novoEmail);
        Senha senha = novaSenha == null || novaSenha.isEmpty() ? null : new Senha(novaSenha);

        paciente.setEndereco(cidade, bairro, rua, numero);
        paciente.setEmail(email.getEmail());
        if (senha != null) {
            paciente.setSenha(senha.getInfo());
        }
        salvarAlteracoes();
    }

    private Email validarNovoEmail(Paciente paciente, String novoEmail) {
        validarPacienteGerenciado(paciente);
        Email email = new Email(novoEmail);
        validarUnicidadeEmail(email, paciente);
        return email;
    }

    public void internar(Paciente paciente) {
        validarPacienteGerenciado(paciente);
        paciente.internar();
        salvarAlteracoes();
    }

    public void darAlta(Paciente paciente) {
        validarPacienteGerenciado(paciente);
        paciente.darAlta();
        salvarAlteracoes();
    }

    public void alternarStatusVisita(Paciente paciente) {
        validarPacienteGerenciado(paciente);
        paciente.alternarStatusVisita();
        salvarAlteracoes();
    }

    private void validarUnicidadeCpf(String cpf) {
        for (Usuario u : getTodosUsuarios()) {
            if (u.getCpf().equals(cpf)) {
                throw new DadosInvalidosException("Já existe um usuário cadastrado com este CPF.");
            }
        }
    }

    private void validarUnicidadeEmail(Email email, Usuario usuarioIgnorado) {
        for (Usuario usuario : getTodosUsuarios()) {
            if (usuario != usuarioIgnorado && usuario.getEmail().equals(email)) {
                throw new DadosInvalidosException("Já existe um usuário cadastrado com este e-mail.");
            }
        }
    }

    public void desativarMedico(Medico medico) {
        validarMedicoGerenciado(medico);
        if (!medico.isAtivo()) {
            return;
        }
        dados.getConsultas().removeAll(medico.desativar());
        salvarAlteracoes();
    }

    public void ativarMedico(Medico medico) {
        validarMedicoGerenciado(medico);
        if (medico.isAtivo()) {
            return;
        }
        medico.ativar();
        salvarAlteracoes();
    }

    private void validarMedicoGerenciado(Medico medico) {
        if (medico == null || !dados.getMedicos().contains(medico)) {
            throw new DadosInvalidosException("Médico não gerenciado pelo hospital.");
        }
    }

    // ========================== GESTÃO DE CONSULTAS ==========================
    public void configurarAgenda(Medico medico, List<DisponibilidadeDiaSemana> disponibilidades) {
        configurarAgenda(medico, disponibilidades, LocalDate.now());
    }

    void configurarAgenda(Medico medico, List<DisponibilidadeDiaSemana> disponibilidades, LocalDate dataReferencia) {
        validarMedicoGerenciado(medico);
        if (!medico.isAtivo()) {
            throw new DadosInvalidosException("O médico está inativo.");
        }

        medico.atualizarDisponibilidadeSemanal(disponibilidades, dataReferencia);
        medico.getAgenda().carregarNovaGrade(medico.getDisponibilidadesProximaSemana(dataReferencia), dataReferencia);
        salvarAlteracoes();
    }

    public void agendarConsultaNaAgenda(Paciente paciente, Medico medico, Consulta consulta) {
        validarPacienteGerenciado(paciente);
        validarConsultaGerenciada(consulta);
        if (medico != consulta.getMedico()) {
            throw new DadosInvalidosException("A consulta não pertence ao médico informado.");
        }
        if (!medico.isAtivo()) {
            throw new DadosInvalidosException("O médico está inativo.");
        }

        medico.getAgenda().marcarConsulta(consulta, paciente);

        if (!dados.getConsultas().contains(consulta)) {
            dados.getConsultas().add(consulta);
        }

        salvarAlteracoes();
    }

    public void iniciarAtendimento(Consulta consulta) {
        validarConsultaGerenciada(consulta);
        consulta.iniciarOuRetomar();
        if (!atendimentosEmAndamentoSalvos.contains(consulta)) {
            salvarAlteracoes();
        }
    }

    public void emitirReceita(Consulta consulta) {
        validarConsultaGerenciada(consulta);
        consulta.emitirReceita();
        salvarAlteracoes();
    }

    public void emitirAtestado(Consulta consulta, int dias) {
        validarConsultaGerenciada(consulta);
        consulta.emitirAtestado(dias);
        salvarAlteracoes();
    }

    public void emitirExame(Consulta consulta) {
        validarConsultaGerenciada(consulta);
        consulta.emitirExame();
        salvarAlteracoes();
    }

    public void concluirAtendimento(Consulta consulta) {
        validarConsultaGerenciada(consulta);
        consulta.marcarConcluida();
        salvarAlteracoes();
    }

    private boolean consultaGerenciada(Consulta consulta) {
        Medico medico = consulta == null ? null : consulta.getMedico();
        return medico != null && dados.getMedicos().stream().anyMatch(m -> m == medico)
                && medico.getAgenda() != null && medico.getAgenda().gerenciaConsulta(consulta);
    }

    private void validarConsultaGerenciada(Consulta consulta) {
        if (!consultaGerenciada(consulta)) {
            throw new DadosInvalidosException("Consulta não gerenciada pelo hospital.");
        }
        if (consulta.getPaciente() != null) {
            validarPacienteGerenciado(consulta.getPaciente());
        }
    }

    private void validarPacienteGerenciado(Paciente paciente) {
        if (paciente == null || !dados.getPacientes().contains(paciente)) {
            throw new DadosInvalidosException("Paciente não gerenciado pelo hospital.");
        }
    }

    public void atualizarConsultasHospital(Medico medico) {
        for (Consulta c : medico.getAgenda().getConsultas()) {
            if (!c.isDisponivel() && !dados.getConsultas().contains(c)) {
                dados.getConsultas().add(c);
            }
        }
    }

    public List<Consulta> getConsultasGerais() {
        List<Consulta> consultas = new ArrayList<>(dados.getConsultas());
        for (Medico medico : listarMedicos()) {
            for (Consulta consulta : medico.getAgenda().getConsultas()) {
                if (!consultas.contains(consulta)) {
                    consultas.add(consulta);
                }
            }
        }
        return consultas;
    }

    // ========================== AUTENTICAÇÃO E LISTAGEM ==========================
    public Usuario autenticar(String email, String senha) {
        if (email == null || email.isBlank()) {
            throw new DadosInvalidosException("O email deve ser informado.");
        }
        List<Usuario> todos = new ArrayList<>();
        todos.addAll(dados.getMedicos());
        todos.addAll(dados.getPacientes());
        todos.addAll(dados.getRecepcionistas());

        for (Usuario u : todos) {
            if (u.getEmail().getEmail().equalsIgnoreCase(email.trim())) {
                if (u.validarSenha(senha)) {
                    if (u instanceof Medico medico && !medico.isAtivo()) {
                        throw new DadosInvalidosException("O médico está inativo.");
                    }
                    return u;
                }
                throw new DadosInvalidosException("Senha incorreta.");
            }
        }
        throw new UsuarioNaoEncontradoException("Usuário não encontrado.");
    }

    public List<Medico> listarMedicos() {
        return new ArrayList<>(dados.getMedicos());
    }

    public List<Paciente> listarPacientes() {
        return new ArrayList<>(dados.getPacientes());
    }

    // ========================== CANCELAMENTO ==========================
    public void cancelarAgendamento(Consulta consulta) {
        validarConsultaGerenciada(consulta);
        if (!consulta.isAgendada()) {
            throw new IllegalStateException("Só cancela se estiver agendada.");
        }
        validarPacienteGerenciado(consulta.getPaciente());
        if (!dados.getConsultas().contains(consulta)) {
            throw new DadosInvalidosException("Agendamento não registrado no hospital.");
        }

        consulta.getMedico().getAgenda().cancelarConsultaNaAgenda(consulta);
        dados.getConsultas().remove(consulta);

        salvarAlteracoes();
    }

    public void registrarFalta(Consulta consulta) {
        validarConsultaGerenciada(consulta);
        consulta.registrarFalta();
        if (!dados.getConsultas().contains(consulta)) {
            dados.getConsultas().add(consulta);
        }
        salvarAlteracoes();
    }

    public void adicionarObservadorNotificacoes(String cpfDestinatario, NotificacaoObserver observador) {
        centralNotificacoes.adicionarObservador(cpfDestinatario, observador);
    }

    public void removerObservadorNotificacoes(String cpfDestinatario, NotificacaoObserver observador) {
        centralNotificacoes.removerObservador(cpfDestinatario, observador);
    }

    public List<Notificacao> listarNotificacoes(String cpfDestinatario) {
        return centralNotificacoes.listarNotificacoes(cpfDestinatario);
    }

    public List<Notificacao> listarNotificacoesNaoLidas(String cpfDestinatario) {
        return centralNotificacoes.listarNaoLidas(cpfDestinatario);
    }

    public long contarNotificacoesNaoLidas(String cpfDestinatario) {
        return centralNotificacoes.contarNaoLidas(cpfDestinatario);
    }

    public boolean marcarNotificacaoComoLida(String cpfDestinatario, UUID id) {
        boolean alterada = centralNotificacoes.marcarComoLida(cpfDestinatario, id);
        if (alterada) {
            salvarAlteracoes();
        }
        return alterada;
    }

    public int marcarNotificacoesComoLidas(String cpfDestinatario, Collection<UUID> ids) {
        int alteradas = centralNotificacoes.marcarComoLidas(cpfDestinatario, ids);
        if (alteradas > 0) {
            salvarAlteracoes();
        }
        return alteradas;
    }

    public int marcarTodasNotificacoesComoLidas(String cpfDestinatario) {
        int alteradas = centralNotificacoes.marcarTodasComoLidas(cpfDestinatario);
        if (alteradas > 0) {
            salvarAlteracoes();
        }
        return alteradas;
    }

    public List<Consulta> getConsultas() {
        return new ArrayList<>(dados.getConsultas());
    }

}
