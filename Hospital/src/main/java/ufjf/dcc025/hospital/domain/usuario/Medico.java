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
import ufjf.dcc025.hospital.application.facade.HospitalFacade;

import ufjf.dcc025.hospital.exception.DadosInvalidosException;
import ufjf.dcc025.hospital.domain.consulta.Agenda;
import ufjf.dcc025.hospital.domain.consulta.Consulta;
import ufjf.dcc025.hospital.domain.usuario.Usuario;
import ufjf.dcc025.hospital.domain.usuario.Paciente;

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

    public void desativar() {
        this.ativo = false;
    }

    public void ativar() {
        this.ativo = true;
    }

    // Disponibilidade
    public void atualizarDisponibilidadeSemanal(List<DisponibilidadeDiaSemana> novaDisponibilidade) {
        validarDisponibilidadeSemanal(novaDisponibilidade);
        LocalDate proximaVigencia = calcularProximaSegunda();

        List<DisponibilidadeDiaSemana> paraRemover = new ArrayList<>();
        for (DisponibilidadeDiaSemana d : disponibilidadeSemanal) {
            if (d.getDataInicioVigencia() != null && d.getDataInicioVigencia().equals(proximaVigencia)) {
                paraRemover.add(d);
            }
        }
        disponibilidadeSemanal.removeAll(paraRemover);

        for (DisponibilidadeDiaSemana d : novaDisponibilidade) {
            d.definirDataInicioVigencia(proximaVigencia);
            disponibilidadeSemanal.add(d);
        }
    }

    public List<DisponibilidadeDiaSemana> getDisponibilidadesProximaSemana() {
        LocalDate proximaSegunda = calcularProximaSegunda();
        List<DisponibilidadeDiaSemana> resultado = new ArrayList<>();
        for (DisponibilidadeDiaSemana d : disponibilidadeSemanal) {
            if (d.getDataInicioVigencia() != null && d.getDataInicioVigencia().equals(proximaSegunda)) {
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

    private LocalDate calcularProximaSegunda() {
        return LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
    }

    // Ações Médicas
   public void realizarAtendimento(Consulta consulta, HospitalFacade hospital) {
    Paciente p = consulta.getPaciente();
    if (p == null) return;

    // 1. Se o médico gerou atestado na consulta, joga pro histórico do paciente
    if (consulta.getAtestado() != null) {
        p.getHistorico().adicionaAtestado(consulta.getAtestado());
    }

    // 2. Se gerou receita, joga pro histórico
    if (consulta.getReceita() != null) {
        p.getHistorico().adicionaReceita(consulta.getReceita());
    }

    // 3. Se gerou exame, joga pro histórico
    if (consulta.getExame() != null) {
        p.getHistorico().adicionaExame(consulta.getExame());
    }

    // 4. Finaliza o status da consulta
    consulta.marcarConcluida();

    // 5. SALVA NO JSON
    hospital.salvarAlteracoes();
}

    @Override
    public String toString() {
        return " Dr(a). " + nome + " (" + especialidade + ")";
    }
}
