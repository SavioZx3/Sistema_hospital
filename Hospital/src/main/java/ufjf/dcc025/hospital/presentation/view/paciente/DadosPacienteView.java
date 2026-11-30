package ufjf.dcc025.hospital.presentation.view.paciente;
/*
    Mateus Gomes da Silva Matrícula: 202465565C 
    Marcos José De Oliveira Júnior Matrícula: 202135011 
    Sávio Machado Lima Matrícula: 202435014
*/

import javax.swing.*;
import java.awt.*;
import ufjf.dcc025.hospital.application.facade.HospitalFacade;
import ufjf.dcc025.hospital.presentation.view.BaseView;
import ufjf.dcc025.hospital.domain.usuario.Paciente;

public class DadosPacienteView extends BaseView {

    private Paciente paciente;

    public DadosPacienteView(Paciente paciente, HospitalFacade hospital) {
        
       super(hospital, "Prontuário e Dados - " + paciente.getNome());
       this.paciente = paciente;

        setSize(500, 600);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        // Criar componentes
        add(criarCabecalho(), BorderLayout.NORTH);
        
        // Painel central com abas para organizar melhor
        JTabbedPane abas = new JTabbedPane();
        abas.addTab("Dados Pessoais", criarPainelDados());
        abas.addTab("Situação Hospitalar", criarPainelStatus());
        
        add(abas, BorderLayout.CENTER);
        add(criarRodape(), BorderLayout.SOUTH);

        setVisible(true);
    }

    private JPanel criarCabecalho() {
        JPanel painel = new JPanel(new GridLayout(2, 1));
        JLabel titulo = new JLabel("Ficha do Paciente", SwingConstants.CENTER);
        titulo.setFont(new Font("Arial", Font.BOLD, 20));
        
        JLabel subTitulo = new JLabel(paciente.getNome() + " | CPF: " + paciente.getCpf(), SwingConstants.CENTER);
        
        painel.add(titulo);
        painel.add(subTitulo);
        painel.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));
        return painel;
    }

    private JPanel criarPainelDados() {
        JPanel painel = new JPanel(new GridLayout(5, 2, 10, 15));
        painel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

        painel.add(new JLabel("Telefone:"));
        JTextField txtTel = new JTextField(paciente.getTelefone());
        txtTel.setEditable(false); 
        painel.add(txtTel);

        painel.add(new JLabel("E-mail:"));
        JTextField txtEmail = new JTextField(paciente.getEnderecoEmail());
        txtEmail.setEditable(false);
        painel.add(txtEmail);

        painel.add(new JLabel("Endereço:"));
        JTextField txtEnd = new JTextField(paciente.getEndereco().getRua());
        txtEnd.setEditable(false);
        painel.add(txtEnd);

        return painel;
    }

    private JPanel criarPainelStatus() {
        JPanel painel = new JPanel(new GridLayout(4, 1, 10, 10));
        painel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

        // Mostra o Status de Internação atual
        JLabel lblInternacao = new JLabel(" Status Internação: " + paciente.getStatusInternacao().getDescricao());
        lblInternacao.setForeground(new Color(41, 128, 185));
        
        // Mostra o Status de Visita atual
        JLabel lblVisita = new JLabel(" Status Visita: " + paciente.getStatusVisita().getDescricao());
        
        // Botão para ver Histórico (Conectando com a classe Historico que configuramos)
        JButton btnVerHistorico = new JButton(" Ver Histórico Clínico (Receitas/Exames)");
        
        btnVerHistorico.addActionListener(e -> {
            new HistoricoPacienteView(this, paciente).setVisible(true);
        });

        painel.add(lblInternacao);
        painel.add(lblVisita);
        painel.add(new JSeparator());
        painel.add(btnVerHistorico);

        return painel;
    }

    private JPanel criarRodape() {
        JPanel painel = new JPanel();
        JButton btnFechar = new JButton("Fechar");
        btnFechar.addActionListener(e -> dispose());
        painel.add(btnFechar);
        return painel;
    }
}