/*
    Mateus Gomes da Silva Matrícula: 202465565C 
    Marcos José De Oliveira Júnior Matrícula: 202135011 
    Sávio Machado Lima Matrícula: 202435014
*/

package ufjf.dcc025.hospital.app;

import com.google.gson.JsonParseException;
import java.io.UncheckedIOException;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import ufjf.dcc025.hospital.presentation.view.LoginInterface;
import ufjf.dcc025.hospital.application.facade.HospitalFacade;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                HospitalFacade hospital = new HospitalFacade();
                new LoginInterface(hospital);
            } catch (UncheckedIOException | JsonParseException e) {
                JOptionPane.showMessageDialog(null, e.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
