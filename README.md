# Movix — controle de semáforos com PPO

MVP iniciado como projeto de faculdade. O núcleo em Java treina e avalia um agente PPO no SUMO. Os cenários de Jundiaí modelam cruzamentos reais em simulação.

A pasta [site/](site/) contém a apresentação web do MVP e uma demonstração interativa. Abra `site/index.html` em um navegador para ver a página. O exemplo visual roda em JavaScript e usa uma regra adaptativa ilustrativa. O agente PPO roda no projeto Java.

MVP em Java que treina um agente PPO para controlar um cruzamento simulado no SUMO e compara o resultado com planos de tempo fixo (Webster com plano único e com plano por período) e com uma regra atuada simples baseada em detector.

Pergunta de pesquisa: **o PPO supera o tempo fixo?** Os números medidos estão em [docs/resultados.md](docs/resultados.md). A definição do problema está em [docs/mdp.md](docs/mdp.md).

## Escopo

- 1 cruzamento, 4 aproximações de 1 faixa, 2 fases verdes, 1 agente.
- Observação: filas paradas, fase atual, tempo de verde e veículos a até 30 m da linha de retenção.
- Ações: manter ou trocar a fase, com decisão a cada 1 s. As regras de segurança (verde mínimo e máximo, amarelo, all-red) ficam fora do agente.
- Recompensa: menos o tempo parado acumulado.
- 3 cenários de avaliação: balanceado, via principal pesada e demanda variável.

A v3 aplica o mesmo método a um cruzamento real, a Av. Humberto Cereser × Av. José Mezzalira (Caxambu, Jundiaí-SP), com 3 fases, demanda estimada, pulo de fases sem demanda, pré-treino imitando a regra atuada e uma observação maior (tempo sem verde de cada fase, veículos na faixa inteira e tempo de travessia da zona do detector). O mesmo método foi repetido em um segundo cruzamento, a Av. Nove de Julho × Av. Prefeito Luís Latorre, com 3 faixas por sentido e 4 fases.

## Requisitos

- JDK 25
- SUMO 1.27.1, com a variável `SUMO_HOME` apontando para a instalação
- Windows x86-64 (o `pom.xml` usa o PyTorch nativo de CPU para essa plataforma)

O Maven não precisa estar instalado: o projeto usa o Maven Wrapper.

## Como rodar

Todos os comandos são executados na raiz do projeto.

Rodar os testes:

```bash
.\mvnw.cmd test
```

Validar o PPO em um ambiente simples:

```bash
.\run.cmd cartpole
```

Medir o fluxo de saturação usado pelo Webster:

```bash
.\run.cmd calibrate
```

Treinar um agente (`<seed> <passos>`):

```bash
.\run.cmd train 1 327680
```

Comparar o Webster e a regra atuada com os modelos treinados (`<primeira-seed> <quantidade> <modelos...>`):

```bash
.\run.cmd evaluate 6001 30 runs\train-seed1\model runs\train-seed2\model runs\train-seed3\model
```

Rodar apenas os controladores sem modelo (grava em `runs/baseline-<seed>`):

```bash
.\run.cmd evaluate 6001 30
```

Treinar no cruzamento do Caxambu, com pré-treino imitando a regra atuada:

```bash
.\run.cmd train-caxambu-imitacao 1 327680
```

Avaliar no Caxambu (sem modelos, grava em `runs/caxambu-baseline-<seed>`):

```bash
.\run.cmd evaluate-caxambu 9001 30 runs\caxambu-imitacao-train-seed1\model
```

O segundo cruzamento real, Av. Nove de Julho × Av. Prefeito Luís Latorre, usa os mesmos comandos com `latorre` no lugar de `caxambu`:

```bash
.\run.cmd train-latorre-imitacao 1 327680
```

```bash
.\run.cmd evaluate-latorre 13001 30 runs\latorre-imitacao-train-seed1\model
```

A rede da Latorre é importada do OpenStreetMap (© colaboradores do OpenStreetMap, licença ODbL). Para gerá-la de novo a partir de `sumo/latorre.osm`:

```bash
sumo\latorre-gerar.cmd
```

## Demonstração no SUMO-GUI

A pasta `demo/` tem um atalho para cada cruzamento e cenário: `caxambu-leve.cmd`, `caxambu-moderado.cmd`, `caxambu-alto.cmd`, `caxambu-pico.cmd`, `caxambu-dinamico.cmd` e os mesmos com `latorre`. Basta dar dois cliques. O SUMO-GUI abre enquadrado no cruzamento, com o PPO escolhido controlando o semáforo.

- **Tempo real:** cada segundo simulado leva um segundo de relógio. A janela de comandos mostra, a cada minuto, o tempo simulado e o de relógio, para conferir.
- **Movimento contínuo:** na demonstração, cada segundo é dividido em 10 passos de 0,1 s, para os carros não andarem aos saltos. O semáforo continua decidindo a cada segundo, mas os carros se comportam um pouco diferente do treino e da avaliação (passo de 1 s), então os números da demonstração não substituem os resultados.
- **Duração:** 1 hora de chegadas de veículos e mais 15 minutos para a rede esvaziar. Para parar antes, feche a janela de comandos.
- **Cenários:** leve (carga de 50%, só para a demonstração), moderado (70%), alto (85%), pico (95%) e dinâmico (carga e divisão mudando ao longo da hora).
- **Outro controlador:** os atalhos aceitam `ppo`, `atuado` ou `webster`, e uma seed. Exemplo: `demo\latorre-pico.cmd webster`.
- **Requisito:** os modelos escolhidos precisam estar em `runs/caxambu-imitacao-train-seed1/model` e `runs/latorre-imitacao-train-seed1/model`. Na primeira vez, o projeto é compilado antes de abrir.

O mesmo pela linha de comando:

```bash
.\run.cmd demo latorre dinamico ppo 1
```

## Saídas

| Arquivo | Conteúdo |
|---|---|
| `runs/train-seed<N>/progress.csv` | Métricas de cada atualização do PPO |
| `runs/train-seed<N>/model/` | Pesos da rede (vale o arquivo de maior número) |
| `runs/evaluation-<seed>/results.csv` | Uma linha por controlador, cenário e seed |
| `runs/evaluation-<seed>/summary.csv` | Média e desvio padrão por cenário e controlador |
| `runs/baseline-<seed>/` | Os mesmos dois arquivos, só com os controladores sem modelo |
| `runs/caxambu-imitacao-train-seed<N>/` | Treino no Caxambu: `model-imitation/` é a cópia da regra e `model/` é o modelo depois do PPO |
| `runs/caxambu-evaluation-<seed>/` | Avaliação no Caxambu, com os mesmos dois arquivos de resultado |

A pasta `runs/` não é versionada.

## Reprodução

| Conjunto de seeds | Uso |
|---|---|
| `seed_de_treino × 1.000.000 + episódio` | Treino |
| 4001 em diante | Validação e ajustes |
| 5001 em diante | Somente o resultado da v1 |
| 6001 em diante | Somente o resultado da v2 |
| 7001 em diante | Ajustes da v3 (Caxambu) |
| 8001 em diante | Somente a 1ª avaliação da v3 (Caxambu) |
| 9001 em diante | Somente o resultado final da v3 (Caxambu) |
| 10001 em diante | Ajustes na Nove de Julho × Latorre, rede simplificada |
| 11001 em diante | Somente o resultado na Nove de Julho × Latorre, rede simplificada |
| 12001 em diante | Ajustes na Nove de Julho × Latorre, geometria real com 3 faixas na Latorre |
| 13001 em diante | Somente o resultado na Nove de Julho × Latorre, geometria real com 3 faixas na Latorre |
| 14001 em diante | Ajustes na Nove de Julho × Latorre, geometria real com 2 faixas na Latorre |
| 15001 em diante | Somente o resultado final na Nove de Julho × Latorre, 2 faixas na Latorre |

A v1 (7 valores de observação, decisão a cada 5 s) só pode ser reproduzida a partir do commit `ee2ac21`, porque a observação e o GAE mudaram.

## Estrutura do código

| Pacote | Responsabilidade |
|---|---|
| `movix.rl` | PPO: rede ator-crítico, GAE, perda, buffer, laço de treino, pré-treino por imitação e CartPole |
| `movix.sim` | Integração com o SUMO via libsumo |
| `movix.env` | Regras do semáforo e ambiente de aprendizado |
| `movix.scenario` | Cenários de demanda e geração das rotas |
| `movix.control` | Controladores: tempo fixo, Webster, plano por período, atuado e PPO |
| `movix.eval` | Execução da avaliação e cálculo das métricas |
| `movix.app` | Comandos de linha |
