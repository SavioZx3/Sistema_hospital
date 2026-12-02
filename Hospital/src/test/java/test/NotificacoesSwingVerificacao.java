package test;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.Point;
import java.awt.Robot;
import java.awt.Window;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ufjf.dcc025.hospital.application.facade.HospitalFacade;
import ufjf.dcc025.hospital.domain.consulta.Consulta;
import ufjf.dcc025.hospital.domain.notificacao.NotificacaoObserver;
import ufjf.dcc025.hospital.domain.usuario.Especialidade;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.domain.usuario.Paciente;
import ufjf.dcc025.hospital.presentation.view.LoginInterface;
import ufjf.dcc025.hospital.presentation.view.medico.MedicoInterface;
import ufjf.dcc025.hospital.presentation.view.notificacao.NotificacoesView;

import static org.junit.jupiter.api.Assertions.*;

/** Verificação opcional. Executar explicitamente com um display Swing disponível. */
class NotificacoesSwingVerificacao {

    @TempDir
    Path pasta;
    private HospitalInstrumentado hospital;
    private Medico medico;
    private Paciente paciente;
    private MedicoInterface modulo;
    private NotificacoesView central;
    private final List<Window> janelasIniciais = Arrays.asList(Window.getWindows());

    @AfterEach
    void descartarJanelas() throws Exception {
        SwingUtilities.invokeAndWait(() -> Arrays.stream(Window.getWindows())
                .filter(janela -> !janelasIniciais.contains(janela))
                .forEach(Window::dispose));
    }

    @Test
    void apresentaHistoricoEAtualizaContadorFiltrosLeiturasERolagem() throws Exception {
        Consulta consulta = prepararHospital();
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        hospital.cancelarAgendamento(consulta);
        hospital.marcarNotificacaoComoLida(medico.getCpf(), hospital.listarNotificacoes(medico.getCpf()).get(0).getId());
        SwingUtilities.invokeAndWait(() -> {
            entrar(new LoginInterface(hospital), medico);
            assertEquals(1, hospital.contarNotificacoesNaoLidas(medico.getCpf()));
            assertTrue(visiveis(JDialog.class).isEmpty());
            assertNotNull(botao(modulo, "Notificações (1)"));
        });
        capturar(modulo, "01-cabecalho");

        SwingUtilities.invokeAndWait(() -> {
            abrirCentral(1);
            botao(modulo, "Notificações (1)").doClick(0);
            assertEquals(List.of(central), visiveis(NotificacoesView.class));
            assertFalse(central.isModal());
            assertEquals(2, tabela().getRowCount());
            conferirLinha(0, "Cancelamento", "Lida");
            conferirLinha(1, "Agendamento", "Não lida");
            assertEquals(1, hospital.contarNotificacoesNaoLidas(medico.getCpf()));
        });
        capturar(central, "02-historico");

        SwingUtilities.invokeAndWait(() -> {
            filtro().setSelectedIndex(1);
            assertEquals(1, tabela().getRowCount());
            tabela().setRowSelectionInterval(0, 0);
        });
        SwingUtilities.invokeAndWait(() -> {
            hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
            hospital.registrarFalta(consulta);
            assertNotNull(botao(modulo, "Notificações (3)"));
            assertEquals(1, filtro().getSelectedIndex());
            assertEquals(3, tabela().getRowCount());
            conferirLinha(0, "Falta", "Não lida");
            assertEquals(2, tabela().getSelectedRow());
        });
        capturar(central, "03-nao-lidas");

        SwingUtilities.invokeAndWait(() -> {
            tabela().setRowSelectionInterval(0, 0);
            botao(central, "Marcar como lida").doClick(0);
            assertNotNull(botao(modulo, "Notificações (2)"));
            assertEquals(2, tabela().getRowCount());
            filtro().setSelectedIndex(0);
            conferirLinha(0, "Falta", "Lida");
        });
        capturar(central, "04-apos-leitura");

        SwingUtilities.invokeAndWait(() -> {
            botao(central, "Marcar todas como lidas").doClick(0);
            assertNotNull(botao(modulo, "Notificações (0)"));
            assertEquals(4, tabela().getRowCount());
            filtro().setSelectedIndex(1);
            assertEquals(0, tabela().getRowCount());
            assertNotNull(buscar(central, JLabel.class,
                    l -> l.isVisible() && "Você não possui notificações não lidas.".equals(l.getText())));
            assertFalse(botao(central, "Marcar como lida").isEnabled());
            assertFalse(botao(central, "Marcar todas como lidas").isEnabled());
        });
        capturar(central, "05-estado-vazio");

        var reiniciado = new HospitalFacade(pasta.resolve("hospital.json"));
        assertEquals(0, reiniciado.contarNotificacoesNaoLidas(medico.getCpf()));
        assertEquals(4, reiniciado.listarNotificacoes(medico.getCpf()).size());

        SwingUtilities.invokeAndWait(() -> {
            Consulta outroHorario = novoHorario(medico, 11);
            for (int i = 0; i < 18; i++) {
                outroHorario.agendar(paciente);
                outroHorario.cancelarConsulta();
            }
            hospital.salvarAlteracoes();
            var viewport = ((JScrollPane) tabela().getParent().getParent()).getViewport();
            tabela().setRowSelectionInterval(17, 17);
            viewport.setViewPosition(new Point(0, 240));
            assertTrue(viewport.getViewPosition().y > 0);
            int posicao = viewport.getViewPosition().y;

            outroHorario.agendar(paciente);
            hospital.salvarAlteracoes();

            assertEquals(1, filtro().getSelectedIndex());
            assertEquals(18, tabela().getSelectedRow());
            assertEquals(posicao, viewport.getViewPosition().y);
        });
    }

    @Test
    void descartaAtualizacoesJaAgendadasEIsolaInscricoesEntreSessoes() throws Exception {
        Consulta consulta = prepararHospital();
        hospital.agendarConsultaNaAgenda(paciente, medico, consulta);
        Medico outro = new Medico("Médico de teste", "33333333333", "outro@example.com",
                "1234", Especialidade.CLINICA_GERAL);
        hospital.cadastrarMedico(outro);

        SwingUtilities.invokeAndWait(() -> {
            entrar(new LoginInterface(hospital), medico);
            for (int i = 0; i < 3; i++) {
                abrirCentral(1);
                assertEquals(2, hospital.totalInscricoes(medico.getCpf()));
                central.dispose();
                assertEquals(1, hospital.totalInscricoes(medico.getCpf()));
            }
            abrirCentral(1);
            SwingUtilities.invokeLater(() -> {
                JDialog confirmacao = visiveis(JDialog.class).stream()
                        .filter(janela -> "Logout".equals(janela.getTitle())).findFirst().orElse(null);
                if (confirmacao != null) {
                    buscar(confirmacao, JOptionPane.class, p -> true).setValue(JOptionPane.YES_OPTION);
                }
            });
            botao(modulo, "Sair / Logout").doClick(0);
            assertFalse(modulo.isDisplayable());
            assertFalse(central.isDisplayable());
            assertEquals(0, hospital.totalInscricoes(medico.getCpf()));
            assertEquals(1, hospital.contarNotificacoesNaoLidas(medico.getCpf()));

            entrar(visiveis(LoginInterface.class).get(0), outro);
            abrirCentral(0);
            assertEquals(0, hospital.totalInscricoes(medico.getCpf()));
            assertEquals(2, hospital.totalInscricoes(outro.getCpf()));
            assertEquals(0, tabela().getRowCount());
            assertNotNull(buscar(central, JLabel.class,
                    l -> l.isVisible() && "Nenhuma notificação encontrada.".equals(l.getText())));
            hospital.cancelarAgendamento(consulta);
            assertNotNull(botao(modulo, "Notificações (0)"));
            assertEquals(0, tabela().getRowCount());
        });

        int[] consultasAntesDoDescarte = new int[1];
        SwingUtilities.invokeAndWait(() -> {
            // A EDT atual só libera a fila depois de enfileirar os callbacks e descartar a janela.
            try {
                var fila = new java.util.concurrent.FutureTask<Void>(() -> {
                    modulo.atualizar(outro.getCpf());
                    central.atualizar(outro.getCpf());
                    return null;
                });
                new Thread(fila, "verificacao-observer-swing").start();
                fila.get(5, java.util.concurrent.TimeUnit.SECONDS);
            } catch (Exception e) {
                throw new AssertionError(e);
            }
            consultasAntesDoDescarte[0] = hospital.consultasVisuais;
            modulo.dispose();
            assertEquals(0, hospital.totalInscricoes(outro.getCpf()));
        });
        SwingUtilities.invokeAndWait(() ->
                assertEquals(consultasAntesDoDescarte[0], hospital.consultasVisuais));
    }

    private Consulta prepararHospital() {
        assertFalse(GraphicsEnvironment.isHeadless(), "Execute a verificação opcional com um display.");
        hospital = new HospitalInstrumentado(pasta.resolve("hospital.json"));
        medico = hospital.listarMedicos().get(0);
        paciente = hospital.listarPacientes().get(0);
        return novoHorario(medico, 9);
    }

    private Consulta novoHorario(Medico dono, int hora) {
        var consulta = new Consulta(LocalDate.now().plusDays(1), LocalTime.of(hora, 0), LocalTime.of(hora, 30), dono);
        dono.getAgenda().adicionarConsultaManual(consulta);
        return consulta;
    }

    private void entrar(LoginInterface login, Medico usuario) {
        buscar(login, JTextField.class, c -> !(c instanceof JPasswordField)).setText(usuario.getEmail().getEmail());
        buscar(login, JPasswordField.class, c -> true).setText("1234");
        botao(login, "Entrar no Sistema").doClick(0);
        assertFalse(login.isDisplayable());
        modulo = visiveis(MedicoInterface.class).get(0);
    }

    private void abrirCentral(int total) {
        botao(modulo, "Notificações (" + total + ")").doClick(0);
        central = visiveis(NotificacoesView.class).get(0);
    }

    private void conferirLinha(int linha, String tipo, String estado) {
        assertEquals(tipo, tabela().getValueAt(linha, 0));
        assertFalse(tabela().getValueAt(linha, 1).toString().isBlank());
        assertTrue(tabela().getValueAt(linha, 2).toString().matches("[0-9]{2}/[0-9]{2}/[0-9]{4} [0-9]{2}:[0-9]{2}"));
        assertEquals(estado, tabela().getValueAt(linha, 3));
    }

    private JTable tabela() {
        return buscar(central, JTable.class, c -> true);
    }

    private JComboBox<?> filtro() {
        return buscar(central, JComboBox.class, c -> true);
    }

    private void capturar(Window janela, String nome) throws Exception {
        String destino = System.getProperty("dp01.capturas");
        if (destino != null) {
            Robot robot = new Robot();
            robot.waitForIdle();
            Path diretorio = Files.createDirectories(Path.of(destino));
            ImageIO.write(robot.createScreenCapture(janela.getBounds()), "png", diretorio.resolve(nome + ".png").toFile());
        }
    }

    private static JButton botao(Window janela, String texto) {
        return java.util.Objects.requireNonNull(buscar(janela, JButton.class, b -> texto.equals(b.getText())), texto);
    }

    private static <T extends Window> List<T> visiveis(Class<T> tipo) {
        return Arrays.stream(Window.getWindows()).filter(Window::isShowing)
                .filter(tipo::isInstance).map(tipo::cast).toList();
    }

    private static <T extends Component> T buscar(Component raiz, Class<T> tipo, Predicate<T> criterio) {
        if (tipo.isInstance(raiz) && criterio.test(tipo.cast(raiz))) {
            return tipo.cast(raiz);
        }
        if (raiz instanceof Container container) {
            for (Component filho : container.getComponents()) {
                T encontrado = buscar(filho, tipo, criterio);
                if (encontrado != null) {
                    return encontrado;
                }
            }
        }
        return null;
    }

    private static final class HospitalInstrumentado extends HospitalFacade {

        private final Map<String, Set<NotificacaoObserver>> inscricoes = new HashMap<>();
        private int consultasVisuais;

        HospitalInstrumentado(Path arquivo) {
            super(arquivo);
        }

        @Override
        public void adicionarObservadorNotificacoes(String cpf, NotificacaoObserver observador) {
            super.adicionarObservadorNotificacoes(cpf, observador);
            assertTrue(inscricoes.computeIfAbsent(cpf, chave -> new HashSet<>()).add(observador));
        }

        @Override
        public void removerObservadorNotificacoes(String cpf, NotificacaoObserver observador) {
            super.removerObservadorNotificacoes(cpf, observador);
            assertTrue(inscricoes.getOrDefault(cpf, Set.of()).remove(observador));
        }

        @Override
        public long contarNotificacoesNaoLidas(String cpf) {
            consultasVisuais++;
            return super.contarNotificacoesNaoLidas(cpf);
        }

        int totalInscricoes(String cpf) {
            return inscricoes.getOrDefault(cpf, Set.of()).size();
        }
    }
}
