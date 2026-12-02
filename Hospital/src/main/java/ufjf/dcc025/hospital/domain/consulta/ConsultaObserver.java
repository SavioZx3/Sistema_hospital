package ufjf.dcc025.hospital.domain.consulta;

@FunctionalInterface
public interface ConsultaObserver {

    void atualizar(Consulta consulta, EventoConsulta evento);
}
