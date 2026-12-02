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
import ufjf.dcc025.hospital.domain.notificacao.NotificacaoObserver;
import ufjf.dcc025.hospital.presentation.view.notificacao.NotificacoesView;

public class MedicoInterface extends BaseView implements NotificacaoObserver {

    private final Medico medico;
    private AgendaMedicoView agendaView;
    private final JButton btnNotificacoes = new JButton();
    private NotificacoesView notificacoesView;
    private boolean observandoNotificacoes;

    public MedicoInterface(HospitalFacade hospital, Medico medico) {
        super(hospital, "Módulo Médico");
        this.medico = medico;

        setLayout(new BorderLayout());

        add(criarTopoMedico(), BorderLayout.NORTH);
        criarAbas();
        criarRodape();
        hospital.adicionarObservadorNotificacoes(medico.getCpf(), this);
        observandoNotificacoes = true;
        atualizarContador();
        setVisible(true);
    }

    private void atualizarContador() {
        if (observandoNotificacoes) {
            long quantidade = hospital.contarNotificacoesNaoLidas(medico.getCpf());
            btnNotificacoes.setText("Notificações (" + quantidade + ")");
        }
    }

    @Override
    public void atualizar(String cpfDestinatario) {
        if (SwingUtilities.isEventDispatchThread()) {
            atualizarContador();
        } else {
            SwingUtilities.invokeLater(this::atualizarContador);
        }
    }

    private void abrirNotificacoes() {
        if (notificacoesView == null || !notificacoesView.isDisplayable()) {
            notificacoesView = new NotificacoesView(this, hospital, medico.getCpf());
        }
        notificacoesView.setVisible(true);
        notificacoesView.toFront();
    }

    @Override
    public void dispose() {
        if (observandoNotificacoes) {
            observandoNotificacoes = false;
            hospital.removerObservadorNotificacoes(medico.getCpf(), this);
        }
        if (notificacoesView != null) {
            notificacoesView.dispose();
            notificacoesView = null;
        }
        super.dispose();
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
        btnNotificacoes.addActionListener(e -> abrirNotificacoes());
        acoes.add(btnNotificacoes);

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
