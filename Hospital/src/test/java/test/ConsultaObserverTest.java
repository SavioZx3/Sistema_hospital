package test;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import ufjf.dcc025.hospital.domain.consulta.Consulta;
import ufjf.dcc025.hospital.domain.consulta.ConsultaObserver;
import ufjf.dcc025.hospital.domain.consulta.EventoConsulta;
import ufjf.dcc025.hospital.domain.consulta.StatusConsulta;
import ufjf.dcc025.hospital.domain.usuario.Especialidade;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.domain.usuario.Paciente;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;

import static org.junit.jupiter.api.Assertions.*;

class ConsultaObserverTest extends CenarioConsulta {

    @Test
    void publicaCadaTransicaoValidaUmaVezComOEstadoAtualizado() {
        List<Registro> registros = new ArrayList<>();
        List<EventoConsulta> eventos = new ArrayList<>();
        ConsultaObserver observador = (origem, evento) ->
                registros.add(new Registro(origem, evento, origem.getStatus(), origem.getPaciente()));
        consulta.adicionarObservador(observador);
        consulta.adicionarObservador(observador);
        consulta.adicionarObservador((origem, evento) -> eventos.add(evento));

        var agenda = medico.getAgenda();
        agenda.marcarConsulta(consulta, paciente);
        agenda.cancelarConsultaNaAgenda(consulta);
        agenda.marcarConsulta(consulta, paciente);
        consulta.registrarFalta();

        assertEquals(List.of(
                new Registro(consulta, EventoConsulta.AGENDAMENTO, StatusConsulta.AGENDADA, paciente),
                new Registro(consulta, EventoConsulta.CANCELAMENTO, StatusConsulta.DISPONIVEL, null),
                new Registro(consulta, EventoConsulta.AGENDAMENTO, StatusConsulta.AGENDADA, paciente),
                new Registro(consulta, EventoConsulta.FALTA, StatusConsulta.FALTA, paciente)), registros);
        assertEquals(registros.stream().map(Registro::evento).toList(), eventos);
    }

    @Test
    void operacoesRejeitadasEHorarioInvalidadoNaoPublicamEventos() {
        List<EventoConsulta> eventos = new ArrayList<>();
        consulta.adicionarObservador((origem, evento) -> eventos.add(evento));

        assertThrows(DadosInvalidosException.class, () -> consulta.agendar(null));
        assertThrows(IllegalStateException.class, consulta::cancelarConsulta);
        assertThrows(IllegalStateException.class, consulta::registrarFalta);
        assertEquals(List.of(consulta), medico.getAgenda().removerHorariosDisponiveis());
        assertThrows(DadosInvalidosException.class, () -> consulta.agendar(paciente));

        assertTrue(eventos.isEmpty());
        assertTrue(medico.getAgenda().consumirNotificacoes().isEmpty());
    }

    @Test
    void operaSemObservadoresAposRemoverInscricoes() {
        List<EventoConsulta> eventos = new ArrayList<>();
        ConsultaObserver observador = (origem, evento) -> eventos.add(evento);
        consulta.adicionarObservador(observador);
        consulta.removerObservador(observador);
        consulta.removerObservador(medico.getAgenda());

        consulta.agendar(paciente);
        consulta.cancelarConsulta();
        consulta.agendar(paciente);
        consulta.registrarFalta();

        assertEquals(StatusConsulta.FALTA, consulta.getStatus());
        assertTrue(eventos.isEmpty());
        assertTrue(medico.getAgenda().consumirNotificacoes().isEmpty());
    }

    @Test
    void falhaDeUmObservadorPreservaTransicaoEEntregaAosDemais() {
        List<EventoConsulta> eventos = new ArrayList<>();
        consulta.adicionarObservador((origem, evento) -> {
            throw new IllegalStateException("Falha de entrega simulada");
        });
        consulta.adicionarObservador((origem, evento) -> eventos.add(evento));

        assertDoesNotThrow(() -> consulta.agendar(paciente));

        assertSame(paciente, consulta.getPaciente());
        assertEquals(StatusConsulta.AGENDADA, consulta.getStatus());
        assertEquals(List.of(EventoConsulta.AGENDAMENTO), eventos);
        assertEquals(List.of("Há novos agendamentos na sua agenda."), medico.getAgenda().consumirNotificacoes());
    }

    @Test
    void operacoesDiretasAgregamMensagensEIsolamAgendasMesmoForaDaGrade() {
        Medico outroMedico = new Medico("Outro médico", "90000000098", "outro@hospital.com",
                "1234", Especialidade.CARDIOLOGIA);
        Consulta foraDaGrade = criarConsulta(11);
        outroMedico.getAgenda().adicionarConsultaManual(foraDaGrade);

        foraDaGrade.agendar(paciente);
        foraDaGrade.cancelarConsulta();
        foraDaGrade.agendar(outroPaciente);
        foraDaGrade.registrarFalta();

        assertTrue(outroMedico.getAgenda().consumirNotificacoes().isEmpty());
        assertEquals(List.of("Há novos agendamentos na sua agenda.",
                "Atenção: Algumas consultas foram canceladas.",
                "Aviso: Houve registro de falta de paciente."), medico.getAgenda().consumirNotificacoes());
        assertTrue(medico.getAgenda().consumirNotificacoes().isEmpty());
    }

    @Test
    void reconstrucaoRepetidaTrocaAgendaSemPublicarEvento() {
        Medico medicoReconstruido = new Medico("Médico reconstruído", medico.getCpf(), "reconstruido@hospital.com",
                "1234", Especialidade.CARDIOLOGIA);
        List<Medico> medicos = List.of(medicoReconstruido);
        List<Paciente> pacientes = List.of(paciente, outroPaciente);
        consulta.reconstruirReferencias(medicos, pacientes);
        consulta.reconstruirReferencias(medicos, pacientes);

        assertSame(medicoReconstruido, consulta.getMedico());
        assertTrue(medicoReconstruido.getAgenda().consumirNotificacoes().isEmpty());

        consulta.agendar(paciente);

        assertTrue(medico.getAgenda().consumirNotificacoes().isEmpty());
        assertEquals(List.of("Há novos agendamentos na sua agenda."),
                medicoReconstruido.getAgenda().consumirNotificacoes());
    }

    private record Registro(Consulta origem, EventoConsulta evento, StatusConsulta status, Paciente paciente) {
    }
}
