package ufjf.dcc025.hospital.domain.usuario;
/*
        Mateus Gomes da Silva Matrícula: 202465565C 
        Marcos José De Oliveira Júnior Matrícula: 202135011 
        Sávio Machado Lima Matrícula: 202435014
 */
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import ufjf.dcc025.hospital.exception.DadosInvalidosException;
import ufjf.dcc025.hospital.domain.consulta.Agenda;
import ufjf.dcc025.hospital.domain.consulta.Consulta;

public class Medico extends Usuario {

    private Especialidade especialidade;
    private boolean ativo;
    private final Agenda agenda;
    private List<DisponibilidadeDiaSemana> disponibilidadeSemanal;

    public Medico(String nome, String cpf, String email, String senha, Especialidade especialidade) throws DadosInvalidosException {
        super(nome, cpf, email, senha);
        if (especialidade == null) {
            throw new DadosInvalidosException("A especialidade do medico não pode ser vazia");
        }
        this.especialidade = especialidade;
        this.ativo = true;
        this.agenda = new Agenda(this);
        this.disponibilidadeSemanal = new ArrayList<>();
    }

    // Getters e Setters
    @Override
    public String getTipo() {
        return "Médico";
    }

    public Agenda getAgenda() {
        return this.agenda;
    }

    public Especialidade getEspecialidade() {
        return especialidade;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public List<Consulta> desativar() {
        if (!ativo) {
            return List.of();
        }
        if (agenda.getConsultas().stream().anyMatch(c -> c.isAgendada() || c.isEmAndamento())) {
            throw new DadosInvalidosException(
                    "Não é possível desativar um médico com consultas agendadas ou em andamento.");
        }

        List<Consulta> horariosRemovidos = agenda.removerHorariosDisponiveis();
        disponibilidadeSemanal.clear();
        ativo = false;
        return horariosRemovidos;
    }

    public void ativar() {
        this.ativo = true;
    }

    // Disponibilidade
    public void atualizarDisponibilidadeSemanal(List<DisponibilidadeDiaSemana> novaDisponibilidade) {
        atualizarDisponibilidadeSemanal(novaDisponibilidade, LocalDate.now());
    }

    public void atualizarDisponibilidadeSemanal(List<DisponibilidadeDiaSemana> novaDisponibilidade,
            LocalDate dataReferencia) {
        if (!isAtivo()) {
            throw new DadosInvalidosException("O médico está inativo.");
        }
        validarDisponibilidadeSemanal(novaDisponibilidade);
        LocalDate proximaVigencia = calcularProximaSegunda(dataReferencia);

        List<DisponibilidadeDiaSemana> disponibilidadeDaVigencia = new ArrayList<>();
        for (DisponibilidadeDiaSemana d : novaDisponibilidade) {
            DisponibilidadeDiaSemana disponibilidade = new DisponibilidadeDiaSemana(
                    d.getDiaSemana(), d.getHorarioInicio(), d.getHorarioFim(), d.getDuracaoConsulta());
            disponibilidade.definirDataInicioVigencia(proximaVigencia);
            disponibilidadeDaVigencia.add(disponibilidade);
        }

        disponibilidadeSemanal.removeIf(d -> proximaVigencia.equals(d.getDataInicioVigencia()));
        disponibilidadeSemanal.addAll(disponibilidadeDaVigencia);
    }

    public List<DisponibilidadeDiaSemana> getDisponibilidadesProximaSemana() {
        return getDisponibilidadesProximaSemana(LocalDate.now());
    }

    public List<DisponibilidadeDiaSemana> getDisponibilidadesProximaSemana(LocalDate dataReferencia) {
        LocalDate proximaSegunda = calcularProximaSegunda(dataReferencia);
        List<DisponibilidadeDiaSemana> resultado = new ArrayList<>();
        for (DisponibilidadeDiaSemana d : disponibilidadeSemanal) {
            if (proximaSegunda.equals(d.getDataInicioVigencia())) {
                resultado.add(d);
            }
        }
        return resultado;
    }

    private void validarDisponibilidadeSemanal(List<DisponibilidadeDiaSemana> lista) {
        if (lista == null || lista.isEmpty()) {
            throw new IllegalArgumentException("Disponibilidade inválida");
        }

        Set<DayOfWeek> diasUsados = new HashSet<>();
        Duration cargaHorariaTotal = Duration.ZERO;

        for (DisponibilidadeDiaSemana d : lista) {
            if (!diasUsados.add(d.getDiaSemana())) {
                throw new IllegalArgumentException("Dia duplicado: " + d.getDiaSemana());
            }

            if (!d.getHorarioInicio().isBefore(d.getHorarioFim())) {
                throw new IllegalArgumentException("Horário inválido em " + d.getDiaSemana());
            }

            Duration intervalo = Duration.between(d.getHorarioInicio(), d.getHorarioFim());
            if (intervalo.compareTo(d.getDuracaoConsulta()) < 0) {
                throw new IllegalArgumentException("Duração da consulta não cabe no horário em " + d.getDiaSemana());
            }
            cargaHorariaTotal = cargaHorariaTotal.plus(intervalo);
        }

        if (cargaHorariaTotal.compareTo(Duration.ofHours(8)) < 0) {
            throw new IllegalArgumentException("Carga horária semanal mínima de 8h não atingida");
        }
    }

    public static LocalDate calcularProximaSegunda(LocalDate dataReferencia) {
        return dataReferencia.with(TemporalAdjusters.next(DayOfWeek.MONDAY));
    }

    @Override
    public String toString() {
        return " Dr(a). " + nome + " (" + especialidade + ")";
    }
}
