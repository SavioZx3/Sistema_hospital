package ufjf.dcc025.hospital.infrastructure.persistence;

/*
        Mateus Gomes da Silva Matrícula: 202465565C 
        Marcos José De Oliveira Júnior Matrícula: 202135011 
        Sávio Machado Lima Matrícula: 202435014
 */

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonIOException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;

import ufjf.dcc025.hospital.domain.consulta.Consulta;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.domain.usuario.Paciente;

import com.google.gson.JsonParseException;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class Persistencia {

    private static final String ERRO_GRAVACAO = "Não foi possível salvar os dados do hospital. "
            + "As alterações podem permanecer apenas em memória. A gravação no arquivo não foi confirmada.";

    public static final Path CAMINHO_ARQUIVO = Path.of("database", "hospital_dados.json");

    // Gson configurado para LocalDate, LocalTime e Duration
    private static final Gson gson = new GsonBuilder()
            // LocalDate
            .registerTypeAdapter(LocalDate.class, (JsonDeserializer<LocalDate>) (json, type, context) -> LocalDate.parse(json.getAsString()))
            .registerTypeAdapter(LocalDate.class, (JsonSerializer<LocalDate>) (date, type, context) -> new JsonPrimitive(date.toString()))
            // LocalTime
            .registerTypeAdapter(LocalTime.class, (JsonDeserializer<LocalTime>) (json, type, context) -> LocalTime.parse(json.getAsString()))
            .registerTypeAdapter(LocalTime.class, (JsonSerializer<LocalTime>) (time, type, context) -> new JsonPrimitive(time.toString()))
            // Duration (salva em segundos)
            .registerTypeAdapter(Duration.class, (JsonSerializer<Duration>) (duration, type, context) -> new JsonPrimitive(duration.toSeconds()))
            .registerTypeAdapter(Duration.class, (JsonDeserializer<Duration>) (json, type, context) -> {
                try {
                    return Duration.ofSeconds(json.getAsLong());
                } catch (Exception e) {
                    throw new JsonParseException(e);
                }
            })
            .setPrettyPrinting()
            .create();

    /**
     * Salva os dados do hospital no arquivo JSON. Cria a pasta "database" se
     * não existir.
     */
    public static void salvar(Object dados) {
        salvar(dados, CAMINHO_ARQUIVO);
    }

    public static void salvar(Object dados, Path caminho) {
        try {
            Files.createDirectories(caminho.toAbsolutePath().getParent());

            try (FileWriter writer = new FileWriter(caminho.toFile())) {
                gson.toJson(dados, writer);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(ERRO_GRAVACAO, e);
        } catch (JsonIOException e) {
            if (e.getCause() instanceof IOException causa) {
                throw new UncheckedIOException(ERRO_GRAVACAO, causa);
            }
            throw e;
        }
    }

    /**
     * Carrega os dados do hospital do arquivo JSON. Se o arquivo não existir ou
     * estiver inválido, cria dados default.
     */
    public static HospitalData carregar() {
        return carregar(CAMINHO_ARQUIVO);
    }

    public static HospitalData carregar(Path caminho) {
        File arquivo = caminho.toFile();

        if (!arquivo.exists()) {
            HospitalData dadosDefault = HospitalData.criarComDadosDefault();
            salvar(dadosDefault, caminho);
            return dadosDefault;
        }

        try (FileReader reader = new FileReader(arquivo)) {

                HospitalData dadosCarregados = gson.fromJson(reader, HospitalData.class);

                if (dadosCarregados == null) {
                        HospitalData dadosDefault = HospitalData.criarComDadosDefault();
                        salvar(dadosDefault, caminho);
                        return dadosDefault;
                }

                // Reconstruir primeiro as consultas da agenda, usadas no atendimento.
                for (Medico m : dadosCarregados.getMedicos()) {
                        if (m.getAgenda() != null) {
                            m.getAgenda().setMedico(m);
                            for (Consulta c : m.getAgenda().getConsultas()) {
                                c.reconstruirReferencias(dadosCarregados.getMedicos(), dadosCarregados.getPacientes());
                            }
                        }
                }
        
                dadosCarregados.getConsultas().replaceAll(c -> reconciliarConsulta(c, dadosCarregados));
        
                for (Paciente p : dadosCarregados.getPacientes()) {
                        if (p.getHistorico() != null) {
                            var historico = p.getHistorico();
                            var medicos = dadosCarregados.getMedicos();
                            var pacientes = dadosCarregados.getPacientes();
                            historico.reconstruirConsultas(medicos, pacientes);
                            historico.getAtestados().forEach(a -> a.reconstruir(medicos, pacientes));
                            historico.getExames().forEach(e -> e.reconstruir(medicos, pacientes));
                            historico.getReceitas().forEach(r -> r.reconstruir(medicos, pacientes));
                        }
                    }
                    return dadosCarregados;
        } catch (IOException | JsonParseException e) {
            // Em caso de erro de leitura ou JSON inválido, retorna dados default
            HospitalData dadosDefault = HospitalData.criarComDadosDefault();
            salvar(dadosDefault, caminho);
            return dadosDefault;
        }
    }

    private static Consulta reconciliarConsulta(Consulta consulta, HospitalData dados) {
        consulta.reconstruirReferencias(dados.getMedicos(), dados.getPacientes());
        Medico medico = consulta.getMedico();
        if (consulta.isDisponivel() || medico == null || medico.getAgenda() == null) {
            return consulta;
        }

        List<Consulta> correspondencias = medico.getAgenda().getConsultas().stream()
                .filter(c -> c.getStatus() == consulta.getStatus() && c.mesmoAtendimento(consulta))
                .limit(2)
                .toList();
        return correspondencias.size() == 1 ? correspondencias.get(0) : consulta;
    }
}
