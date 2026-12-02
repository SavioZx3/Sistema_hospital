package test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import ufjf.dcc025.hospital.application.service.ServicoNotificacao;
import ufjf.dcc025.hospital.domain.consulta.StatusConsulta;
import ufjf.dcc025.hospital.domain.notificacao.CentralNotificacoes;
import ufjf.dcc025.hospital.domain.notificacao.Notificacao;
import ufjf.dcc025.hospital.domain.notificacao.TipoNotificacao;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;

import static org.junit.jupiter.api.Assertions.*;

class CentralNotificacoesTest extends CenarioConsulta {

    private static final String CPF = "90000000001";
    private static final String CPF_COM_MASCARA = "900.000.000-01";
    private static final String OUTRO_CPF = "90000000002";
    private static final LocalDateTime DATA = LocalDateTime.of(2026, 12, 7, 9, 0);

    @Test
    void criaNotificacoesIndividuaisValidasENaoLidas() {
        Notificacao primeira = nova(CPF_COM_MASCARA, DATA);
        Notificacao segunda = nova(CPF, DATA);

        assertNotEquals(primeira.getId(), segunda.getId());
        assertEquals(CPF, primeira.getCpfDestinatario());
        assertEquals(TipoNotificacao.AGENDAMENTO, primeira.getTipo());
        assertEquals(DATA, primeira.getDataHora());
        assertEquals("Consulta agendada.", primeira.getMensagem());
        assertFalse(primeira.isLida());
        assertThrows(DadosInvalidosException.class, () -> nova("cpf inválido", DATA));
        assertThrows(NullPointerException.class, () -> nova(CPF, null));
        assertThrows(NullPointerException.class, () -> new Notificacao(CPF, null, "Mensagem.", DATA));
        assertThrows(DadosInvalidosException.class, () -> new Notificacao(CPF, TipoNotificacao.FALTA, " ", DATA));
    }

    @Test
    void ordenaPorDataEIdEProtegeAListaDeResultados() {
        var central = new CentralNotificacoes(new ArrayList<>());
        Notificacao antiga = nova(CPF, DATA.minusDays(1));
        Notificacao primeira = nova(CPF, DATA);
        Notificacao segunda = nova(CPF, DATA);
        List<Notificacao> desempate = List.of(primeira, segunda).stream()
                .sorted(Comparator.comparing(Notificacao::getId)).toList();
        for (Notificacao notificacao : List.of(antiga, segunda, primeira, nova(OUTRO_CPF, DATA))) {
            central.registrarNotificacao(notificacao);
        }

        var notificacoes = central.listarNotificacoes(CPF_COM_MASCARA);
        assertEquals(List.of(desempate.get(0), desempate.get(1), antiga), notificacoes);
        assertThrows(UnsupportedOperationException.class, notificacoes::clear);
        assertThrows(DadosInvalidosException.class, () -> central.registrarNotificacao(primeira));
        assertEquals(3, central.contarNaoLidas(CPF));
    }

    @Test
    void leituraEhIdempotenteEPreservaHistoricoEIsolamento() {
        var central = new CentralNotificacoes(new ArrayList<>());
        Notificacao primeira = nova(CPF, DATA);
        Notificacao segunda = nova(CPF, DATA.plusHours(1));
        Notificacao outra = nova(OUTRO_CPF, DATA);
        List.of(primeira, segunda, outra).forEach(central::registrarNotificacao);

        assertFalse(central.marcarComoLida(CPF, outra.getId()));
        assertFalse(central.marcarComoLida(CPF, UUID.randomUUID()));
        assertTrue(central.marcarComoLida(CPF_COM_MASCARA, primeira.getId()));
        assertFalse(central.marcarComoLida(CPF, primeira.getId()));
        assertFalse(primeira.isLida());
        assertEquals(List.of(segunda), central.listarNaoLidas(CPF));
        assertEquals(1, central.marcarTodasComoLidas(CPF));
        assertEquals(0, central.marcarTodasComoLidas(CPF));
        assertEquals(0, central.contarNaoLidas(CPF));
        assertEquals(1, central.contarNaoLidas(OUTRO_CPF));
        assertTrue(central.listarNotificacoes(CPF).stream().allMatch(Notificacao::isLida));
        assertEquals(List.of(segunda.getId(), primeira.getId()),
                central.listarNotificacoes(CPF).stream().map(Notificacao::getId).toList());
    }

    @Test
    void falhaDoServicoPreservaTransicaoEEntregaAosOutrosObservadores() {
        var central = new CentralNotificacoes(List.of());
        var servico = new ServicoNotificacao(central, c -> c == consulta);
        List<StatusConsulta> estados = new ArrayList<>();
        consulta.adicionarObservador(servico);
        consulta.adicionarObservador((origem, evento) -> estados.add(origem.getStatus()));

        assertDoesNotThrow(() -> consulta.agendar(paciente));

        assertEquals(List.of(StatusConsulta.AGENDADA), estados);
        assertEquals(List.of(), central.listarNotificacoes(medico.getCpf()));
        assertEquals(List.of("Há novos agendamentos na sua agenda."), medico.getAgenda().consumirNotificacoes());
    }

    private Notificacao nova(String cpf, LocalDateTime dataHora) {
        return new Notificacao(cpf, TipoNotificacao.AGENDAMENTO, "Consulta agendada.", dataHora);
    }
}
