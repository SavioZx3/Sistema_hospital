/*
        Mateus Gomes da Silva Matrícula: 202465565C 
        Marcos José De Oliveira Júnior Matrícula: 202135011 
        Sávio Machado Lima Matrícula: 202435014
 */
package ufjf.dcc025.hospital.domain.value;

import ufjf.dcc025.hospital.exception.DadosInvalidosException;

public class Cpf {

    private final String numero;

    public Cpf(String cpf) throws DadosInvalidosException {
        String entrada = cpf == null ? "" : cpf.strip();
        // Regra acadêmica: valida apenas o formato, aceitando CPFs fictícios.
        if (!entrada.matches("[0-9]{11}|[0-9]{3}\\.[0-9]{3}\\.[0-9]{3}-[0-9]{2}")) {
            throw new DadosInvalidosException("CPF deve conter 11 dígitos, com ou sem a máscara XXX.XXX.XXX-XX.");
        }
        numero = entrada.replace(".", "").replace("-", "");
    }

    public String getNumero() {
        return numero;
    }

    @Override
    public boolean equals(Object outro) {
        return outro instanceof Cpf valor && numero.equals(valor.numero);
    }

    @Override
    public int hashCode() {
        return numero.hashCode();
    }

    @Override
    public String toString() {
        return numero;
    }
}
