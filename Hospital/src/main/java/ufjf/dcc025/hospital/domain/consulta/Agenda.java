package ufjf.dcc025.hospital.domain.consulta;
/*
    Mateus Gomes da Silva Matrícula: 202465565C 
    Marcos José De Oliveira Júnior Matrícula: 202135011 
    Sávio Machado Lima Matrícula: 202435014
*/

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import ufjf.dcc025.hospital.exception.DadosInvalidosException;
import ufjf.dcc025.hospital.domain.usuario.DisponibilidadeDiaSemana;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.domain.usuario.Paciente;

public class Agenda implements ConsultaObserver {

    private transient Medico medico;
    private transient ConsultaObserver observadorConsultas;
    private final List<Consulta> consultas;

    // Flags de Notificação
    private boolean houveAgendamento;
    private boolean houveCancelamento;
    private boolean houveFalta;

    public Agenda(Medico medico) {
        if (medico == null) {
            throw new IllegalArgumentException("Médico não pode ser nulo.");
        }
        this.medico = medico;
        this.consultas = new ArrayList<>();
    }

    // ============================ Getters ========================== //
    public List<Consulta> getConsultas() {
        return new ArrayList<>(consultas);
    }

    public List<Consulta> getConsultasMarcadas() {
        List<Consulta> marcadas = new ArrayList<>();
        for (Consulta c : consultas) {
            if (c.getStatus() == StatusConsulta.AGENDADA) {
                marcadas.add(c);
            }
        }

        // Ordenação manual por data e hora
        Collections.sort(marcadas, new Comparator<Consulta>() {
            @Override
            public int compare(Consulta c1, Consulta c2) {
                return c1.getDataHoraInicio().compareTo(c2.getDataHoraInicio());
            }
        });
        return marcadas;
    }

    // ======================== Lógica de Negócio ===================== //
    public void adicionarConsultaManual(Consulta c) {
        if (c != null) {
            incluirConsulta(c);
        }
    }

    /** Vincula a agenda ao observador configurado pelo seu contexto de aplicação. */
    public void configurarObservadorConsultas(ConsultaObserver observador) {
        Objects.requireNonNull(observador, "Observador não pode ser nulo.");
        if (observadorConsultas != null && observadorConsultas != observador) {
            throw new DadosInvalidosException("Agenda já vinculada a outro contexto do hospital.");
        }
        observadorConsultas = observador;
        consultas.forEach(this::inscreverConsulta);
    }

    public boolean gerenciaConsulta(Consulta consulta) {
        return horarioValidoDoMedico(consulta) && consultas.stream().anyMatch(c -> c == consulta);
    }

    private boolean horarioValidoDoMedico(Consulta consulta) {
        return consulta != null && consulta.getMedico() == medico && !consulta.isHorarioRemovido();
    }

    private void inscreverConsulta(Consulta consulta) {
        if (observadorConsultas != null && horarioValidoDoMedico(consulta)) {
            consulta.adicionarObservador(observadorConsultas);
        }
    }

    private void incluirConsulta(Consulta consulta) {
        consultas.add(consulta);
        inscreverConsulta(consulta);
    }

    public List<Consulta> listarConsultasDoDia(LocalDate data) {
        List<Consulta> consultasDoDia = new ArrayList<>();
        for (Consulta c : consultas) {
            if (c.getData().equals(data)) {
                consultasDoDia.add(c);
            }
        }

        // Opcional: Ordenar para que a tabela não fique bagunçada
        Collections.sort(consultasDoDia, new Comparator<Consulta>() {
            @Override
            public int compare(Consulta c1, Consulta c2) {
                return c1.getDataHoraInicio().compareTo(c2.getDataHoraInicio());
            }
        });

        return consultasDoDia;
    }

    public void marcarConsulta(Consulta consulta, Paciente paciente) throws DadosInvalidosException {
        if (consulta == null || !consultas.contains(consulta) || !consulta.isDisponivel()) {
            throw new DadosInvalidosException("Consulta indisponível para agendamento.");
        }

        consulta.agendar(paciente);
    }

    public void cancelarConsultaNaAgenda(Consulta consulta) {
        if (consulta != null) {
            consulta.cancelarConsulta();
        }
    }

    public List<Consulta> removerHorariosDisponiveis() {
        List<Consulta> removidos = new ArrayList<>();
        consultas.removeIf(consulta -> {
            if (!consulta.isDisponivel()) {
                return false;
            }
            consulta.invalidarHorario();
            removidos.add(consulta);
            return true;
        });
        return removidos;
    }

    public void gerarConsultasProximaSemana() {
        gerarConsultasProximaSemana(LocalDate.now());
    }

    public void gerarConsultasProximaSemana(LocalDate dataReferencia) {
        List<DisponibilidadeDiaSemana> disponibilidades = medico.getDisponibilidadesProximaSemana(dataReferencia);
        if (!disponibilidades.isEmpty()) {
            regenerarGrade(disponibilidades, dataReferencia, 1);
        }
    }

    public void carregarNovaGrade(List<DisponibilidadeDiaSemana> novasDisponibilidades) {
        carregarNovaGrade(novasDisponibilidades, LocalDate.now());
    }

    public void carregarNovaGrade(List<DisponibilidadeDiaSemana> novasDisponibilidades, LocalDate dataReferencia) {
        if (novasDisponibilidades != null && !novasDisponibilidades.isEmpty()) {
            regenerarGrade(novasDisponibilidades, dataReferencia, 4);
        }
    }

    private void regenerarGrade(List<DisponibilidadeDiaSemana> disponibilidades, LocalDate dataReferencia,
            int semanas) {
        LocalDate primeiraSegunda = Medico.calcularProximaSegunda(dataReferencia);
        LocalDate fimExclusivo = primeiraSegunda.plusWeeks(semanas);
        if (!medico.isAtivo()) {
            throw new DadosInvalidosException("O médico está inativo.");
        }

        consultas.removeIf(consulta -> {
            LocalDate data = consulta.getData();
            if (!consulta.isDisponivel() || data.isBefore(primeiraSegunda) || !data.isBefore(fimExclusivo)) {
                return false;
            }
            consulta.invalidarHorario();
            return true;
        });

        for (LocalDate segunda = primeiraSegunda; segunda.isBefore(fimExclusivo); segunda = segunda.plusWeeks(1)) {
            for (DisponibilidadeDiaSemana disponibilidade : disponibilidades) {
                gerarConsultasDoDia(disponibilidade, segunda.with(disponibilidade.getDiaSemana()), dataReferencia);
            }
        }
    }

    private void gerarConsultasDoDia(DisponibilidadeDiaSemana disponibilidade, LocalDate data,
            LocalDate dataReferencia) {
        LocalTime inicio = disponibilidade.getHorarioInicio();
        LocalTime fim = disponibilidade.getHorarioFim();
        Duration duracao = disponibilidade.getDuracaoConsulta();

        while (Duration.between(inicio, fim).compareTo(duracao) >= 0) {
            LocalTime termino = inicio.plus(duracao);
            if (isDataDisponivel(data, inicio, termino)) {
                incluirConsulta(new Consulta(data, inicio, termino, medico, dataReferencia));
            }
            inicio = termino;
        }
    }

    public boolean isDataDisponivel(LocalDate data, LocalTime inicio, LocalTime fim) {
        for (Consulta c : consultas) {
            if (c.getData().equals(data)) {
                // Checa sobreposição de horários
                if (inicio.isBefore(c.getDataHoraFim().toLocalTime()) && fim.isAfter(c.getDataHoraInicio().toLocalTime())) {
                    return false;
                }
            }
        }
        return true;
    }

    // ========================== Notificações ======================== //
    @Override
    public void atualizar(Consulta consulta, EventoConsulta evento) {
        switch (evento) {
            case AGENDAMENTO -> notificarAgendamento();
            case CANCELAMENTO -> notificarCancelamento();
            case FALTA -> notificarFalta();
        }
    }

    public void notificarAgendamento() {
        this.houveAgendamento = true;
    }

    public void notificarCancelamento() {
        this.houveCancelamento = true;
    }

    public void notificarFalta() {
        this.houveFalta = true;
    }

    public List<String> consumirNotificacoes() {
        List<String> avisos = new ArrayList<>();

        if (houveAgendamento) {
            avisos.add("Há novos agendamentos na sua agenda.");
        }

        if (houveCancelamento) {
            avisos.add("Atenção: Algumas consultas foram canceladas.");
        }

        if (houveFalta) {
            avisos.add("Aviso: Houve registro de falta de paciente.");
        }

        // Reset das flags após leitura
        this.houveAgendamento = false;
        this.houveCancelamento = false;
        this.houveFalta = false;

        return avisos;
    }

    public void setMedico(Medico m) {
        // Método usado apenas na desserialização JSON
        // para reconstruir a relação Médico <-> Agenda
        this.medico = m;
    }

}
