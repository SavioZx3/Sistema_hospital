package ufjf.dcc025.hospital.infrastructure.persistence;

/*
        Mateus Gomes da Silva Matrícula: 202465565C 
        Marcos José De Oliveira Júnior Matrícula: 202135011 
        Sávio Machado Lima Matrícula: 202435014
 */

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonIOException;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.MalformedJsonException;

import ufjf.dcc025.hospital.domain.consulta.Consulta;
import ufjf.dcc025.hospital.domain.notificacao.Notificacao;
import ufjf.dcc025.hospital.domain.notificacao.TipoNotificacao;
import ufjf.dcc025.hospital.domain.usuario.Medico;
import ufjf.dcc025.hospital.domain.usuario.Paciente;
import ufjf.dcc025.hospital.domain.usuario.Usuario;
import ufjf.dcc025.hospital.domain.value.Cpf;
import ufjf.dcc025.hospital.domain.value.Email;
import ufjf.dcc025.hospital.exception.DadosInvalidosException;

import java.io.EOFException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.nio.file.StandardOpenOption.CREATE_NEW;
import static java.nio.file.StandardOpenOption.WRITE;

public class Persistencia {

    private static final String ERRO_GRAVACAO = "Não foi possível salvar os dados do hospital. "
            + "As alterações podem permanecer apenas em memória. A gravação no arquivo não foi confirmada.";

    private static final String ERRO_CARREGAMENTO = "Não foi possível carregar os dados do hospital. "
            + "O arquivo original não foi sobrescrito.";

    public static final Path CAMINHO_ARQUIVO = Path.of("database", "hospital_dados.json");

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
            .registerTypeAdapter(Cpf.class, (JsonDeserializer<Cpf>) (json, type, context) -> lerCpf(json))
            .registerTypeAdapter(Email.class, (JsonDeserializer<Email>) (json, type, context) -> lerEmail(json))
            .registerTypeAdapter(LocalDateTime.class, (JsonDeserializer<LocalDateTime>) (json, type, context)
                    -> LocalDateTime.parse(json.getAsString()))
            .registerTypeAdapter(LocalDateTime.class, (JsonSerializer<LocalDateTime>) (dataHora, type, context)
                    -> new JsonPrimitive(dataHora.toString()))
            .registerTypeAdapter(Notificacao.class, (JsonDeserializer<Notificacao>) (json, type, context)
                    -> lerNotificacao(json, context))
            .setPrettyPrinting()
            .create();

    private static Notificacao lerNotificacao(JsonElement json, JsonDeserializationContext context) {
        try {
            String idTexto = lerCampoTexto(json, "id");
            UUID id = UUID.fromString(idTexto);
            if (!id.toString().equalsIgnoreCase(idTexto)) {
                throw new IllegalArgumentException("Formato de UUID inválido.");
            }
            String cpf = lerCampoTexto(json, "cpfDestinatario");
            TipoNotificacao tipo = TipoNotificacao.valueOf(lerCampoTexto(json, "tipo"));
            String mensagem = lerCampoTexto(json, "mensagem");
            LocalDateTime dataHora = context.deserialize(
                    new JsonPrimitive(lerCampoTexto(json, "dataHora")), LocalDateTime.class);
            JsonObject objeto = json.getAsJsonObject();
            JsonElement lida = objeto.get("lida");
            if (lida == null || !lida.isJsonPrimitive() || !lida.getAsJsonPrimitive().isBoolean()) {
                throw new JsonParseException("Estado de leitura ausente ou inválido.");
            }
            return Notificacao.reconstituir(id, cpf, tipo, mensagem, dataHora, lida.getAsBoolean());
        } catch (IllegalArgumentException | DateTimeException | DadosInvalidosException | JsonParseException e) {
            throw new JsonParseException("Notificação inválida. " + e.getMessage(), e);
        }
    }

    private static Cpf lerCpf(JsonElement json) {
        try {
            return new Cpf(lerCampoTexto(json, "numero"));
        } catch (DadosInvalidosException e) {
            throw new JsonParseException("CPF cadastral inválido.", e);
        }
    }

    private static Email lerEmail(JsonElement json) {
        try {
            return new Email(lerCampoTexto(json, "endereco"));
        } catch (DadosInvalidosException e) {
            throw new JsonParseException("E-mail cadastral inválido.", e);
        }
    }

    private static String lerCampoTexto(JsonElement json, String campo) {
        JsonElement valor = json.isJsonObject() ? json.getAsJsonObject().get(campo) : null;
        if (valor == null || !valor.isJsonPrimitive() || !valor.getAsJsonPrimitive().isString()) {
            throw new JsonParseException("Campo de texto ausente ou inválido: " + campo + ".");
        }
        return valor.getAsString();
    }

    /**
     * Salva os dados do hospital no arquivo JSON. Cria a pasta "database" se
     * não existir.
     */
    public static void salvar(Object dados) {
        salvar(dados, CAMINHO_ARQUIVO);
    }

    public static void salvar(Object dados, Path caminho) {
        salvar(dados, caminho, false);
    }

    private static void salvar(Object dados, Path caminho, boolean somenteNovoArquivo) {
        try {
            Files.createDirectories(caminho.toAbsolutePath().getParent());

            try (Writer writer = somenteNovoArquivo
                    ? new OutputStreamWriter(Files.newOutputStream(caminho, CREATE_NEW, WRITE))
                    : new FileWriter(caminho.toFile())) {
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
     * Carrega os dados do hospital e cria dados padrão somente se o arquivo não existir.
     */
    public static HospitalData carregar() {
        return carregar(CAMINHO_ARQUIVO);
    }

    /**
     * Carrega e reconstrói os dados do arquivo informado.
     *
     * @throws UncheckedIOException se a leitura ou a gravação inicial falhar
     * @throws JsonParseException se o arquivo estiver vazio ou contiver dados inválidos
     */
    public static HospitalData carregar(Path caminho) {
        if (Files.notExists(caminho, NOFOLLOW_LINKS)) {
            HospitalData dadosDefault = HospitalData.criarComDadosDefault();
            salvar(dadosDefault, caminho, true);
            return dadosDefault;
        }

        HospitalData dados = lerDados(caminho);
        validarDadosCarregados(dados);
        reconstruirReferencias(dados);
        return dados;
    }

    private static HospitalData lerDados(Path caminho) {
        try (JsonReader reader = new JsonReader(new FileReader(caminho.toFile()))) {
            if (reader.peek() == JsonToken.END_DOCUMENT) {
                return null;
            }

            // O Gson 2.10.1 habilita a leitura leniente em fromJson.
            HospitalData dados = gson.getAdapter(HospitalData.class).read(reader);
            if (reader.peek() != JsonToken.END_DOCUMENT) {
                throw new JsonParseException("Há conteúdo após o objeto de dados do hospital.");
            }
            return dados;
        } catch (EOFException | MalformedJsonException | IllegalStateException e) {
            throw new JsonParseException(ERRO_CARREGAMENTO + " O JSON é inválido.", e);
        } catch (IOException e) {
            throw new UncheckedIOException(ERRO_CARREGAMENTO, e);
        } catch (JsonParseException e) {
            // Adaptadores do Gson podem encapsular falhas de leitura.
            if (e.getCause() instanceof IOException causa
                    && !(causa instanceof EOFException || causa instanceof MalformedJsonException)) {
                throw new UncheckedIOException(ERRO_CARREGAMENTO, causa);
            }
            throw new JsonParseException(ERRO_CARREGAMENTO + " " + e.getMessage(), e);
        }
    }

    private static void validarDadosCarregados(HospitalData dados) {
        if (dados == null) {
            throw new JsonParseException(ERRO_CARREGAMENTO + " O arquivo está vazio ou contém JSON nulo.");
        }

        if (dados.getMedicos() == null || dados.getPacientes() == null
                || dados.getRecepcionistas() == null || dados.getConsultas() == null) {
            throw new JsonParseException(ERRO_CARREGAMENTO + " Uma coleção essencial está nula.");
        }

        try {
            dados.getCentralNotificacoes();
        } catch (DadosInvalidosException e) {
            throw new JsonParseException(ERRO_CARREGAMENTO + " " + e.getMessage(), e);
        }

        Set<String> cpfs = new HashSet<>();
        Set<Email> emails = new HashSet<>();
        for (List<? extends Usuario> usuarios : List.of(dados.getMedicos(), dados.getPacientes(), dados.getRecepcionistas())) {
            for (Usuario usuario : usuarios) {
                if (usuario == null || usuario.getCpf() == null || usuario.getEmail() == null) {
                    throw new JsonParseException(ERRO_CARREGAMENTO + " Usuário, CPF ou e-mail ausente.");
                }
                if (!cpfs.add(usuario.getCpf())) {
                    throw new JsonParseException(ERRO_CARREGAMENTO + " CPF cadastral duplicado.");
                }
                if (!emails.add(usuario.getEmail())) {
                    throw new JsonParseException(ERRO_CARREGAMENTO + " E-mail cadastral duplicado.");
                }
            }
        }
    }

    private static void reconstruirReferencias(HospitalData dados) {
        List<Medico> medicos = dados.getMedicos();
        List<Paciente> pacientes = dados.getPacientes();

        // Reconstruir primeiro as consultas da agenda, usadas no atendimento.
        for (Medico medico : medicos) {
            if (medico.getAgenda() != null) {
                medico.getAgenda().setMedico(medico);
                for (Consulta consulta : medico.getAgenda().getConsultas()) {
                    consulta.reconstruirReferencias(medicos, pacientes);
                }
            }
        }

        dados.getConsultas().replaceAll(consulta -> reconciliarConsulta(consulta, dados));

        for (Paciente paciente : pacientes) {
            if (paciente.getHistorico() != null) {
                var historico = paciente.getHistorico();
                historico.reconstruirConsultas(medicos, pacientes);
                historico.getAtestados().forEach(a -> a.reconstruir(medicos, pacientes));
                historico.getExames().forEach(e -> e.reconstruir(medicos, pacientes));
                historico.getReceitas().forEach(r -> r.reconstruir(medicos, pacientes));
            }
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
