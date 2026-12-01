package ufjf.dcc025.hospital.domain.usuario;
/*
        Mateus Gomes da Silva Matrícula: 202465565C 
        Marcos José De Oliveira Júnior Matrícula: 202135011 
        Sávio Machado Lima Matrícula: 202435014
 */
import ufjf.dcc025.hospital.exception.DadosInvalidosException;
import ufjf.dcc025.hospital.domain.value.Cpf;
import ufjf.dcc025.hospital.domain.value.Email;
import ufjf.dcc025.hospital.domain.value.Senha;

public abstract class Usuario {

    protected String nome;
    private final Cpf cpf;
    protected Email email;
    protected Senha senha;

    public Usuario(String nome, String cpf, String email, String senha) {
        if (nome == null || nome.isBlank())
            throw new IllegalArgumentException("Nome inválido");

        if (email == null || email.isBlank())
            throw new IllegalArgumentException("Email inválido");

        if (senha == null || senha.isBlank())
            throw new IllegalArgumentException("Senha inválida");

        this.nome = nome;
        this.cpf = new Cpf(cpf);
        this.email = new Email(email);
        this.senha = new Senha(senha);
    } 
    
    public abstract String getTipo();
    
    public String getNome(){ return nome; }
    
    public void setNome(String nome) throws DadosInvalidosException {
        if(nome == null || nome.trim().isEmpty())
            throw new DadosInvalidosException("Nome não informado");
        this.nome = nome;
    }
    
    public String getCpf(){ return cpf == null ? null : cpf.getNumero(); }
    
    public void setSenha(String novaSenha) throws DadosInvalidosException {
        this.senha = new Senha(novaSenha);
    }
    
    public Email getEmail() { 
        return email; 
    }
    
    public String getEnderecoEmail() { 
        return email.getEmail(); 
    }
    
    public void setEmail(String novoEmail) throws DadosInvalidosException {
        this.email = new Email(novoEmail);
    }
    
    public boolean validarSenha(String senhaDigitada) {
        return senha.verificar(senhaDigitada);
    }
}
