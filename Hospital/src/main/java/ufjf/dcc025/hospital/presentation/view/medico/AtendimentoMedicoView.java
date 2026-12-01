package ufjf.dcc025.hospital.presentation.view.medico;

/*
    Mateus Gomes da Silva Matrícula: 202465565C 
    Marcos José De Oliveira Júnior Matrícula: 202135011 
    Sávio Machado Lima Matrícula: 202435014
*/


import javax.swing.*;
import java.awt.*;
import java.io.UncheckedIOException;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;

import ufjf.dcc025.hospital.application.facade.HospitalFacade;
import ufjf.dcc025.hospital.domain.consulta.Consulta;
import ufjf.dcc025.hospital.domain.usuario.Paciente;
import ufjf.dcc025.hospital.domain.usuario.StatusVisita;

public class AtendimentoMedicoView extends JDialog {

    private final Consulta consulta;
    private final Runnable onFinalizar;
    private final HospitalFacade hospital;

    private JTextField txtDiasAtestado;
    private JButton btnInternacao;
    private JButton btnStatusVisita;

    public AtendimentoMedicoView(
            Window parent,
            Consulta consulta,
            HospitalFacade hospital,
            Runnable onFinalizar
    ) {
        super(parent, "Prontuário: " + consulta.getPaciente().getNome(),
                ModalityType.APPLICATION_MODAL);

        this.consulta = consulta;
        this.hospital = hospital;
        this.onFinalizar = onFinalizar;

        setSize(520, 580);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout(10, 10));

        criarFormulario();
    }

    // ======================= FORMULÁRIO =======================
    private void criarFormulario() {
        JPanel container = new JPanel();
        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        container.add(new JLabel("Receita:"));
        JButton btnEmitirReceita = new JButton("EMITIR RECEITA");
        btnEmitirReceita.setFont(new Font("Arial", Font.BOLD, 13));
        btnEmitirReceita.setBackground(new Color(155, 89, 182));
        btnEmitirReceita.setForeground(Color.WHITE);
        btnEmitirReceita.addActionListener(e -> emitirReceita());
        container.add(btnEmitirReceita);


        txtDiasAtestado = criarCampo(container, "Dias de Atestado:", "0");
        container.add(new JLabel("Atestado:"));
        JButton btnEmitirAtestado = new JButton("EMITIR ATESTADO");
        btnEmitirAtestado.setFont(new Font("Arial", Font.BOLD, 13));
        btnEmitirAtestado.setBackground(new Color(241, 196, 15));
        btnEmitirAtestado.setForeground(Color.BLACK);
        btnEmitirAtestado.addActionListener(e -> emitirAtestado());
        container.add(btnEmitirAtestado);


        container.add(new JLabel("Exames:"));
        JButton btnEmitirExame = new JButton("EMITIR EXAME");
        btnEmitirExame.setFont(new Font("Arial", Font.BOLD, 13));
        btnEmitirExame.setBackground(new Color(52, 152, 219));
        btnEmitirExame.setForeground(Color.WHITE);
        btnEmitirExame.addActionListener(e -> emitirExame());
        container.add(btnEmitirExame);


        container.add(Box.createVerticalStrut(20));

        btnInternacao = new JButton();
        atualizarBotaoInternacao();
        btnInternacao.addActionListener(e -> alternarInternacao());
        container.add(btnInternacao);

        JButton btnFinalizar = new JButton("FINALIZAR ATENDIMENTO");
        btnFinalizar.setFont(new Font("Arial", Font.BOLD, 14));
        btnFinalizar.setBackground(new Color(39, 174, 96));
        btnFinalizar.setForeground(Color.WHITE);
        btnFinalizar.addActionListener(e -> concluir());

        btnStatusVisita = new JButton();
        atualizarBotaoVisita(btnStatusVisita);

        btnStatusVisita.addActionListener(e -> alternarStatusVisita());

        container.add(Box.createVerticalStrut(10));
        container.add(btnStatusVisita);


        add(container, BorderLayout.CENTER);
        add(btnFinalizar, BorderLayout.SOUTH);
    }

    private void alternarStatusVisita() {
        try {
            hospital.alternarStatusVisita(consulta.getPaciente());
        } catch (DadosInvalidosException | IllegalStateException | UncheckedIOException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
        }
        atualizarBotaoVisita(btnStatusVisita);
    }

    private void atualizarBotaoVisita(JButton botao) {
        boolean internado = consulta.getPaciente().isInternado();

        if (!internado) {
            botao.setText("CONTROLE DE VISITAS (Disponível apenas se internado)");
            botao.setEnabled(false);
            botao.setBackground(Color.LIGHT_GRAY);
            botao.setForeground(Color.BLACK);
            return;
        }

        StatusVisita status = consulta.getPaciente().getStatusVisita();

        botao.setEnabled(true);
        botao.setText(
                status == StatusVisita.APTO
                        ? "VISITAS PERMITIDAS (Bloquear)"
                        : "VISITAS BLOQUEADAS (Permitir)"
        );

        botao.setBackground(
                status == StatusVisita.APTO
                        ? new Color(39, 174, 96)
                        : new Color(192, 57, 43)
        );
        botao.setForeground(Color.WHITE);
    }


    private JTextField criarCampo(JPanel p, String rotulo, String valor) {
        p.add(new JLabel(rotulo));
        JTextField campo = new JTextField(valor);
        campo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        p.add(campo);
        p.add(Box.createVerticalStrut(10));
        return campo;
    }

    private void emitirReceita() {
        try {
            hospital.emitirReceita(consulta);
            JOptionPane.showMessageDialog(
                    this,
                    "Receita emitida com sucesso!",
                    "Sucesso",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Erro",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void emitirAtestado() {
        try {
            int dias = Integer.parseInt(txtDiasAtestado.getText());
            hospital.emitirAtestado(consulta, dias);
            JOptionPane.showMessageDialog(
                    this,
                    "Atestado emitido por " + dias + " dias.",
                    "Sucesso",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Quantidade de dias inválida. Use apenas números.",
                    "Erro", JOptionPane.ERROR_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void emitirExame() {
        try {
            hospital.emitirExame(consulta);
            JOptionPane.showMessageDialog(
                    this,
                    "Exame emitido com sucesso!",
                    "Sucesso",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Erro",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }


    // ======================= INTERNAÇÃO =======================
    private void alternarInternacao() {
        Paciente paciente = consulta.getPaciente();
        try {
            if (paciente.isInternado()) {
                hospital.darAlta(paciente);
            } else {
                hospital.internar(paciente);
            }
        } catch (DadosInvalidosException | IllegalStateException | UncheckedIOException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
        }
        atualizarBotaoInternacao();
        atualizarBotaoVisita(btnStatusVisita);
    }

    private void atualizarBotaoInternacao() {
        boolean internado = consulta.getPaciente().isInternado();

        btnInternacao.setText(
                internado ? "PACIENTE INTERNADO (Dar Alta)"
                        : "PACIENTE EM ALTA (Internar)"
        );

        btnInternacao.setBackground(
                internado ? new Color(231, 76, 60)
                        : new Color(189, 195, 199)
        );
        btnInternacao.setForeground(Color.WHITE);
    }

    // ======================= FINALIZAÇÃO =======================
    private void concluir() {
        try {
            hospital.concluirAtendimento(consulta);

            if (onFinalizar != null) {
                onFinalizar.run();
            }

            JOptionPane.showMessageDialog(this, "Atendimento finalizado e salvo com sucesso!");
            dispose();

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Erro ao finalizar: " + e.getMessage());
        }
    }
}

