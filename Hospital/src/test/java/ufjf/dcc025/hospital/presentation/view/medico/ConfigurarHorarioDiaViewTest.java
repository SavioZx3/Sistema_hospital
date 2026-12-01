package ufjf.dcc025.hospital.presentation.view.medico;

import java.awt.Component;
import java.text.ParseException;
import javax.swing.JButton;
import javax.swing.JFormattedTextField;
import javax.swing.JSpinner;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ConfigurarHorarioDiaViewTest {

    @Test
    void aceitaMinutosInteirosInclusiveForaDosMultiplosDeCinco() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JSpinner spinner = ConfigurarHorarioDiaView.criarSpinnerDuracao();
            JFormattedTextField campo = campoDuracao(spinner);
            for (int minutos : new int[]{10, 11, 15, 30, 120}) {
                campo.setText(Integer.toString(minutos));
                assertDoesNotThrow(spinner::commitEdit);
                assertEquals(minutos, spinner.getValue());
            }
        });
    }

    @Test
    void rejeitaEntradaCompletaInvalidaSemSubstituirOTextoOuAlterarOValorAnterior() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JSpinner spinner = ConfigurarHorarioDiaView.criarSpinnerDuracao();
            JFormattedTextField campo = campoDuracao(spinner);
            assertEquals(JFormattedTextField.PERSIST, campo.getFocusLostBehavior());
            for (String entrada : new String[]{"5", "9", "121", "10,5", "10.5", "10,0", "10.0",
                    "-10", "abc", "10abc", "", "   ", "999999999999999"}) {
                campo.setText(entrada);

                ParseException erro = assertThrows(ParseException.class, spinner::commitEdit, "[" + entrada + "]");

                assertEquals("A duração da consulta deve ser um número inteiro entre 10 e 120 minutos.",
                        erro.getMessage());
                assertEquals(30, spinner.getValue());
                assertEquals(entrada, campo.getText());
            }
        });
    }

    @Test
    void mantemBotoesDoSeletorComPassoDeCincoMinutos() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JSpinner spinner = ConfigurarHorarioDiaView.criarSpinnerDuracao();
            campoDuracao(spinner).setText("11");

            botao(spinner, "Spinner.nextButton").doClick(0);
            assertEquals(16, spinner.getValue());
            botao(spinner, "Spinner.previousButton").doClick(0);
            assertEquals(11, spinner.getValue());
        });
    }

    private JFormattedTextField campoDuracao(JSpinner spinner) {
        return ((JSpinner.NumberEditor) spinner.getEditor()).getTextField();
    }

    private JButton botao(JSpinner spinner, String nome) {
        for (Component componente : spinner.getComponents()) {
            if (componente instanceof JButton botao && nome.equals(botao.getName())) {
                return botao;
            }
        }
        throw new AssertionError("Botão não encontrado: " + nome);
    }
}
