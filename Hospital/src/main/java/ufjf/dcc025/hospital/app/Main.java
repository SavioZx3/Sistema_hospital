/*
    Mateus Gomes da Silva Matrícula: 202465565C 
    Marcos José De Oliveira Júnior Matrícula: 202135011 
    Sávio Machado Lima Matrícula: 202435014
*/

package ufjf.dcc025.hospital.app;

import ufjf.dcc025.hospital.presentation.view.LoginInterface;
import ufjf.dcc025.hospital.application.facade.HospitalFacade;

public class Main {
    public static void main(String[] args) {
        // Inicializa o HospitalFacade (que por sua vez carrega o BancoDados)
        HospitalFacade hospital = new HospitalFacade();
        
        // Inicia pela tela de Login
        new LoginInterface(hospital);
    }
}
