package ufjf.dcc025.hospital.application.facade;

/*
    Mateus Gomes da Silva Matrícula: 202465565C 
    Marcos José De Oliveira Júnior Matrícula: 202135011 
    Sávio Machado Lima Matrícula: 202435014
*/

import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;
import ufjf.dcc025.hospital.exception.UsuarioNaoEncontradoException;
import ufjf.dcc025.hospital.infrastructure.persistence.HospitalData;
import ufjf.dcc025.hospital.infrastructure.persistence.Persistencia;
import ufjf.dcc025.hospital.domain.consulta.Consulta;
import ufjf.dcc025.hospital.domain.usuario.Usuario;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.domain.usuario.Paciente;

public class HospitalFacade {

    private final HospitalData dados;
    private final Path caminhoDados;
    private final Set<Consulta> atendimentosEmAndamentoSalvos = new HashSet<>();

    public HospitalFacade() {
        this(Persistencia.CAMINHO_ARQUIVO);
    }

    public HospitalFacade(Path caminhoDados) {
        this.caminhoDados = caminhoDados;
        this.dados = Persistencia.carregar(caminhoDados);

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
        dados.getMedicos().add(medico);
        sincronizarConsultas();
        salvarAlteracoes();
    }

    public void cadastrarPaciente(Paciente paciente) {
        validarUnicidadeCpf(paciente.getCpf());
        dados.getPacientes().add(paciente);
        salvarAlteracoes();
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
        String cpfLimpo = cpf.replaceAll("[^0-9]", "");

        for (Usuario u : getTodosUsuarios()) {
            if (u.getCpf().replaceAll("[^0-9]", "").equals(cpfLimpo)) {
                throw new DadosInvalidosException("Já existe um usuário cadastrado com este CPF.");
            }
        }
    }

    // ========================== GESTÃO DE CONSULTAS ==========================
    public void agendarConsultaNaAgenda(Paciente paciente, Medico medico, Consulta consulta) {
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

    private void validarConsultaGerenciada(Consulta consulta) {
        Medico medico = consulta == null ? null : consulta.getMedico();
        if (medico == null || !dados.getMedicos().contains(medico)
                || medico.getAgenda() == null || !medico.getAgenda().getConsultas().contains(consulta)) {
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
        List<Usuario> todos = new ArrayList<>();
        todos.addAll(dados.getMedicos());
        todos.addAll(dados.getPacientes());
        todos.addAll(dados.getRecepcionistas());

        for (Usuario u : todos) {
            if (u.getEmail().getEmail().equalsIgnoreCase(email.trim())) {
                if (u.validarSenha(senha)) {
                    return u;
                }
                throw new DadosInvalidosException("Senha incorreta.");
            }
        }
        throw new UsuarioNaoEncontradoException("Usuário não encontrado.");
    }

    public List<Medico> listarMedicos() {
        return dados.getMedicos();
    }

    public List<Paciente> listarPacientes() {
        return dados.getPacientes();
    }

    // ========================== CANCELAMENTO ==========================
    public void cancelarAgendamento(Consulta consulta) {
        consulta.getMedico().getAgenda().cancelarConsultaNaAgenda(consulta);
        dados.getConsultas().remove(consulta);

        salvarAlteracoes();
    }

    public List<Consulta> getConsultas() {
        return new ArrayList<>(dados.getConsultas());
    }

}
