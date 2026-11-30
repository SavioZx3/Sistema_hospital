package ufjf.dcc025.hospital.presentation.controller;
/*
    Mateus Gomes da Silva Matrícula: 202465565C 
    Marcos José De Oliveira Júnior Matrícula: 202135011 
    Sávio Machado Lima Matrícula: 202435014
*/

import ufjf.dcc025.hospital.application.facade.HospitalFacade;
import ufjf.dcc025.hospital.domain.consulta.Consulta;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.domain.usuario.Paciente;

public class ConsultaController {
    private final HospitalFacade hospital;

    public ConsultaController(HospitalFacade hospital) {
        this.hospital = hospital;
    }

    public void agendar(Paciente p, Medico m, Consulta c) {
        hospital.agendarConsultaNaAgenda(p, m, c);
    }

    public void cancelar(Consulta c) {
        hospital.cancelarAgendamento(c);
    }
}