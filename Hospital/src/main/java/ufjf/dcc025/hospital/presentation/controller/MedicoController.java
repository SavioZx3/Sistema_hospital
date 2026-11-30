package ufjf.dcc025.hospital.presentation.controller;
/*
    Mateus Gomes da Silva Matrícula: 202465565C 
    Marcos José De Oliveira Júnior Matrícula: 202135011 
    Sávio Machado Lima Matrícula: 202435014
*/


import ufjf.dcc025.hospital.application.facade.HospitalFacade;
import ufjf.dcc025.hospital.domain.consulta.Consulta;
import ufjf.dcc025.hospital.domain.usuario.Medico;

public class MedicoController {

    private final HospitalFacade hospital;

    public MedicoController(HospitalFacade hospital) {
        this.hospital = hospital;
    }

    /**
     * O controller agora apenas coordena a finalização do atendimento
     * delegando para o médico e garantindo a persistência.
     */
    public void realizarAtendimentoCompleto(Medico medico, Consulta consulta) {
        
        // 1. O médico processa o que foi gerado na consulta e move para o histórico do paciente
        medico.realizarAtendimento(consulta, hospital);
        
    }
}