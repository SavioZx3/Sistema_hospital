# DP-01 — Observer no Sistema Hospitalar

O Sistema Hospitalar é uma aplicação acadêmica Java/Swing. O DP-01 trata dos avisos de agendamento, cancelamento e falta destinados aos médicos, da sua persistência em JSON e da sua apresentação no módulo médico.

## Diagnóstico e decisão

Na [baseline anterior ao Observer](https://github.com/SavioZx3/Sistema_hospital/tree/9d85303/Hospital/src/main/java/ufjf/dcc025/hospital), os métodos `agendar`, `cancelarConsulta` e `registrarFalta` chamavam diretamente os métodos de aviso da agenda do médico em `Consulta.java`. `Agenda.marcarConsulta` repetia o aviso de agendamento, e `Agenda.cancelarConsultaNaAgenda` repetia o de cancelamento. O fluxo de cancelamento de `SecretariaInterface` também acionava o aviso diretamente após a chamada à fachada.

As flags `houveAgendamento`, `houveCancelamento` e `houveFalta` agrupavam ocorrências do mesmo tipo em um booleano. `MedicoInterface` consumia os avisos ao ser aberta, e `Agenda.consumirNotificacoes()` limpava as flags. Para conectar outro consumidor, era preciso alterar pontos que conheciam a agenda ou compartilhar esse estado agregado. O mecanismo não registrava um histórico individual com data, identidade e leitura.

| Alternativa | Avaliação no contexto do projeto |
|---|---|
| Manter o mecanismo anterior | Preservaria o aviso agregado e manteria a dependência direta entre a consulta e a agenda para avisar o médico. |
| Centralizar a lógica em um serviço chamado diretamente | Concentraria a conversão dos avisos, mas o chamador ainda precisaria conhecer e acionar o serviço ou coordenar explicitamente outros consumidores. |
| Observar os eventos de consulta | Permite publicar transições para um contrato genérico e deixar a geração do aviso a cargo de um consumidor inscrito. |
| Observar mudanças da central | Permite atualizar contador e histórico pelo CPF afetado depois da gravação, preservando a independência das telas em relação ao fluxo de consultas. |

Foram adotadas as duas últimas opções. A primeira comunicação descreve **uma transição de consulta em memória**. A segunda informa **que houve uma mudança gravada para um destinatário** e permite que cada tela consulte novamente a fachada. O Observer reduziu a dependência direta dos produtores em relação aos consumidores. A identidade, o histórico, a leitura e os filtros decorrem do modelo de notificação, da persistência e da apresentação implementados.

## Participantes e responsabilidades

| Participante GoF | Domínio | Apresentação |
|---|---|---|
| Subject e ConcreteSubject | [`Consulta`](../Hospital/src/main/java/ufjf/dcc025/hospital/domain/consulta/Consulta.java) | [`CentralNotificacoes`](../Hospital/src/main/java/ufjf/dcc025/hospital/domain/notificacao/CentralNotificacoes.java) |
| Observer | [`ConsultaObserver`](../Hospital/src/main/java/ufjf/dcc025/hospital/domain/consulta/ConsultaObserver.java) | [`NotificacaoObserver`](../Hospital/src/main/java/ufjf/dcc025/hospital/domain/notificacao/NotificacaoObserver.java) |
| ConcreteObserver | [`ServicoNotificacao`](../Hospital/src/main/java/ufjf/dcc025/hospital/application/service/ServicoNotificacao.java) | [`MedicoInterface`](../Hospital/src/main/java/ufjf/dcc025/hospital/presentation/view/medico/MedicoInterface.java) e [`NotificacoesView`](../Hospital/src/main/java/ufjf/dcc025/hospital/presentation/view/notificacao/NotificacoesView.java) |
| Informação comunicada | Instância da consulta e [`EventoConsulta`](../Hospital/src/main/java/ufjf/dcc025/hospital/domain/consulta/EventoConsulta.java) | CPF normalizado do destinatário alterado |

- [`Agenda`](../Hospital/src/main/java/ufjf/dcc025/hospital/domain/consulta/Agenda.java) administra horários, verifica a identidade das consultas gerenciadas e propaga o observador configurado pela aplicação.
- [`HospitalFacade`](../Hospital/src/main/java/ufjf/dcc025/hospital/application/facade/HospitalFacade.java) configura o serviço nas agendas, expõe operações e inscrições para as telas, grava os dados e coordena a publicação.
- [`HospitalData`](../Hospital/src/main/java/ufjf/dcc025/hospital/infrastructure/persistence/HospitalData.java) mantém a coleção persistida que a central usa diretamente. A visão da tabela reflete a consulta atual à fachada.
- [`Persistencia`](../Hospital/src/main/java/ufjf/dcc025/hospital/infrastructure/persistence/Persistencia.java) lê, escreve, valida os registros e reconstrói as referências.
- [`Notificacao`](../Hospital/src/main/java/ufjf/dcc025/hospital/domain/notificacao/Notificacao.java) representa o aviso individual. [`TipoNotificacao`](../Hospital/src/main/java/ufjf/dcc025/hospital/domain/notificacao/TipoNotificacao.java) classifica o conteúdo do aviso. `EventoConsulta` identifica a transição que disparou a publicação.

### Classes do Observer de domínio

```mermaid
classDiagram
    Consulta --> ConsultaObserver : observadores
    Consulta ..> EventoConsulta : publica
    ConsultaObserver ..> EventoConsulta : recebe
    ConsultaObserver <|.. ServicoNotificacao : implementa
    Agenda --> Consulta : horários
    Agenda --> ConsultaObserver : propaga inscrição
    ServicoNotificacao --> CentralNotificacoes : registra
    ServicoNotificacao ..> Notificacao : cria
```

### Classes do Observer de apresentação

```mermaid
classDiagram
    CentralNotificacoes --> NotificacaoObserver : inscrições por CPF
    NotificacaoObserver <|.. MedicoInterface : implementa
    NotificacaoObserver <|.. NotificacoesView : implementa
    MedicoInterface --> NotificacoesView : mantém janela associada
    MedicoInterface --> HospitalFacade : inscrição e contagem
    NotificacoesView --> HospitalFacade : inscrição, histórico e leitura
    HospitalFacade --> CentralNotificacoes : coordena publicação
```

### Visão integrada

```mermaid
flowchart LR
    A[Agenda] -->|propaga inscrição| C[Consulta]
    C -->|EventoConsulta| S[ServicoNotificacao]
    S -->|registra Notificacao| N[CentralNotificacoes]
    D[HospitalData] -->|fornece a coleção| N
    F[HospitalFacade] -->|salva HospitalData| P[Persistencia]
    P --> J[(JSON)]
    F -->|confirma publicação| N
    N -->|CPF alterado| M[MedicoInterface]
    N -->|CPF alterado| V[NotificacoesView]
    M -->|consulta contador| F
    V -->|consulta histórico e marca leitura| F
```

As dependências de código seguem os contratos do domínio. Em execução, a fachada fornece ao serviço a função que verifica se a consulta é gerenciada. A ligação é circunscrita à instância do hospital. A central conhece observadores pelo contrato e as telas acessam o estado pela fachada. As referências em memória entre esses objetos ficam fora do JSON.

## Sequências

### Agendamento

```mermaid
sequenceDiagram
    participant F as HospitalFacade
    participant A as Agenda
    participant Q as Consulta
    participant S as ServicoNotificacao
    participant N as CentralNotificacoes
    participant P as Persistencia
    participant V as Observadores visuais
    Note over F: Valida vínculo, paciente e médico ativo
    F->>A: marcarConsulta(consulta, paciente)
    A->>Q: agendar(paciente)
    Note over Q: Valida e altera o estado para AGENDADA
    Q->>S: atualizar(consulta, AGENDAMENTO)
    Note over S: Valida contexto, identifica o médico e cria o aviso
    S->>N: registrarNotificacao(notificacao)
    Note over N: Armazena e marca o CPF como pendente
    Note over F: Inclui a consulta na lista geral se necessário
    F->>P: salvar(dados, caminhoDados)
    P-->>F: gravação concluída
    F->>N: publicarMudancasPersistidas()
    N->>V: atualizar(cpf)
    V->>F: consulta contador ou histórico na EDT
```

### Marcação de leitura

```mermaid
sequenceDiagram
    actor M as Médico
    participant V as NotificacoesView
    participant F as HospitalFacade
    participant N as CentralNotificacoes
    participant P as Persistencia
    participant O as Contador e histórico
    M->>V: marca notificação selecionada
    V->>F: marcarNotificacaoComoLida(cpf, id)
    F->>N: marcarComoLida(cpf, id)
    alt Houve alteração
        Note over N: Preserva UUID e histórico, registra CPF pendente
        F->>P: salvar(dados, caminhoDados)
        P-->>F: gravação concluída
        F->>N: publicarMudancasPersistidas()
        N->>O: atualizar(cpf)
        O->>F: consulta estado atualizado na EDT
    else Estado já lido ou registro fora da seleção
        N-->>F: false
    end
```

### Falha de gravação e salvamento posterior

```mermaid
sequenceDiagram
    participant F as HospitalFacade
    participant N as CentralNotificacoes
    participant P as Persistencia
    participant V as Observadores visuais
    Note over N: Alteração em memória e CPF pendente
    F->>P: salvar(dados, caminhoDados)
    P-->>F: UncheckedIOException
    Note over F,N: Exceção propagada, sem publicação confirmada
    Note over N: Alteração e CPF continuam em memória
    opt Salvamento posterior bem-sucedido
        F->>P: salvar(dados, caminhoDados)
        P-->>F: gravação concluída
        F->>N: publicarMudancasPersistidas()
        N->>V: atualizar(cpf)
    end
```

## Ciclo de vida e persistência

1. A fachada configura `Agenda.configurarObservadorConsultas()` após a carga ou o cadastro de um médico. A agenda inscreve horários válidos do seu médico e propaga a inscrição para inclusões manuais e geração de grade. O filtro combina identidade da consulta e do médico, presença na agenda e validade do horário. A agenda rejeita o vínculo da mesma instância a outro contexto. O cancelamento conserva o horário e a inscrição. A remoção ou regeneração que invalida o horário limpa seus observadores.
2. `Persistencia.carregar()` valida os dados e reconstrói as referências. A reconciliação reutiliza a consulta da agenda quando encontra uma correspondência única na lista geral de consultas. A fachada inscreve o serviço nas instâncias gerenciadas. O carregamento e as inscrições por si sós não publicam eventos.
3. Consultas e destinatários usam conjuntos para impedir duplicações. Os Subjects entregam a partir de cópias das inscrições, de modo que a auto-remoção durante a entrega passe a valer nas publicações seguintes. Exceções de execução são registradas em log e os demais observadores continuam sendo chamados.
4. A interface médica registra o contador depois de construir os componentes. Cada janela `NotificacoesView` registra o histórico para o mesmo CPF autenticado. O botão reutiliza a janela aberta. `dispose()` desinscreve cada observador e a interface proprietária descarta a central associada. O logout passa por esse mesmo descarte. Uma atualização agendada para a EDT verifica se a inscrição continua ativa antes de consultar a fachada ou atualizar a tela.

O JSON mantém uma lista `notificacoes` com `id` (UUID), `cpfDestinatario`, `tipo`, `mensagem`, `dataHora` (ISO local) e `lida`. A leitura preserva o UUID e o conteúdo, atualizando apenas o estado. A carga valida os atributos e rejeita IDs duplicados. Arquivos sem a lista nascem com a coleção vazia. O Gson ignora as antigas flags, que deixaram de existir nas novas gravações. As inscrições de consulta são transitórias. A instância da central em `HospitalData` também é transitória, mantendo fora do JSON as telas, inscrições e mudanças pendentes.

O registro e as leituras que mudam estado marcam o CPF como pendente. `salvarAlteracoes()` chama `publicarMudancasPersistidas()` após gravar. A central copia e limpa o lote confirmado antes dos callbacks, de modo que uma nova alteração durante a entrega, inclusive para o mesmo CPF, permaneça pendente. Uma operação direta no domínio pode gerar uma notificação em memória e aguardar o próximo salvamento da fachada.

## Interface, benefícios e limites

O botão **Notificações (n)** consulta a contagem atual. A janela não modal mostra tipo, mensagem, data e estado por registro, com filtros **Todas** e **Não lidas**. Os comandos de leitura individual e coletiva preservam o histórico. Abrir e fechar a janela ou entrar no módulo não marca avisos como lidos. A atualização preserva o filtro e tenta manter a seleção pelo UUID e a posição de rolagem. A comunicação acontece por evento no mesmo contexto da aplicação.

A separação entre transição, geração do aviso e apresentação permite testar cada comunicação e conectar novos observadores sem editar os produtores. O isolamento por CPF, a leitura explícita e o histórico individual são comportamentos verificados. A expansão para outros destinatários é uma possibilidade do contrato genérico, enquanto os avisos de consulta atuais destinam-se somente a médicos.

A solução acrescentou classes, gerenciamento de inscrições, coordenação com a gravação e tratamento de falhas nos callbacks. A escrita direta em JSON pode deixar memória e disco divergentes e a tela pode ficar desatualizada após uma falha. Uma falha do serviço pode deixar a operação concluída sem aviso. A EDT protege a execução das atualizações Swing. As coleções de domínio continuam sem garantia geral de acesso concorrente. A aplicação opera com uma sessão por vez, e as atualizações ficam restritas ao mesmo processo e à mesma fachada.

## Cobertura comportamental

Os nomes indicados abaixo correspondem a testes ou conjuntos de asserções localizáveis nos arquivos citados. A coluna de avaliação indica o resultado da revisão ao final do DP-01.5.

| Comportamento | Teste e evidência | Avaliação | Ação necessária |
|---|---|---|---|
| Transições, estado visível, deduplicação e remoção | [ConsultaObserverTest](../Hospital/src/test/java/test/ConsultaObserverTest.java) compara a sequência exata dos três eventos, os estados observados e as entregas após remoção, inclusive de dentro de um callback | Suficiente | Auto-remoção adicionada no DP-01.5 |
| Rejeições, invalidação e falha de observador de domínio | `ConsultaObserverTest` confirma lista vazia após rejeições e confirma estado e evento no observador seguinte após erro. [IntegridadeAgendamentoTest](../Hospital/src/test/java/test/IntegridadeAgendamentoTest.java) compara estado, histórico, avisos e bytes do JSON antes e depois de operações rejeitadas | Suficiente | Preservar |
| Horários manuais, gerados, substituídos e médicos reativados | [NotificacoesHospitalTest](../Hospital/src/test/java/test/NotificacoesHospitalTest.java) verifica a rejeição de horários retirados, aviso após reativação e isolamento de agenda, médico e fachada. [CicloAtivacaoMedicoTest](../Hospital/src/test/java/ufjf/dcc025/hospital/application/facade/CicloAtivacaoMedicoTest.java) confere horários invalidados, histórico, grade e notificações de ambos os médicos | Suficiente | Preservar |
| Reconstrução e identidade no carregamento | [ConsultaPersistenciaTest](../Hospital/src/test/java/test/ConsultaPersistenciaTest.java) usa `assertSame` na consulta reconciliada, compara IDs e leitura e agenda um horário recarregado. `NotificacoesHospitalTest` confirma ausência de publicação artificial após novo salvamento | Suficiente | Preservar |
| UUID, conteúdo, CPF, tipo, data, leitura e histórico | `NotificacoesHospitalTest` compara cada campo antes e após recarregar, confere histórico e rejeita JSON inválido sem regravar. [CentralNotificacoesTest](../Hospital/src/test/java/test/CentralNotificacoesTest.java) testa ordenação, imutabilidade dos resultados e isolamento | Suficiente | Preservar |
| Observer da central por CPF e agrupamento | `CentralNotificacoesTest` compara sequência de entregas, incluindo CPF formatado, remoção durante callback, destinatário sem inscritos e falha isolada. `NotificacoesHospitalTest` comprova agrupamento, destinatários distintos e conteúdo já salvo no callback | Suficiente | Preservar |
| Mudança do mesmo CPF dentro da entrega | `NotificacoesHospitalTest.preservaMudancaDoMesmoDestinatarioCriadaDuranteAPublicacao` compara memória e disco, exige segunda publicação após salvar e verifica ausência de duplicatas | Suficiente | Adicionado no DP-01.5 |
| Falha ao criar ou ler aviso e salvamento posterior | `publicaNotificacaoCriadaEmGravacaoFalhaApenasAposSalvarNovamente` verifica silêncio na falha, transição e UUID em memória, gravação posterior e comunicação confirmada. `publicaLeiturasEfetivasERecuperaMudancaPendenteAposFalha` cobre leitura individual, lote, coletiva e operações sem efeito | Suficiente | Complementado para criação no DP-01.5 |
| JSON separado do estado de observação | `ConsultaPersistenciaTest` e `NotificacoesHospitalTest` verificam ausência de flags, observadores, central, referências de inscrição e mudanças pendentes no JSON | Suficiente | Preservar |
| Swing, filtros, leitura, atualização, seleção, rolagem e descarte | [NotificacoesSwingVerificacao](../Hospital/src/test/java/test/NotificacoesSwingVerificacao.java) aciona os componentes reais, verifica conteúdo e seleção e testa reabertura, logout, isolamento e callbacks enfileirados | Suficiente no display virtual | Executar a verificação opcional com display |
| Comunicação distribuída e múltiplas sessões | Fora do escopo acadêmico | Não aplicável | Nenhuma |

### Achados e prioridade

| Classificação | Evidência e reprodução | Impacto e encaminhamento |
|---|---|---|
| Lacuna de testes | Auto-remoção em `Consulta`, alteração do mesmo CPF durante entrega e falha ao criar um aviso não tinham asserções específicas | A suíte poderia deixar passar perda ou duplicação de entregas. Os três casos receberam testes convencionais. |
| Lacuna de testes | A validação Swing anterior era externa à suíte e não reproduzia deterministicamente a atualização já na fila antes do descarte | Regressões de inscrição e atualização de telas descartadas seriam mais difíceis de observar. A verificação opcional força a ordem com a fila da EDT e registra inscrições pela fachada. |
| Limitação conhecida | Trocar o arquivo JSON por um diretório causa erro de escrita depois da mutação em memória, como mostra o teste de falha | Uma tela pode ficar desatualizada até um salvamento posterior bem-sucedido. A política aceita foi preservada e não requer intervenção nesta etapa. |
| Limitação conhecida | Um observador de consulta lança exceção após a transição no teste de falha | A operação segue e um aviso pode faltar se o serviço falhar. Mantém-se o log e a entrega aos demais. |

A revisão não identificou defeito relevante que exigisse correção do código de produção. A suíte convencional usa dados sintéticos e arquivos temporários nas integrações. As asserções conferem eventos, identidade, conteúdo, destinatários e estado observado no disco, além de contagens. Cenários que parecem semelhantes exercitam fronteiras distintas, como a falha no observador e a falha ao gravar. Foram preservados os testes de regras de negócio.

## Execução e histórico

A partir de `Hospital/`, com JDK e Maven instalados:

```bash
mvn clean test
xvfb-run -a mvn -Dtest=NotificacoesSwingVerificacao test
```

A verificação Swing é selecionada explicitamente e não integra a contagem convencional. Em um desktop com display já disponível, execute o segundo comando sem `xvfb-run`. Para gerar PNGs, acrescente `-Ddp01.capturas=/caminho/fora/do/repositorio`. A opção registra cinco estados: contador, histórico misto, filtro de pendentes, tela após leitura e estado vazio. A verificação usa dados temporários e descarta as janelas ao final. Operações controladas na mesma fachada demonstram a atualização enquanto a sessão médica está aberta. O teste de descarte agenda os callbacks fora da EDT, descarta as janelas antes de liberar a fila e verifica que os callbacks pendentes não consultaram a fachada.

No ambiente usado, a suíte convencional foi executada com Maven 3.9.12 e OpenJDK 21.0.13, com compilação `--release 17` do POM original. A versão de execução é 21, e o alvo de compatibilidade de compilação é 17. Usou-se o cache local com `-o` e o Xvfb extraído no workspace para a execução gráfica. A execução Swing é evidência dos cenários exercitados no display virtual. A renderização dos diagramas na interface do GitHub não foi exercitada.

| Etapa | Commit verificado | Testes aprovados | Origem do resultado |
|---|---|---:|---|
| Baseline anterior ao DP-01 | [`9d85303`](https://github.com/SavioZx3/Sistema_hospital/commit/9d85303) | 247 | Reportado |
| DP-01.1 | [`3394efc`](https://github.com/SavioZx3/Sistema_hospital/commit/3394efc1ae0592073a6299efc8e94f7adb76b186) | 255 | Reportado |
| DP-01.2 | [`3027e61`](https://github.com/SavioZx3/Sistema_hospital/commit/3027e614ba0f9707e0e75cbdacd308309fb5e806) | 266 | Reportado |
| DP-01.3 | [`091fe92`](https://github.com/SavioZx3/Sistema_hospital/commit/091fe92e199aeeb668bddf10412ac2f65ca00964) | 266 | Reportado |
| DP-01.4 | [`462fddb`](https://github.com/SavioZx3/Sistema_hospital/commit/462fddba13d5664ab249bb965975871d718ce91f) | 270 | Reproduzido na baseline do DP-01.5 |
| DP-01.5 | Alterações de teste e documentação em `feat/dp-01-1-observer` | 273 convencionais e 2 gráficos opcionais | Execuções separadas do DP-01.5 |

Os resultados reproduzidos tiveram zero falhas, erros ou testes ignorados. Os números indicam testes executados com sucesso. `CONTEXTO_PROJETO.md` e `RELATORIO_PROBLEMAS_SISTEMA_HOSPITAL.md` não estavam disponíveis. O diagnóstico original usa a revisão do Git indicada acima.

## Roteiro de demonstração acadêmica

1. Na baseline `9d85303`, abra `Consulta.agendar()` e `Agenda.marcarConsulta()` para mostrar a chamada direta e a duplicação. Mostre as flags e o consumo durante a abertura do módulo médico.
2. Na branch atual, abra `ConsultaObserver` e mostre que `Consulta.agendar()` altera o estado antes de `publicarEvento()`. Abra `ServicoNotificacao.atualizar()` e destaque a seleção de consultas gerenciadas e a criação de um aviso para o médico.
3. Mostre `HospitalFacade.salvarAlteracoes()` e depois `CentralNotificacoes.publicarMudancasPersistidas()`. Identifique `NotificacaoObserver` e siga os callbacks em `MedicoInterface` e `NotificacoesView` até a EDT.
4. Com dados sintéticos, abra o módulo médico, mostre o contador, abra a central, alterne o filtro e marque um item como lido. Confira o histórico e a persistência após reiniciar.
5. Execute `mvn -Dtest=NotificacoesHospitalTest#publicaFluxoCompletoApenasDepoisDePersistirEComAgrupamentoPorMedico test` em `Hospital/`. Mostre que o observador lê o JSON durante o callback e que os destinatários são notificados separadamente.
