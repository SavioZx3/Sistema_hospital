package ufjf.dcc025.hospital.presentation.view.medico;

/*
    Mateus Gomes da Silva Matrícula: 202465565C 
    Marcos José De Oliveira Júnior Matrícula: 202135011 
    Sávio Machado Lima Matrícula: 202435014
*/

import javax.swing.*;
import javax.swing.text.DefaultFormatterFactory;
import javax.swing.text.NumberFormatter;
import java.awt.*;
import java.text.ParseException;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;
import ufjf.dcc025.hospital.domain.usuario.DisponibilidadeDiaSemana;


public class ConfigurarHorarioDiaView extends JDialog {

    private static final int DURACAO_MINIMA = 10;
    private static final int DURACAO_MAXIMA = 120;
    private static final String DURACAO_INVALIDA =
            "A duração da consulta deve ser um número inteiro entre 10 e 120 minutos.";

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
        spDuracao = criarSpinnerDuracao();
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

    static JSpinner criarSpinnerDuracao() {
        JSpinner spinner = new JSpinner(new SpinnerNumberModel(30, DURACAO_MINIMA, DURACAO_MAXIMA, 5));
        JFormattedTextField campo = ((JSpinner.NumberEditor) spinner.getEditor()).getTextField();
        campo.setFormatterFactory(new DefaultFormatterFactory(new NumberFormatter() {
            @Override
            public Object stringToValue(String texto) throws ParseException {
                if (texto.matches("[0-9]+")) {
                    try {
                        int minutos = Integer.parseInt(texto);
                        if (minutos >= DURACAO_MINIMA && minutos <= DURACAO_MAXIMA) {
                            return minutos;
                        }
                    } catch (NumberFormatException ex) {
                        throw new ParseException(DURACAO_INVALIDA, 0);
                    }
                }
                throw new ParseException(DURACAO_INVALIDA, 0);
            }
        }));
        // Salvar precisa validar o texto digitado, mesmo após o campo perder o foco.
        campo.setFocusLostBehavior(JFormattedTextField.PERSIST);
        return spinner;
    }

    private void salvar() {
        try {
            spDuracao.commitEdit();
            int duracao = (int) spDuracao.getValue();
            LocalTime inicio = LocalTime.parse(
                    new JSpinner.DateEditor(spInicio, "HH:mm")
                            .getFormat().format(spInicio.getValue()));

            LocalTime fim = LocalTime.parse(
                    new JSpinner.DateEditor(spFim, "HH:mm")
                            .getFormat().format(spFim.getValue()));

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
