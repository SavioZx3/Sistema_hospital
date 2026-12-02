/*
    Mateus Gomes da Silva Matrícula: 202465565C 
    Marcos José De Oliveira Júnior Matrícula: 202135011 
    Sávio Machado Lima Matrícula: 202435014
*/
package ufjf.dcc025.hospital.domain.consulta;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import ufjf.dcc025.hospital.exception.DadosInvalidosException;
import ufjf.dcc025.hospital.exception.DataInvalidaException;
import ufjf.dcc025.hospital.domain.documento.Atestado;
import ufjf.dcc025.hospital.domain.documento.Exame;
import ufjf.dcc025.hospital.domain.documento.Receita;
import ufjf.dcc025.hospital.domain.usuario.Historico;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.domain.usuario.Paciente;

public class Consulta {

    private static final System.Logger LOGGER = System.getLogger(Consulta.class.getName());

    private final LocalDate data;
    private final LocalTime horarioInicio;
    private final LocalTime horarioFim;
    private transient Medico medico;
    private transient Paciente paciente;

    private Atestado atestado;
    private Receita receita;
    private Exame exame;

    private String medicoCpf;   // salvar CPF do médico
    private String pacienteCpf; // salvar CPF do paciente

    private StatusConsulta status;
    private transient boolean horarioRemovido;
    private transient Set<ConsultaObserver> observadores;

    public Consulta(LocalDate data, LocalTime horarioInicio, LocalTime horarioFim, Medico medico) throws DadosInvalidosException, DataInvalidaException {
        this(data, horarioInicio, horarioFim, medico, LocalDate.now());
    }

    Consulta(LocalDate data, LocalTime horarioInicio, LocalTime horarioFim, Medico medico, LocalDate dataReferencia) {
        if(medico == null) throw new DadosInvalidosException("O medico responsável deve ser informado!");
        if(!medico.isAtivo()) throw new DadosInvalidosException("O médico está inativo.");
        if(data == null || data.isBefore(dataReferencia)) throw new DataInvalidaException("Data inválida.");
        if (horarioInicio == null || horarioFim == null) throw new DadosInvalidosException("Horários inválidos.");
        if (!horarioFim.isAfter(horarioInicio)) throw new DadosInvalidosException("Fim deve ser após o início.");

        this.data = data;
        this.horarioInicio = horarioInicio;
        this.horarioFim = horarioFim;
        this.paciente = null;
        this.status = StatusConsulta.DISPONIVEL;
        this.medicoCpf = medico.getCpf();
        this.pacienteCpf = null;
        vincularMedico(medico);
    }

    private void vincularMedico(Medico novoMedico) {
        if (medico == novoMedico) {
            return;
        }
        if (medico != null) {
            removerObservador(medico.getAgenda());
        }
        medico = novoMedico;
        if (!horarioRemovido && medico != null && medico.getAgenda() != null) {
            adicionarObservador(medico.getAgenda());
        }
    }

    public void reconstruirReferencias(List<Medico> medicos, List<Paciente> pacientes) {
        if (medicoCpf != null) {
            vincularMedico(medicos.stream()
                    .filter(m -> m.getCpf().equals(medicoCpf))
                    .findFirst().orElse(null));
        }
        if (isDisponivel()) {
            this.pacienteCpf = null;
        }
        this.paciente = pacienteCpf == null ? null : pacientes.stream()
                .filter(p -> p.getCpf().equals(pacienteCpf))
                .findFirst().orElse(null);
        if (atestado != null) {
            atestado.reconstruir(medicos, pacientes);
        }
        if (receita != null) {
            receita.reconstruir(medicos, pacientes);
        }
        if (exame != null) {
            exame.reconstruir(medicos, pacientes);
        }
    }

    public boolean mesmoAtendimento(Consulta outra) {
        return this == outra || (outra != null
                && pacienteCpf != null && pacienteCpf.equals(outra.pacienteCpf)
                && medicoCpf != null && medicoCpf.equals(outra.medicoCpf)
                && Objects.equals(data, outra.data)
                && Objects.equals(horarioInicio, outra.horarioInicio)
                && Objects.equals(horarioFim, outra.horarioFim));
    }

    // ================= Getters (Restaurados para compatibilidade) ================= //
    public Medico getMedico() { return medico; }
    public Paciente getPaciente() { return paciente; }
    public LocalDate getData() { return data; }
    public StatusConsulta getStatus() { return status; }
    public Atestado getAtestado() { return atestado; }
    public Receita getReceita() { return receita; }
    public Exame getExame() { return exame; }

    public LocalDateTime getDataHoraInicio() { return horarioInicio.atDate(data); }
    public LocalDateTime getDataHoraFim() { return horarioFim.atDate(data); }

    // ================= Métodos de Status (Public) ================= //
    public boolean isDisponivel() { return this.status == StatusConsulta.DISPONIVEL; }
    public boolean isAgendada() { return this.status == StatusConsulta.AGENDADA; }
    public boolean isEmAndamento() { return this.status == StatusConsulta.EM_ANDAMENTO; }
    public boolean isRealizada() { return this.status == StatusConsulta.REALIZADA; }

    public void adicionarObservador(ConsultaObserver observador) {
        Objects.requireNonNull(observador, "Observador não pode ser nulo.");
        if (observadores == null) {
            observadores = new LinkedHashSet<>();
        }
        observadores.add(observador);
    }

    public void removerObservador(ConsultaObserver observador) {
        if (observadores != null) {
            observadores.remove(observador);
        }
    }

    private void publicarEvento(EventoConsulta evento) {
        if (observadores == null) {
            return;
        }

        for (ConsultaObserver observador : List.copyOf(observadores)) {
            try {
                observador.atualizar(this, evento);
            } catch (RuntimeException e) {
                // A transição já ocorreu. Uma falha de entrega não impede as outras entregas.
                LOGGER.log(System.Logger.Level.ERROR, "Falha em observador de consulta para " + evento, e);
            }
        }
    }

    void invalidarHorario() {
        horarioRemovido = true;
        observadores = null;
    }

    boolean isHorarioRemovido() {
        return horarioRemovido;
    }

    public void agendar(Paciente paciente) throws DadosInvalidosException, IllegalStateException {
        if (horarioRemovido) {
            throw new DadosInvalidosException("Consulta indisponível para agendamento.");
        }
        if(!isDisponivel()) throw new IllegalStateException("Consulta não disponível.");
        if(paciente == null) throw new DadosInvalidosException("Paciente inválido.");
        
        this.paciente = paciente;
        this.pacienteCpf = paciente.getCpf(); 
        this.status = StatusConsulta.AGENDADA;
        publicarEvento(EventoConsulta.AGENDAMENTO);
    }

    public void iniciarOuRetomar() {
        exigirHistorico();
        if (!isEmAndamento()) {
            marcarInicioConsulta();
        }
    }

    public void marcarInicioConsulta() throws IllegalStateException {
        if(!isAgendada()) throw new IllegalStateException("A consulta precisa estar agendada.");

        // TRAVA DE HORÁRIO REMOVIDA para permitir início antecipado como solicitado
        // if(LocalDateTime.now().isBefore(getDataHoraInicio())) ...

        if(LocalDateTime.now().isAfter(getDataHoraFim()))
            throw new IllegalStateException("Não é possível iniciar após o horário de término.");

        this.status = StatusConsulta.EM_ANDAMENTO;
    }

    public void marcarConcluida() throws IllegalStateException {
        if(!isEmAndamento()) throw new IllegalStateException("Consulta não está em andamento.");
        Historico historico = exigirHistorico();

        this.status = StatusConsulta.REALIZADA;
        historico.adicionaConsulta(this);
    }

    public void cancelarConsulta() throws IllegalStateException {
        if(!isAgendada()) throw new IllegalStateException("Só cancela se estiver agendada.");
        if (paciente != null && paciente.getHistorico() != null) {
            paciente.getHistorico().removerAgendamentoCancelado(this);
        }
        this.paciente = null;
        this.pacienteCpf = null;
        this.status = StatusConsulta.DISPONIVEL;
        publicarEvento(EventoConsulta.CANCELAMENTO);
    }

    public void registrarFalta() throws IllegalStateException {
        if(!isAgendada()) throw new IllegalStateException("Só registra falta se agendada.");
        this.status = StatusConsulta.FALTA;
        publicarEvento(EventoConsulta.FALTA);
    }

    // ================= Emissão de Documentos ================= //
    public void emitirAtestado(int duracaoDias) throws IllegalStateException, DadosInvalidosException, DataInvalidaException {
        if(!isRealizada() && !isEmAndamento())
            throw new IllegalStateException("Status inválido para emitir atestado.");
        if(this.atestado != null)
            throw new IllegalStateException("Atestado já emitido para esta consulta.");
        if(duracaoDias <= 0)
            throw new DadosInvalidosException("Duração do atestado deve ser maior que zero.");
        Historico historico = exigirHistorico();
        this.atestado = new Atestado(medico, paciente, LocalDate.now(), duracaoDias);
        historico.adicionaAtestado(atestado);
    }

    public void emitirReceita() throws IllegalStateException, DadosInvalidosException, DataInvalidaException {
        if(!isRealizada() && !isEmAndamento())
            throw new IllegalStateException("Status inválido para emitir receita.");
        if(this.receita != null)
            throw new IllegalStateException("Receita já emitida para esta consulta.");
        Historico historico = exigirHistorico();
        this.receita = new Receita(paciente, medico, LocalDate.now());
        historico.adicionaReceita(receita);
    }

    public void emitirExame() throws IllegalStateException {
        if(!isRealizada() && !isEmAndamento())
            throw new IllegalStateException("Status inválido para solicitar exame.");
        if(this.exame != null)
            throw new IllegalStateException("Exame já solicitado para esta consulta.");
        Historico historico = exigirHistorico();
        this.exame = new Exame(LocalDate.now(), medico, paciente);
        historico.adicionaExame(exame);
    }

    private Historico exigirHistorico() {
        Historico historico = paciente == null ? null : paciente.getHistorico();
        if (historico == null) {
            throw new IllegalStateException("Consulta sem histórico do paciente associado.");
        }
        return historico;
    }

    @Override
    public String toString() {
        return medico.getNome()
                + "\nData: " + data
                + "\n horário:  " + horarioInicio;
    }
}
