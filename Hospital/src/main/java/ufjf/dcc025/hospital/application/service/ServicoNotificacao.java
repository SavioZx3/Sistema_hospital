package ufjf.dcc025.hospital.application.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Predicate;
import ufjf.dcc025.hospital.domain.consulta.Consulta;
import ufjf.dcc025.hospital.domain.consulta.ConsultaObserver;
import ufjf.dcc025.hospital.domain.consulta.EventoConsulta;
import ufjf.dcc025.hospital.domain.notificacao.CentralNotificacoes;
import ufjf.dcc025.hospital.domain.notificacao.Notificacao;
import ufjf.dcc025.hospital.domain.notificacao.TipoNotificacao;

public final class ServicoNotificacao implements ConsultaObserver {

    private static final DateTimeFormatter FORMATO_HORARIO = DateTimeFormatter.ofPattern("dd/MM/uuuu 'às' HH:mm");

    private final CentralNotificacoes central;
    private final Predicate<Consulta> consultaGerenciada;

    public ServicoNotificacao(CentralNotificacoes central, Predicate<Consulta> consultaGerenciada) {
        this.central = central;
        this.consultaGerenciada = consultaGerenciada;
    }

    @Override
    public void atualizar(Consulta consulta, EventoConsulta evento) {
        if (!consultaGerenciada.test(consulta)) {
            return;
        }
        String horario = consulta.getDataHoraInicio().format(FORMATO_HORARIO);
        String cpf = consulta.getMedico().getCpf();
        LocalDateTime agora = LocalDateTime.now();
        Notificacao notificacao = switch (evento) {
            case AGENDAMENTO -> new Notificacao(cpf, TipoNotificacao.AGENDAMENTO,
                    "Uma consulta foi agendada para " + horario + ".", agora);
            case CANCELAMENTO -> new Notificacao(cpf, TipoNotificacao.CANCELAMENTO,
                    "A consulta de " + horario + " foi cancelada.", agora);
            case FALTA -> new Notificacao(cpf, TipoNotificacao.FALTA,
                    "Foi registrada uma falta na consulta de " + horario + ".", agora);
        };
        central.registrarNotificacao(notificacao);
    }
}
