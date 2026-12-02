package ufjf.dcc025.hospital.domain.notificacao;

@FunctionalInterface
public interface NotificacaoObserver {

    void atualizar(String cpfDestinatario);
}
