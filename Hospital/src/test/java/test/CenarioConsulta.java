package test;

import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import ufjf.dcc025.hospital.domain.consulta.Consulta;
import ufjf.dcc025.hospital.domain.usuario.Especialidade;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.domain.usuario.Paciente;
import ufjf.dcc025.hospital.domain.value.Cpf;
import ufjf.dcc025.hospital.domain.value.Email;

abstract class CenarioConsulta {

    Medico medico;
    Paciente paciente;
    Paciente outroPaciente;
    Consulta consulta;
    private LocalDate data;

    @BeforeEach
    void criarCenario() {
        limparCadastros();
        medico = new Medico("Médico Teste", "90000000001", "medico@example.com",
                "1234", Especialidade.CLINICA_GERAL);
        paciente = criarPaciente("Paciente Teste", "90000000002", "paciente@example.com");
        outroPaciente = criarPaciente("Outro Paciente", "90000000003", "outro@example.com");
        // O domínio exige uma data atual ou futura para criar e iniciar a consulta.
        data = LocalDate.now().plusDays(1);
        consulta = criarConsulta(10);
        medico.getAgenda().adicionarConsultaManual(consulta);
    }

    @AfterEach
    void limparCadastros() {
        Cpf.limparCpfCadastrados();
        Email.limparEmailsCadastrados();
    }

    Consulta criarConsulta(int hora) {
        LocalTime inicio = LocalTime.of(hora, 0);
        return new Consulta(data, inicio, inicio.plusMinutes(30), medico);
    }

    private Paciente criarPaciente(String nome, String cpf, String email) {
        return new Paciente(nome, cpf, email, "1234", "3200000000", "Cidade",
                "Bairro", "Rua", "10");
    }
}
