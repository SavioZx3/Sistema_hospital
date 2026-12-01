package ufjf.dcc025.hospital.presentation.view.medico;

/*
    Mateus Gomes da Silva Matrícula: 202465565C 
    Marcos José De Oliveira Júnior Matrícula: 202135011 
    Sávio Machado Lima Matrícula: 202435014
*/

import javax.swing.*;
import java.awt.*;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;
import ufjf.dcc025.hospital.domain.usuario.DisponibilidadeDiaSemana;


public class ConfigurarHorarioDiaView extends JDialog {

    private DisponibilidadeDiaSemana resultado;
    private final DayOfWeek dia;

    private JSpinner spInicio;
    private JSpinner spFim;
    private JSpinner spDuracao;

    public ConfigurarHorarioDiaView(Frame owner, DayOfWeek dia) {
        this(owner, dia, null);
    }

    public ConfigurarHorarioDiaView(Frame owner, DayOfWeek dia,
            DisponibilidadeDiaSemana anterior) {
        super(owner, "Configurar " + dia.name(), true);
        this.dia = dia;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new GridLayout(4, 2, 10, 10));
        setSize(300, 220);
        setLocationRelativeTo(owner);

        add(new JLabel("Hora início:"));
        spInicio = criarSpinnerHora();
        add(spInicio);

        add(new JLabel("Hora fim:"));
        spFim = criarSpinnerHora();
        add(spFim);

        add(new JLabel("Duração (min):"));
        spDuracao = new JSpinner(new SpinnerNumberModel(30, 10, 120, 5));
        add(spDuracao);

        if (anterior != null) {
            LocalDate hoje = LocalDate.now();
            ZoneId fuso = ZoneId.systemDefault();
            spInicio.setValue(Date.from(hoje.atTime(anterior.getHorarioInicio()).atZone(fuso).toInstant()));
            spFim.setValue(Date.from(hoje.atTime(anterior.getHorarioFim()).atZone(fuso).toInstant()));
            spDuracao.setValue(Math.toIntExact(anterior.getDuracaoConsulta().toMinutes()));
        }

        JButton btnSalvar = new JButton("Salvar");
        btnSalvar.addActionListener(e -> salvar());
        add(btnSalvar);
    }

    private JSpinner criarSpinnerHora() {
        JSpinner spinner = new JSpinner(new SpinnerDateModel());
        spinner.setEditor(new JSpinner.DateEditor(spinner, "HH:mm"));
        return spinner;
    }

    private void salvar() {
        try {
            LocalTime inicio = LocalTime.parse(
                    new JSpinner.DateEditor(spInicio, "HH:mm")
                            .getFormat().format(spInicio.getValue()));

            LocalTime fim = LocalTime.parse(
                    new JSpinner.DateEditor(spFim, "HH:mm")
                            .getFormat().format(spFim.getValue()));

            int duracao = (int) spDuracao.getValue();

            resultado = new DisponibilidadeDiaSemana(
                    dia, inicio, fim, Duration.ofMinutes(duracao));

            dispose();

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Erro ao configurar horário: " + ex.getMessage());
        }
    }

    public DisponibilidadeDiaSemana getResultado() {
        return resultado;
    }
}
