package ufjf.dcc025.hospital.presentation.controller;
/*
    Mateus Gomes da Silva Matrícula: 202465565C 
    Marcos José De Oliveira Júnior Matrícula: 202135011 
    Sávio Machado Lima Matrícula: 202435014
*/

import ufjf.dcc025.hospital.application.facade.HospitalFacade;
import ufjf.dcc025.hospital.domain.usuario.Usuario;

public class LoginController {
    private final HospitalFacade hospital;

    public LoginController(HospitalFacade hospital) {
        this.hospital = hospital;
    }

    public Usuario autenticar(String email, String senha) {
        return hospital.autenticar(email, senha);
    }
}