package ufjf.dcc025.hospital.domain.documento;
/*
        Mateus Gomes da Silva Matrícula: 202465565C 
        Marcos José De Oliveira Júnior Matrícula: 202135011 
        Sávio Machado Lima Matrícula: 202435014
 */
import java.time.LocalDate;
import java.util.List;

import ufjf.dcc025.hospital.exception.DadosInvalidosException;
import ufjf.dcc025.hospital.exception.DataInvalidaException;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.domain.usuario.Paciente;

public class Receita implements DocumentoMedico {

    private final LocalDate dataEmissao;
    private transient Paciente paciente;
    private transient Medico medico;
    private String pacienteCpf;
    private String medicoCpf;
    
    public Receita(Paciente paciente , Medico medico , LocalDate dataEmissao) throws  DadosInvalidosException {    
        if(paciente == null ){
            throw new DadosInvalidosException("O paciente da receita deve ser informado! ");
        }
        
        if(medico == null){
            throw new DadosInvalidosException("O medico responsavél deve ser informado! ");
        }
        
        if(dataEmissao == null){
            throw new DataInvalidaException("A data de emissão é obrigatória.");
        }
        if (dataEmissao.isAfter(LocalDate.now())) {
            throw new DataInvalidaException("A data de emissão não pode ser futura.");
        }
        this.paciente = paciente;
        this.medico = medico;
        this.pacienteCpf = paciente.getCpf();
        this.medicoCpf = medico.getCpf();
        this.dataEmissao = dataEmissao;
    }
    
    public void reconstruir(List<Medico> medicos, List<Paciente> pacientes) {
        this.medico = medicos.stream().filter(m -> m.getCpf().equals(medicoCpf)).findFirst().orElse(null);
        this.paciente = pacientes.stream().filter(p -> p.getCpf().equals(pacienteCpf)).findFirst().orElse(null);
    }
    
    @Override
    public Medico getMedico() { return medico; }

    @Override
    public Paciente getPaciente() { return paciente; }
 
    @Override
    public LocalDate getDataEmissao() { return dataEmissao; }
    
    @Override
    public String toString() {
    return """
           ==========================================
                        RECEITA MÉDICA               
           ==========================================
           MÉDICO: """ + medico.getNome() + "\n" +
           "PACIENTE: " + paciente.getNome() + "\n" +
           "------------------------------------------\n" +
           "MEDICAMENTO: Dipirona" +
           "QUANTIDADE: 100mg 2x ao dia" +
           "------------------------------------------\n" +
           "DATA DE EMISSÃO: " + dataEmissao + "\n" +
           "==========================================";
    }
}