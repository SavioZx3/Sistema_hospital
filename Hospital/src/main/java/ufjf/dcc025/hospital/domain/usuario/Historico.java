package ufjf.dcc025.hospital.domain.usuario;
/*
        Mateus Gomes da Silva Matrícula: 202465565C 
        Marcos José De Oliveira Júnior Matrícula: 202135011 
        Sávio Machado Lima Matrícula: 202435014
 */
import java.util.ArrayList;
import java.util.List;
import java.time.format.DateTimeFormatter;
import ufjf.dcc025.hospital.domain.consulta.Consulta;
import ufjf.dcc025.hospital.domain.documento.Exame;
import ufjf.dcc025.hospital.domain.documento.Atestado;
import ufjf.dcc025.hospital.domain.documento.Receita;

public class Historico {

    private final List<Consulta> consultas;
    private final List<Exame> exames;
    private final List<Atestado> atestados;
    private final List<Receita> receitas;

    public Historico() {
        this.consultas = new ArrayList<>();
        this.exames = new ArrayList<>();
        this.atestados = new ArrayList<>();
        this.receitas = new ArrayList<>();
    }

    // Métodos para Adicionar
    public void adicionaConsulta(Consulta consulta) {
        if (consulta != null && consulta.isRealizada()
                && consultas.stream().noneMatch(c -> c != null && c.isRealizada()
                        && c.mesmoAtendimento(consulta))) {
            this.consultas.add(consulta);
        }
    }

    public void removerAgendamentoCancelado(Consulta consulta) {
        // Somente o agendamento legado que está sendo cancelado.
        consultas.removeIf(c -> c != null && c.isAgendada() && c.mesmoAtendimento(consulta));
    }

    public void reconstruirConsultas(List<Medico> medicos, List<Paciente> pacientes) {
        for (Consulta consulta : consultas) {
            if (consulta != null) {
                consulta.reconstruirReferencias(medicos, pacientes);
            }
        }
    }

    public void adicionaExame(Exame exame) {
        if (exame != null) {
            this.exames.add(exame);
        }
    }

    public void adicionaAtestado(Atestado atestado) {
        if (atestado != null) {
            this.atestados.add(atestado);
        }
    }

    public void adicionaReceita(Receita receita) {
        if (receita != null) {
            this.receitas.add(receita);
        }
    }

    // Getters retornando cópias para segurança
    public List<Consulta> getConsultas() {
        List<Consulta> realizadas = new ArrayList<>();
        for (Consulta consulta : consultas) {
            if (consulta != null && consulta.isRealizada()) {
                realizadas.add(consulta);
            }
        }
        return realizadas;
    }

    public List<Exame> getExames() {
        return new ArrayList<>(this.exames);
    }

    public List<Atestado> getAtestados() {
        return new ArrayList<>(this.atestados);
    }

    public List<Receita> getReceitas() {
        return new ArrayList<>(this.receitas);
    }

    @Override
    public String toString() {
        List<Consulta> realizadas = getConsultas();
        if (realizadas.isEmpty() && exames.isEmpty() && atestados.isEmpty() && receitas.isEmpty()) {
            return "Nenhum registro encontrado no histórico.";
        }

        StringBuilder sb = new StringBuilder();
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy");

        sb.append("=== HISTÓRICO CLÍNICO ===\n\n");

        // Adicionando as Consultas (Importante para ver quem atendeu e quando)
        if (!realizadas.isEmpty()) {
            sb.append("--- CONSULTAS REALIZADAS ---\n");
            for (Consulta c : realizadas) {
                sb.append(String.format("- %s | Médico: %s | Status: %s\n",
                        c.getData().format(dtf),
                        c.getMedico().getNome(),
                        c.getStatus()));
            }
            sb.append("\n");
        }

        if (!atestados.isEmpty()) {
            sb.append("--- ATESTADOS ---\n");
            for (Atestado a : atestados) {
                sb.append(String.format("- Data: %s | Dias: %d\n", a.getDataEmissao().format(dtf), a.getDiasAfastamento()));
            }
            sb.append("\n");
        }

        if (!receitas.isEmpty()) {
            sb.append("--- RECEITAS ---\n");
            for (Receita r : receitas) {
                sb.append(r.toString());
            }
        }

        if (!exames.isEmpty()) {
            sb.append("\n--- EXAMES ---\n");
            for (Exame e : exames) {
                sb.append(e.toString()).append("\n\n");
            }
        }

        return sb.toString();
    }

}
