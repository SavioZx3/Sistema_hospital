package ufjf.dcc025.hospital.presentation.view.medico;

/*
    Mateus Gomes da Silva Matrícula: 202465565C 
    Marcos José De Oliveira Júnior Matrícula: 202135011 
    Sávio Machado Lima Matrícula: 202435014
*/

import javax.swing.*;
import java.awt.*;
import ufjf.dcc025.hospital.application.facade.HospitalFacade;
import ufjf.dcc025.hospital.presentation.view.BaseView;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import java.io.UncheckedIOException;
import java.util.stream.Collectors;
import ufjf.dcc025.hospital.domain.notificacao.Notificacao;

public class MedicoInterface extends BaseView {

    private final Medico medico;
    private AgendaMedicoView agendaView;

    public MedicoInterface(HospitalFacade hospital, Medico medico) {
        super(hospital, "Módulo Médico");
        this.medico = medico;

        setLayout(new BorderLayout());

        add(criarTopoMedico(), BorderLayout.NORTH);
        criarAbas();
        criarRodape();           
        setVisible(true);

        exibirNotificacoesMedico();

    }

    private void exibirNotificacoesMedico() {
        String cpf = medico.getCpf();
        var pendentes = hospital.listarNotificacoesNaoLidas(cpf);
        if (pendentes.isEmpty()) {
            return;
        }

        String mensagens = pendentes.stream().map(Notificacao::getMensagem)
                .collect(Collectors.joining("\n\n"));
        JTextArea texto = new JTextArea(mensagens, Math.min(pendentes.size() * 3, 12), 48);
        texto.setEditable(false);
        texto.setLineWrap(true);
        texto.setWrapStyleWord(true);
        texto.setCaretPosition(0);
        JOptionPane.showMessageDialog(this, new JScrollPane(texto), "Notificações", JOptionPane.INFORMATION_MESSAGE);

        try {
            hospital.marcarNotificacoesComoLidas(cpf, pendentes.stream().map(Notificacao::getId).toList());
        } catch (UncheckedIOException e) {
            mostrarErro(e);
        }
    }

    // ======================= TOPO =======================

    private JPanel criarTopoMedico() {
        JPanel topo = criarTopo("Dr(a). " + medico.getNome());

        JLabel especialidade = new JLabel(
                "Especialidade: " + medico.getEspecialidade()
        );
        especialidade.setForeground(Color.WHITE);

        JButton btnConfigAgenda = new JButton("Configurar Agenda");
        btnConfigAgenda.addActionListener(e -> {
            ConfigurarAgendaView view =
                    new ConfigurarAgendaView(this, medico, hospital);
            view.setVisible(true);

            // sincroniza agenda após fechar
            agendaView.atualizar();
        });

        JPanel acoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        acoes.setOpaque(false);
        acoes.add(especialidade);
        acoes.add(btnConfigAgenda);

        topo.add(acoes, BorderLayout.CENTER);
        return topo;
    }

    // ======================= ABAS =======================

    private void criarAbas() {
        JTabbedPane abas = new JTabbedPane();

        VisitasMedicoView visitasView =
                new VisitasMedicoView(hospital, medico);

        agendaView = new AgendaMedicoView(medico, visitasView, hospital);

        abas.addTab("Consultas", agendaView);
        abas.addTab("Visitas / Internação", visitasView);

        add(abas, BorderLayout.CENTER);
    }


    // ======================= RODAPÉ =======================

    private void criarRodape() {
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT));
        footer.setBorder(BorderFactory.createEtchedBorder());
        footer.add(new JLabel("Status: Médico ativo"));
        add(footer, BorderLayout.SOUTH);
    }

    // ======================= LOGOUT =======================
}
