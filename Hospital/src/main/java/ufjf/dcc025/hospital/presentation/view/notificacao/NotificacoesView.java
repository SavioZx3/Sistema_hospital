package ufjf.dcc025.hospital.presentation.view.notificacao;

import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Point;
import java.awt.Window;
import java.io.UncheckedIOException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import ufjf.dcc025.hospital.application.facade.HospitalFacade;
import ufjf.dcc025.hospital.domain.notificacao.Notificacao;
import ufjf.dcc025.hospital.domain.notificacao.NotificacaoObserver;

public final class NotificacoesView extends JDialog implements NotificacaoObserver {

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");

    private final HospitalFacade hospital;
    private final String cpf;
    private final JComboBox<String> filtro = new JComboBox<>(new String[]{"Todas", "Não lidas"});
    private final JLabel contador = new JLabel();
    private final JLabel estadoVazio = new JLabel();
    private final JButton marcarSelecionada = new JButton("Marcar como lida");
    private final JButton marcarTodas = new JButton("Marcar todas como lidas");
    private final JTextArea mensagem = new JTextArea(2, 40);
    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"Tipo", "Mensagem", "Data e hora", "Estado"}, 0) {
        @Override
        public boolean isCellEditable(int linha, int coluna) {
            return false;
        }
    };
    private final JTable tabela = new JTable(modelo);
    private final JScrollPane rolagem = new JScrollPane(tabela);
    private List<Notificacao> exibidas = List.of();
    private boolean observando;

    public NotificacoesView(Window proprietaria, HospitalFacade hospital, String cpf) {
        super(proprietaria, "Central de notificações", Dialog.ModalityType.MODELESS);
        this.hospital = hospital;
        this.cpf = cpf;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        montarInterface();
        setSize(780, 460);
        setMinimumSize(new Dimension(580, 350));
        setLocationRelativeTo(proprietaria);

        hospital.adicionarObservadorNotificacoes(cpf, this);
        observando = true;
        atualizarHistorico();
    }

    private void montarInterface() {
        JPanel painel = new JPanel(new BorderLayout(0, 8));
        painel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setContentPane(painel);

        JPanel topo = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JLabel rotuloFiltro = new JLabel("Mostrar:");
        rotuloFiltro.setLabelFor(filtro);
        topo.add(rotuloFiltro);
        topo.add(filtro);
        topo.add(contador);
        painel.add(topo, BorderLayout.NORTH);

        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabela.setRowHeight(24);
        tabela.getTableHeader().setReorderingAllowed(false);
        tabela.getColumnModel().getColumn(0).setPreferredWidth(110);
        tabela.getColumnModel().getColumn(1).setPreferredWidth(360);
        tabela.getColumnModel().getColumn(2).setPreferredWidth(135);
        tabela.getColumnModel().getColumn(3).setPreferredWidth(80);

        JPanel historico = new JPanel(new BorderLayout());
        historico.add(rolagem, BorderLayout.CENTER);
        historico.add(estadoVazio, BorderLayout.SOUTH);
        painel.add(historico, BorderLayout.CENTER);

        mensagem.setEditable(false);
        mensagem.setLineWrap(true);
        mensagem.setWrapStyleWord(true);
        mensagem.getAccessibleContext().setAccessibleName("Mensagem selecionada");
        JPanel rodape = new JPanel(new BorderLayout());
        JScrollPane detalhe = new JScrollPane(mensagem);
        detalhe.setBorder(BorderFactory.createTitledBorder("Mensagem selecionada"));
        rodape.add(detalhe, BorderLayout.CENTER);
        JPanel acoes = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        acoes.add(marcarSelecionada);
        acoes.add(marcarTodas);
        rodape.add(acoes, BorderLayout.SOUTH);
        painel.add(rodape, BorderLayout.SOUTH);

        filtro.addActionListener(e -> atualizarHistorico());
        tabela.getSelectionModel().addListSelectionListener(e -> atualizarSelecao());
        marcarSelecionada.addActionListener(e -> marcarSelecionadaComoLida());
        marcarTodas.addActionListener(e -> {
            try {
                hospital.marcarTodasNotificacoesComoLidas(cpf);
            } catch (UncheckedIOException erro) {
                mostrarErro(erro);
            }
        });
    }

    @Override
    public void atualizar(String cpfDestinatario) {
        if (SwingUtilities.isEventDispatchThread()) {
            atualizarHistorico();
        } else {
            SwingUtilities.invokeLater(this::atualizarHistorico);
        }
    }

    private void atualizarHistorico() {
        if (!observando) {
            return;
        }
        boolean naoLidas = filtro.getSelectedIndex() == 1;
        Notificacao selecionada = notificacaoSelecionada();
        UUID idSelecionado = selecionada == null ? null : selecionada.getId();
        Point posicao = rolagem.getViewport().getViewPosition();

        exibidas = naoLidas ? hospital.listarNotificacoesNaoLidas(cpf) : hospital.listarNotificacoes(cpf);
        tabela.clearSelection();
        modelo.setRowCount(0);
        int linhaSelecionada = -1;
        for (int i = 0; i < exibidas.size(); i++) {
            Notificacao notificacao = exibidas.get(i);
            String tipo = switch (notificacao.getTipo()) {
                case AGENDAMENTO -> "Agendamento";
                case CANCELAMENTO -> "Cancelamento";
                case FALTA -> "Falta";
            };
            modelo.addRow(new Object[]{tipo, notificacao.getMensagem(),
                    notificacao.getDataHora().format(FORMATO_DATA), notificacao.isLida() ? "Lida" : "Não lida"});
            if (notificacao.getId().equals(idSelecionado)) {
                linhaSelecionada = i;
            }
        }
        if (linhaSelecionada >= 0) {
            tabela.setRowSelectionInterval(linhaSelecionada, linhaSelecionada);
        }
        int limiteRolagem = Math.max(0, tabela.getPreferredSize().height - rolagem.getViewport().getExtentSize().height);
        rolagem.getViewport().setViewPosition(new Point(posicao.x, Math.min(posicao.y, limiteRolagem)));

        long pendentes = hospital.contarNotificacoesNaoLidas(cpf);
        contador.setText("Não lidas: " + pendentes);
        estadoVazio.setText(naoLidas ? "Você não possui notificações não lidas." : "Nenhuma notificação encontrada.");
        estadoVazio.setVisible(exibidas.isEmpty());
        marcarTodas.setEnabled(pendentes > 0);
        atualizarSelecao();
    }

    private Notificacao notificacaoSelecionada() {
        int linha = tabela.getSelectedRow();
        return linha >= 0 && linha < exibidas.size() ? exibidas.get(linha) : null;
    }

    private void atualizarSelecao() {
        Notificacao selecionada = notificacaoSelecionada();
        mensagem.setText(selecionada == null ? "" : selecionada.getMensagem());
        mensagem.setCaretPosition(0);
        marcarSelecionada.setEnabled(selecionada != null && !selecionada.isLida());
    }

    private void marcarSelecionadaComoLida() {
        Notificacao selecionada = notificacaoSelecionada();
        if (selecionada != null) {
            try {
                hospital.marcarNotificacaoComoLida(cpf, selecionada.getId());
            } catch (UncheckedIOException erro) {
                mostrarErro(erro);
            }
        }
    }

    private void mostrarErro(UncheckedIOException erro) {
        JOptionPane.showMessageDialog(this, erro.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
    }

    @Override
    public void dispose() {
        if (observando) {
            observando = false;
            hospital.removerObservadorNotificacoes(cpf, this);
        }
        super.dispose();
    }
}
