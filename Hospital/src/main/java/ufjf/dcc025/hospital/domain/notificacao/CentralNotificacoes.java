package ufjf.dcc025.hospital.domain.notificacao;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;
import ufjf.dcc025.hospital.domain.value.Cpf;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;

public final class CentralNotificacoes {

    private static final Comparator<Notificacao> ORDEM = Comparator
            .comparing(Notificacao::getDataHora).reversed().thenComparing(Notificacao::getId);

    private static final System.Logger LOGGER = System.getLogger(CentralNotificacoes.class.getName());

    private final List<Notificacao> notificacoes;
    private final Map<String, Set<NotificacaoObserver>> observadores = new HashMap<>();
    private final Set<String> destinatariosPendentes = new LinkedHashSet<>();

    /** Opera sobre a coleção mantida pelo hospital. */
    public CentralNotificacoes(List<Notificacao> notificacoes) {
        if (notificacoes == null) {
            throw new DadosInvalidosException("Coleção de notificações nula.");
        }
        Set<UUID> ids = new HashSet<>();
        for (Notificacao notificacao : notificacoes) {
            if (notificacao == null || !ids.add(notificacao.getId())) {
                throw new DadosInvalidosException("Notificação nula ou com identificador duplicado.");
            }
        }
        this.notificacoes = notificacoes;
    }

    public void registrarNotificacao(Notificacao notificacao) {
        Objects.requireNonNull(notificacao, "Notificação ausente.");
        if (notificacoes.stream().anyMatch(n -> n.getId().equals(notificacao.getId()))) {
            throw new DadosInvalidosException("Identificador de notificação duplicado.");
        }
        notificacoes.add(notificacao);
        destinatariosPendentes.add(notificacao.getCpfDestinatario());
    }

    public List<Notificacao> listarNotificacoes(String cpfDestinatario) {
        return doDestinatario(cpfDestinatario).sorted(ORDEM).toList();
    }

    public List<Notificacao> listarNaoLidas(String cpfDestinatario) {
        return doDestinatario(cpfDestinatario).filter(n -> !n.isLida()).sorted(ORDEM).toList();
    }

    public long contarNaoLidas(String cpfDestinatario) {
        return doDestinatario(cpfDestinatario).filter(n -> !n.isLida()).count();
    }

    /** Retorna true apenas se uma notificação do destinatário mudou de estado. */
    public boolean marcarComoLida(String cpfDestinatario, UUID id) {
        Objects.requireNonNull(id, "Identificador da notificação ausente.");
        String cpf = new Cpf(cpfDestinatario).getNumero();
        var cursor = notificacoes.listIterator();
        while (cursor.hasNext()) {
            Notificacao atual = cursor.next();
            if (atual.getCpfDestinatario().equals(cpf) && atual.getId().equals(id) && !atual.isLida()) {
                cursor.set(atual.comoLida());
                destinatariosPendentes.add(cpf);
                return true;
            }
        }
        return false;
    }

    public int marcarComoLidas(String cpfDestinatario, Collection<UUID> ids) {
        Set<UUID> selecionados = Set.copyOf(ids);
        return marcarComoLidas(cpfDestinatario, n -> selecionados.contains(n.getId()));
    }

    public int marcarTodasComoLidas(String cpfDestinatario) {
        return marcarComoLidas(cpfDestinatario, n -> true);
    }

    private int marcarComoLidas(String cpfDestinatario, Predicate<Notificacao> selecionar) {
        String cpf = new Cpf(cpfDestinatario).getNumero();
        int alteradas = 0;
        var cursor = notificacoes.listIterator();
        while (cursor.hasNext()) {
            Notificacao atual = cursor.next();
            if (atual.getCpfDestinatario().equals(cpf) && !atual.isLida() && selecionar.test(atual)) {
                cursor.set(atual.comoLida());
                alteradas++;
            }
        }
        if (alteradas > 0) {
            destinatariosPendentes.add(cpf);
        }
        return alteradas;
    }

    public void adicionarObservador(String cpfDestinatario, NotificacaoObserver observador) {
        String cpf = new Cpf(cpfDestinatario).getNumero();
        Objects.requireNonNull(observador, "Observador ausente.");
        observadores.computeIfAbsent(cpf, chave -> new LinkedHashSet<>()).add(observador);
    }

    public void removerObservador(String cpfDestinatario, NotificacaoObserver observador) {
        String cpf = new Cpf(cpfDestinatario).getNumero();
        Objects.requireNonNull(observador, "Observador ausente.");
        Set<NotificacaoObserver> inscritos = observadores.get(cpf);
        if (inscritos != null && inscritos.remove(observador) && inscritos.isEmpty()) {
            observadores.remove(cpf);
        }
    }

    /** Publica apenas depois que a camada de aplicação confirmar a gravação. */
    public void publicarMudancasPersistidas() {
        List<String> confirmados = List.copyOf(destinatariosPendentes);
        // Uma alteração provocada por um observador pertence à próxima gravação.
        destinatariosPendentes.clear();
        for (String cpf : confirmados) {
            for (NotificacaoObserver observador : List.copyOf(observadores.getOrDefault(cpf, Set.of()))) {
                try {
                    observador.atualizar(cpf);
                } catch (RuntimeException e) {
                    LOGGER.log(System.Logger.Level.ERROR, "Falha ao atualizar observador de notificações.", e);
                }
            }
        }
    }

    private Stream<Notificacao> doDestinatario(String cpfDestinatario) {
        String cpf = new Cpf(cpfDestinatario).getNumero();
        return notificacoes.stream().filter(n -> n.getCpfDestinatario().equals(cpf));
    }
}
