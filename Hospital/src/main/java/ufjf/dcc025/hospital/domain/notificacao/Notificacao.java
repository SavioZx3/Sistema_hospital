package ufjf.dcc025.hospital.domain.notificacao;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;
import ufjf.dcc025.hospital.domain.value.Cpf;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;

public final class Notificacao {

    private final UUID id;
    private final String cpfDestinatario;
    private final TipoNotificacao tipo;
    private final String mensagem;
    private final LocalDateTime dataHora;
    private final boolean lida;

    public Notificacao(String cpfDestinatario, TipoNotificacao tipo, String mensagem, LocalDateTime dataHora) {
        this(UUID.randomUUID(), cpfDestinatario, tipo, mensagem, dataHora, false);
    }

    private Notificacao(UUID id, String cpfDestinatario, TipoNotificacao tipo, String mensagem,
            LocalDateTime dataHora, boolean lida) {
        this.id = Objects.requireNonNull(id, "Identificador da notificação ausente.");
        this.cpfDestinatario = new Cpf(cpfDestinatario).getNumero();
        this.tipo = Objects.requireNonNull(tipo, "Tipo da notificação ausente.");
        if (mensagem == null || mensagem.isBlank()) {
            throw new DadosInvalidosException("Mensagem da notificação ausente.");
        }
        this.mensagem = mensagem;
        this.dataHora = Objects.requireNonNull(dataHora, "Data e hora da notificação ausentes.");
        this.lida = lida;
    }

    public static Notificacao reconstituir(UUID id, String cpfDestinatario, TipoNotificacao tipo,
            String mensagem, LocalDateTime dataHora, boolean lida) {
        return new Notificacao(id, cpfDestinatario, tipo, mensagem, dataHora, lida);
    }

    Notificacao comoLida() {
        return new Notificacao(id, cpfDestinatario, tipo, mensagem, dataHora, true);
    }

    public UUID getId() { return id; }
    public String getCpfDestinatario() { return cpfDestinatario; }
    public TipoNotificacao getTipo() { return tipo; }
    public String getMensagem() { return mensagem; }
    public LocalDateTime getDataHora() { return dataHora; }
    public boolean isLida() { return lida; }
}
