package ufjf.dcc025.hospital.domain.value;

/*
        Mateus Gomes da Silva Matrícula: 202465565C 
        Marcos José De Oliveira Júnior Matrícula: 202135011 
        Sávio Machado Lima Matrícula: 202435014
 */

import java.util.Locale;
import org.apache.commons.validator.routines.EmailValidator;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;

public class Email {

    private final String endereco;

    public Email(String endereco) throws DadosInvalidosException {
        String normalizado = endereco == null ? null : endereco.strip().toLowerCase(Locale.ROOT);
        validarFormato(normalizado);
        this.endereco = normalizado;
    }

    public void validarFormato(String email) throws DadosInvalidosException {
        if (!EmailValidator.getInstance().isValid(email)) {
            throw new DadosInvalidosException("Formato inválido de E-mail: " + email);
        }
    }

    public String getEmail() {
        return endereco;
    }

    @Override
    public boolean equals(Object outro) {
        return outro instanceof Email valor && endereco.equals(valor.endereco);
    }

    @Override
    public int hashCode() {
        return endereco.hashCode();
    }

    @Override
    public String toString() {
        return endereco;
    }
}
