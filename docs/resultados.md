# Resultados

## Resposta à pergunta de pesquisa em um cruzamento real (v3 final)

**Sim, o PPO superou o tempo fixo no Caxambu, com espera média de 51% a 84% menor. Contra a regra atuada, empatou:** ficou um pouco à frente em 3 dos 4 cenários, mas por margens que cabem na variação entre seeds.

Av. Humberto Cereser × Av. José Mezzalira (Caxambu, Jundiaí-SP), seeds 9001 a 9030. **A demanda é estimada:** não há contagem pública de veículos neste cruzamento.

| Cenário | Webster (s) | Regra atuada (s) | PPO escolhido (s) | Em relação ao Webster | Em relação à regra | Seeds melhores que a regra |
|---|---|---|---|---|---|---|
| Moderado (carga 70%) | 20,75 | 10,16 | 10,20 | −51% | +0,4% | 12 de 30 |
| Alto (carga 85%) | 32,71 | 14,80 | 14,67 | −55% | −0,9% | 19 de 30 |
| Pico (carga 95%) | 104,14 | 30,57 | 29,45 | −72% | −3,7% | 15 de 30 |
| Dinâmico | 91,09 | 15,55 | 14,94 | −84% | −3,9% | 17 de 30 |

O modelo escolhido não teve nenhum colapso (seed em que esperou mais de 10 s a mais que a regra) nas 120 simulações. Os outros dois treinos ainda colapsaram no pico: 5 e 3 vezes em 30 seeds.

### O que mudou desde a 1ª avaliação

A 1ª avaliação (seeds 8001+, mais abaixo) mostrou o PPO perdendo da regra no pico e no dinâmico. Quase toda a perda veio de 3 seeds com colapso, todas com a Mezzalira recebendo mais de 50% do fluxo crítico com carga acima de 90%. No treino, a Mezzalira nunca passava de 35%. Nas outras 28 seeds do dinâmico, o modelo escolhido ficou 0,2 s à frente da regra.

| Mudança | Motivo |
|---|---|
| Divisão do fluxo entre as fases sorteada a cada trecho do treino, com pelo menos 10% por fase | O treino precisa mostrar as situações que causaram os colapsos |
| Observação de 18 para 33 valores: tempo sem verde de cada fase, veículos na faixa inteira e tempo de travessia da zona de 30 m | Informações que a regra não usa e que indicam fase esperando há muito tempo e fila travada |
| Escolha do modelo com 50 seeds de ajuste (7001 a 7050) em vez de 10 | Os colapsos não apareciam em só 10 seeds |
| Resultado final em seeds novas (9001 a 9030) | As seeds 8001+ já tinham sido usadas |

O tempo de travessia é medido como faria uma câmera: o momento em que o veículo entra na zona de 30 m e o momento em que cruza a linha de retenção. Por faixa, vale o maior entre a média dos que cruzaram nos últimos 30 s e o tempo do veículo que está há mais tempo na zona, para que uma fila travada apareça mesmo sem ninguém cruzar.

Custo: cada treino passou de cerca de 19 para cerca de 42 minutos, com os 3 rodando ao mesmo tempo, porque cada veículo da zona é acompanhado segundo a segundo.

### Escolha do modelo (v3 final)

Seeds de ajuste 7001 a 7050, critério definido antes: menor soma das esperas médias nos 4 cenários.

| Controlador | Moderado (s) | Alto (s) | Pico (s) | Dinâmico (s) | Soma (s) | Colapsos no pico |
|---|---|---|---|---|---|---|
| Regra atuada | 10,11 | 14,12 | 28,69 | 13,84 | 66,76 | — |
| ppo-1 | 10,05 | 14,04 | 29,00 | 14,04 | 67,13 | 1 de 50 |
| ppo-2 | 10,08 | 14,15 | 33,43 | 14,05 | 71,71 | 9 de 50 |
| ppo-3 | 10,06 | 14,17 | 31,19 | 13,58 | 69,00 | 4 de 50 |

Nenhum modelo colapsou no dinâmico nessas 50 seeds.

### Médias (v3 final)

Valores no formato média ± desvio padrão, com 30 execuções por linha. A linha "PPO, 3 modelos" agrupa 90 execuções.

| Cenário | Controlador | Espera média (s) | Fila média (veículos) | Vazão (veículos) |
|---|---|---|---|---|
| Moderado | Webster | 20,75 ± 6,06 | 8,36 ± 2,24 | 1515,57 ± 44,65 |
| Moderado | Atuado | 10,16 ± 0,47 | 4,19 ± 0,28 | 1525,10 ± 45,25 |
| Moderado | PPO escolhido (ppo-1) | 10,20 ± 0,51 | 4,21 | 1524,6 |
| Moderado | PPO, 3 modelos | 10,23 ± 0,52 | 4,22 ± 0,30 | 1524,80 ± 44,65 |
| Alto | Webster | 32,71 ± 9,52 | 15,34 ± 3,55 | 1837,17 ± 43,93 |
| Alto | Atuado | 14,80 ± 1,69 | 7,33 ± 0,97 | 1849,50 ± 46,68 |
| Alto | PPO escolhido (ppo-1) | 14,67 ± 1,59 | 7,27 | 1850,3 |
| Alto | PPO, 3 modelos | 14,66 ± 1,57 | 7,26 ± 0,91 | 1850,01 ± 46,60 |
| Pico | Webster | 104,14 ± 37,33 | 29,91 ± 4,32 | 1971,60 ± 40,16 |
| Pico | Atuado | 30,57 ± 13,72 | 14,73 ± 4,68 | 2048,43 ± 36,03 |
| Pico | PPO escolhido (ppo-1) | 29,45 ± 11,24 | 14,96 | 2049,7 |
| Pico | PPO, 3 modelos | 32,58 ± 15,99 | 15,51 ± 5,03 | 2046,67 ± 35,55 |
| Dinâmico | Webster | 91,09 ± 37,57 | 22,45 ± 5,96 | 1386,67 ± 113,50 |
| Dinâmico | Atuado | 15,55 ± 6,71 | 5,70 ± 1,85 | 1434,47 ± 120,29 |
| Dinâmico | PPO escolhido (ppo-1) | 14,94 ± 5,12 | 5,61 | 1435,1 |
| Dinâmico | PPO, 3 modelos | 15,29 ± 6,28 | 5,68 ± 1,93 | 1434,99 ± 119,06 |

Nenhum veículo deixou de concluir a viagem.

### Comparação por modelo e por seed (v3 final)

Comparação na mesma seed. Diferença negativa significa que o PPO esperou menos. Todos os modelos foram melhores que o Webster em todas as seeds.

| Cenário | Modelo | Espera média (s) | Diferença para o Webster (s) | Diferença para a regra (s) | Seeds melhores que a regra | Colapsos |
|---|---|---|---|---|---|---|
| Moderado | ppo-1 | 10,20 | −10,55 | +0,04 | 12 de 30 | 0 |
| Moderado | ppo-2 | 10,28 | −10,47 | +0,12 | 13 de 30 | 0 |
| Moderado | ppo-3 | 10,21 | −10,53 | +0,05 | 12 de 30 | 0 |
| Alto | ppo-1 | 14,67 | −18,05 | −0,14 | 19 de 30 | 0 |
| Alto | ppo-2 | 14,70 | −18,02 | −0,11 | 14 de 30 | 0 |
| Alto | ppo-3 | 14,62 | −18,09 | −0,18 | 18 de 30 | 0 |
| Pico | ppo-1 | 29,45 | −74,69 | −1,12 | 15 de 30 | 0 |
| Pico | ppo-2 | 34,59 | −69,55 | +4,02 | 7 de 30 | 5 |
| Pico | ppo-3 | 33,71 | −70,42 | +3,15 | 6 de 30 | 3 |
| Dinâmico | ppo-1 | 14,94 | −76,15 | −0,61 | 17 de 30 | 0 |
| Dinâmico | ppo-2 | 15,64 | −75,45 | +0,09 | 19 de 30 | 0 |
| Dinâmico | ppo-3 | 15,29 | −75,80 | −0,26 | 15 de 30 | 0 |

### Limitações (v3 final)

- **É um empate, não uma vitória sobre a regra.** O PPO escolhido foi melhor que a regra em 12 a 19 das 30 seeds, perto de metade. Não foi feito teste de hipótese.
- **O resultado depende da escolha do modelo.** Dois dos três treinos ainda colapsam às vezes no pico. Sem as 50 seeds de ajuste, a escolha poderia ter caído em um deles.
- **Não foi medido qual informação nova ajudou.** A divisão sorteada no treino e a observação maior entraram juntas.
- **O PPO começa copiando a regra** e continua com taxa de aprendizado baixa, então fica perto dela por construção.
- **O teste de comportamento não foi refeito** para este modelo. A contagem de colapsos foi usada no lugar.
- **As premissas da 1ª avaliação continuam valendo:** demanda hipotética, geometria aproximada e Webster fraco neste cruzamento (detalhes abaixo).

### Reprodução (v3 final)

Suíte automatizada: 146 testes, todos passando.

```bash
.\run.cmd train-caxambu-imitacao 1 327680
```

```bash
.\run.cmd train-caxambu-imitacao 2 327680
```

```bash
.\run.cmd train-caxambu-imitacao 3 327680
```

```bash
.\run.cmd evaluate-caxambu 9001 30 runs\caxambu-imitacao-train-seed1\model runs\caxambu-imitacao-train-seed2\model runs\caxambu-imitacao-train-seed3\model
```

Os números vêm de `runs/caxambu-evaluation-9001/`. A escolha usou `runs/caxambu-evaluation-7001/` e `runs/caxambu-evaluation-7011/`.

# Segundo cruzamento: Av. Nove de Julho × Av. Prefeito Luís Latorre

## Resposta à pergunta de pesquisa (Latorre)

Mesmo método do Caxambu final, com a geometria do cruzamento importada do OpenStreetMap. **Contra o tempo fixo, o PPO ganhou com tráfego dinâmico (−28%) e no pico (−11%), mas perdeu com demanda constante moderada e alta (+56% e +26%). Contra a regra atuada, empatou:** ficou um pouco à frente em 3 cenários e atrás no alto.

Seeds 13001 a 13030. **A demanda é estimada**, como no Caxambu.

| Cenário | Webster (s) | Regra atuada (s) | PPO escolhido (s) | Em relação ao Webster | Em relação à regra | Seeds melhores que a regra |
|---|---|---|---|---|---|---|
| Moderado (carga 70%) | 19,64 | 31,06 | 30,58 | +56% | −1,5% | 20 de 30 |
| Alto (carga 85%) | 33,16 | 39,80 | 41,74 | +26% | +4,9% | 6 de 30 |
| Pico (carga 95%) | 67,00 | 62,35 | 59,34 | −11% | −4,8% | 19 de 30 |
| Dinâmico | 44,82 | 33,17 | 32,35 | −28% | −2,5% | 20 de 30 |

- **Contra o tempo fixo, o resultado depende da demanda.** O Webster recebe a demanda exata da hora. Com demanda constante moderada ou alta, ele ganhou em quase todas as seeds: o PPO foi melhor em 0 e 2 das 30. No pico, o PPO foi melhor em 25 das 30; no dinâmico, que é o caso realista, em 19 das 30.
- **Contra a regra atuada, é um empate.** As diferenças ficaram abaixo de 3 s, dentro da variação entre seeds. No alto, o modelo escolhido perdeu da regra em 24 das 30 seeds.
- **A vantagem sobre a regra encolheu em relação à rede simplificada.** Lá, o PPO tinha ficado 17,6% à frente da regra no pico e 11,1% no dinâmico; aqui, 4,8% e 2,5%. A causa não foi medida: a geometria real mudou várias coisas ao mesmo tempo (canteiro menor, alças de conversão livre, trechos reais das vias).
- **A escolha não acertou o melhor modelo para estas seeds.** Nas seeds finais, o ppo-3 teve soma 163,52 s, contra 164,01 s do ppo-1 escolhido. A diferença é pequena, e o critério foi definido antes.

## O que mudou em relação à rede simplificada

O método, os parâmetros do PPO, a regra atuada, a demanda e o tamanho da observação (81 valores) continuam iguais. Mudou só a rede:

| | Rede simplificada (seeds 11001+) | Geometria real (seeds 13001+) |
|---|---|---|
| Origem | Nós e vias desenhados à mão a partir do OpenStreetMap | Recorte do OpenStreetMap importado direto pelo `netconvert` (`sumo/latorre-gerar.cmd`) |
| Canteiro da Nove de Julho | 24 m por faixa | ~9 m: cabe 1 carro por faixa, e a fila de quem vai virar fica na aproximação |
| Conversões à direita | Todas no semáforo | 3 das 4 por alça livre, fora do semáforo |
| Vias | Braços retos de 300 m | Trechos reais, com curvas e ruas próximas dentro de ~200 m do cruzamento |
| Faixas observadas | Um trecho por faixa | Uma sequência de trechos por faixa, da linha de retenção para trás, porque o OpenStreetMap divide a via em pedaços (um deles com 2,2 m) |
| Fases 1 e 3 | Faixas do canteiro | Faixa da esquerda da aproximação e faixas do canteiro |

## Como foi medido (Latorre)

- 3 modelos treinados com seeds 1, 2 e 3, cerca de 56 minutos cada, com os 3 rodando ao mesmo tempo. Na imitação, a cópia acertou 99%, 92% e 99% das trocas de fase da regra.
- Modelo escolhido: **ppo-1** (treino com seed 1), pela menor soma das esperas médias nos 4 cenários nas seeds de ajuste 12001 a 12020. A escolha foi feita antes de rodar as seeds 13001+.
- 4 cenários × 30 seeds, iguais para todos os controladores: 600 simulações.

Seeds de ajuste (12001 a 12020). Colapso: seed em que o modelo esperou mais de 10 s a mais que a regra, contado nas 80 simulações de cada modelo.

| Controlador | Moderado (s) | Alto (s) | Pico (s) | Dinâmico (s) | Soma (s) | Colapsos |
|---|---|---|---|---|---|---|
| Webster | 19,66 | 32,22 | 62,55 | 46,49 | 160,92 | — |
| Regra atuada | 30,82 | 39,67 | 60,35 | 32,74 | 163,58 | — |
| Cópia da regra, seed 1 | 31,00 | 39,55 | 60,50 | 32,91 | 163,97 | 1 |
| Cópia da regra, seed 2 | 31,27 | 40,32 | 59,70 | 34,73 | 166,02 | 1 |
| Cópia da regra, seed 3 | 30,86 | 39,64 | 60,70 | 32,97 | 164,18 | 1 |
| ppo-1 | 30,60 | 41,35 | 59,59 | 30,28 | 161,81 | 3 |
| ppo-2 | 30,68 | 39,94 | 61,34 | 31,85 | 163,81 | 1 |
| ppo-3 | 30,37 | 39,83 | 60,22 | 33,48 | 163,90 | 2 |

## Comparação por modelo e por seed (Latorre)

Valores das seeds 13001 a 13030, no formato média ± desvio padrão. Diferença negativa significa que o controlador esperou menos.

| Cenário | Controlador | Espera média (s) | Diferença para o Webster (s) | Diferença para a regra (s) | Seeds melhores que a regra | Colapsos |
|---|---|---|---|---|---|---|
| Moderado | Webster | 19,64 ± 0,68 | — | −11,42 | 30 de 30 | — |
| Moderado | Atuado | 31,06 ± 1,03 | +11,42 | — | — | — |
| Moderado | ppo-1 (escolhido) | 30,58 ± 1,71 | +10,94 | −0,47 | 20 de 30 | 0 |
| Moderado | ppo-2 | 30,46 ± 1,27 | +10,82 | −0,60 | 19 de 30 | 0 |
| Moderado | ppo-3 | 30,47 ± 1,27 | +10,83 | −0,59 | 23 de 30 | 0 |
| Alto | Webster | 33,16 ± 3,80 | — | −6,64 | 28 de 30 | — |
| Alto | Atuado | 39,80 ± 1,92 | +6,64 | — | — | — |
| Alto | ppo-1 (escolhido) | 41,74 ± 3,59 | +8,58 | +1,94 | 6 de 30 | 1 |
| Alto | ppo-2 | 40,21 ± 1,76 | +7,05 | +0,41 | 11 de 30 | 0 |
| Alto | ppo-3 | 40,40 ± 1,87 | +7,24 | +0,61 | 11 de 30 | 0 |
| Pico | Webster | 67,00 ± 10,46 | — | +4,65 | 10 de 30 | — |
| Pico | Atuado | 62,35 ± 10,94 | −4,65 | — | — | — |
| Pico | ppo-1 (escolhido) | 59,34 ± 8,99 | −7,66 | −3,01 | 19 de 30 | 1 |
| Pico | ppo-2 | 60,85 ± 8,61 | −6,15 | −1,50 | 18 de 30 | 0 |
| Pico | ppo-3 | 59,95 ± 9,78 | −7,05 | −2,40 | 21 de 30 | 0 |
| Dinâmico | Webster | 44,82 ± 20,07 | — | +11,65 | 12 de 30 | — |
| Dinâmico | Atuado | 33,17 ± 7,11 | −11,65 | — | — | — |
| Dinâmico | ppo-1 (escolhido) | 32,35 ± 6,89 | −12,47 | −0,82 | 20 de 30 | 0 |
| Dinâmico | ppo-2 | 32,59 ± 7,03 | −12,23 | −0,58 | 20 de 30 | 0 |
| Dinâmico | ppo-3 | 32,69 ± 7,43 | −12,12 | −0,47 | 17 de 30 | 0 |

A vazão ficou entre 4909 e 4938 veículos no moderado e entre 6533 e 6599 no pico, e nenhum veículo deixou de concluir a viagem.

## Premissas e limitações (Latorre)

- **A geometria vem do OpenStreetMap** (© colaboradores do OpenStreetMap, licença ODbL), em um recorte de ~200 m em volta do cruzamento. Na importação, duas junções foram feitas à mão (`sumo/latorre.nod.xml`) e duas conversões proibidas, que o importador perdeu ao juntar os nós, foram removidas de novo (`sumo/latorre.con.xml`). Onde o mapa não informa a velocidade, foram usados 50 km/h nas avenidas e 40 km/h nas alças.
- **As fases são supostas.** O plano real não é público. As fases 0 e 2 são as que o SUMO gera para o cruzamento; as fases 1 e 3 dão vez às conversões à esquerda.
- **A demanda é hipotética:** 55% do fluxo crítico na Nove de Julho, sentido oposto com 80% do principal, 15% de conversões à direita e 10% à esquerda onde permitidas.
- **Ficaram de fora** os semáforos vizinhos da Av. Antônio Frederico Ozanam (a rede os deixa sem controle) e os pedestres.
- **A regra atuada é fraca com muitas faixas.** Ela só encerra o verde quando todas as faixas da fase ficam vazias ao mesmo tempo, e a fase da Latorre serve 12 faixas. Foi mantida igual de propósito, para os dois cruzamentos usarem o mesmo método.
- **O teste de comportamento não foi feito** neste cruzamento. A contagem de colapsos foi usada no lugar.
- **Não foi feito teste de hipótese.**

## Reprodução (Latorre)

A rede é gerada pelo `sumo\latorre-gerar.cmd`, que precisa do `netconvert` do SUMO no PATH:

```bash
sumo\latorre-gerar.cmd
```

```bash
.\run.cmd train-latorre-imitacao 1 327680
```

```bash
.\run.cmd train-latorre-imitacao 2 327680
```

```bash
.\run.cmd train-latorre-imitacao 3 327680
```

```bash
.\run.cmd evaluate-latorre 13001 30 runs\latorre-imitacao-train-seed1\model runs\latorre-imitacao-train-seed2\model runs\latorre-imitacao-train-seed3\model
```

Os números vêm de `runs/latorre-evaluation-13001/`, `-13009/`, `-13017/` e `-13024/`, porque a avaliação foi dividida em 4 processos paralelos. A escolha usou `runs/latorre-evaluation-12001/` a `-12016/`.

# Latorre: rede simplificada

Registro da primeira versão da Latorre, com a rede desenhada à mão. Foi substituída pela versão com a geometria real, acima. Os modelos, avaliações e logs dessa versão estão em `runs/latorre-simplificada/`, pasta que não é versionada.

## Resposta à pergunta de pesquisa (Latorre simplificada)

Mesmo método do Caxambu final: só mudaram as vias, as fases e a demanda. **Aqui o PPO aprendeu além da regra que copiou** e foi o melhor controlador com tráfego dinâmico. Com demanda constante e conhecida, porém, **o Webster ganhou de todos.**

Seeds 11001 a 11030. **A demanda é estimada**, como no Caxambu.

| Cenário | Webster (s) | Regra atuada (s) | PPO escolhido (s) | Em relação ao Webster | Em relação à regra | Seeds melhores que a regra |
|---|---|---|---|---|---|---|
| Moderado (carga 70%) | 20,12 | 28,80 | 27,17 | +35% | −5,7% | 29 de 30 |
| Alto (carga 85%) | 27,19 | 38,12 | 37,96 | +40% | −0,4% | 15 de 30 |
| Pico (carga 95%) | 46,70 | 72,15 | 59,42 | +27% | −17,6% | 26 de 30 |
| Dinâmico | 52,49 | 33,56 | 29,84 | −43% | −11,1% | 25 de 30 |

- **Contra o tempo fixo, o resultado depende da demanda.** Com demanda constante, o Webster recebe a demanda exata da hora e ganhou em todas as seeds. Com tráfego dinâmico, que é o caso realista, o PPO esperou 43% menos e foi melhor em 23 das 30 seeds.
- **Contra a regra atuada,** o PPO foi melhor em 3 dos 4 cenários e empatou no alto. Ao contrário do Caxambu, aqui ele se afastou da cópia da regra e melhorou: o PPO escolhido não teve nenhum colapso.
- **A regra atuada é fraca neste cruzamento.** Ela só encerra o verde quando todas as faixas da fase ficam vazias ao mesmo tempo; com até 12 faixas por fase, isso quase nunca acontece com carga alta, e o verde vai até o máximo. No Caxambu, com uma faixa por fase, isso não pesava. A regra foi mantida igual de propósito, para os dois cruzamentos usarem o mesmo método.

## Como foi medido (Latorre simplificada)

- 3 modelos treinados com seeds 1, 2 e 3, com o mesmo método e os mesmos parâmetros do Caxambu final. Cada treino levou cerca de 52 minutos, com os 3 rodando ao mesmo tempo, porque este cruzamento tem cerca de 3 vezes mais veículos por hora.
- Modelo escolhido: **ppo-3** (treino com seed 3), pela menor soma das esperas médias nos 4 cenários nas seeds de ajuste 10001 a 10020. A escolha foi feita antes de rodar as seeds 11001+. Foram 20 seeds de ajuste, e não 50, porque não houve colapsos e a margem foi grande.
- 4 cenários × 30 seeds, iguais para todos os controladores: 600 simulações.

Seeds de ajuste (10001 a 10020):

| Controlador | Moderado (s) | Alto (s) | Pico (s) | Dinâmico (s) | Soma (s) |
|---|---|---|---|---|---|
| Webster | 20,02 | 26,57 | 44,99 | 48,31 | 139,89 |
| Regra atuada | 28,27 | 36,82 | 67,05 | 29,60 | 161,74 |
| Cópia da regra (melhor dos 3 em cada cenário) | 28,24 | 36,73 | 67,15 | 29,41 | 161,53 |
| ppo-1 | 26,09 | 38,16 | 67,35 | 26,36 | 157,96 |
| ppo-2 | 26,12 | 39,48 | 77,32 | 26,78 | 169,70 |
| ppo-3 | 26,69 | 37,14 | 54,65 | 27,70 | 146,18 |

A cópia da regra ficou igual à regra, então o que separa o PPO da regra é o treino por reforço.

## Comparação por modelo e por seed (Latorre simplificada)

Valores das seeds 11001 a 11030. Diferença negativa significa que o PPO esperou menos. Colapso: seed em que o modelo esperou mais de 10 s a mais que a regra.

| Cenário | Controlador | Espera média (s) | Diferença para o Webster (s) | Diferença para a regra (s) | Seeds melhores que a regra | Colapsos |
|---|---|---|---|---|---|---|
| Moderado | Webster | 20,12 ± 0,36 | — | −8,68 | 30 de 30 | — |
| Moderado | Atuado | 28,80 ± 1,05 | +8,68 | — | — | — |
| Moderado | ppo-1 | 26,45 ± 1,59 | +6,33 | −2,35 | 29 de 30 | 0 |
| Moderado | ppo-2 | 26,98 ± 1,26 | +6,86 | −1,82 | 29 de 30 | 0 |
| Moderado | ppo-3 (escolhido) | 27,17 ± 1,22 | +7,05 | −1,63 | 29 de 30 | 0 |
| Alto | Webster | 27,19 ± 0,81 | — | −10,94 | 30 de 30 | — |
| Alto | Atuado | 38,12 ± 3,57 | +10,94 | — | — | — |
| Alto | ppo-1 | 38,17 ± 4,01 | +10,98 | +0,04 | 15 de 30 | 0 |
| Alto | ppo-2 | 39,79 ± 4,99 | +12,60 | +1,67 | 9 de 30 | 0 |
| Alto | ppo-3 (escolhido) | 37,96 ± 3,34 | +10,77 | −0,17 | 15 de 30 | 0 |
| Pico | Webster | 46,70 ± 4,58 | — | −25,45 | 29 de 30 | — |
| Pico | Atuado | 72,15 ± 16,16 | +25,45 | — | — | — |
| Pico | ppo-1 | 71,83 ± 17,62 | +25,13 | −0,32 | 17 de 30 | 6 |
| Pico | ppo-2 | 80,29 ± 17,78 | +33,58 | +8,13 | 7 de 30 | 15 |
| Pico | ppo-3 (escolhido) | 59,42 ± 11,34 | +12,72 | −12,73 | 26 de 30 | 0 |
| Dinâmico | Webster | 52,49 ± 27,80 | — | +18,94 | 9 de 30 | — |
| Dinâmico | Atuado | 33,56 ± 10,81 | −18,94 | — | — | — |
| Dinâmico | ppo-1 | 29,58 ± 7,48 | −22,91 | −3,98 | 26 de 30 | 0 |
| Dinâmico | ppo-2 | 30,66 ± 8,04 | −21,84 | −2,90 | 24 de 30 | 0 |
| Dinâmico | ppo-3 (escolhido) | 29,84 ± 7,40 | −22,65 | −3,71 | 25 de 30 | 0 |

A vazão ficou entre 4914 e 4927 veículos no moderado e entre 6460 e 6586 no pico, e nenhum veículo deixou de concluir a viagem.

## Premissas e limitações (Latorre simplificada)

- **A geometria é uma aproximação.** Faixas, sentidos, velocidades e conversões proibidas vêm do OpenStreetMap. As duas pistas da Latorre ficam a ~12 m uma da outra, então cada pista da Nove de Julho virou um nó só; o canteiro entre as pistas da Nove de Julho ficou com 24 m por faixa. Braços de 300 m, sem ruas laterais.
- **As fases são supostas.** O plano real não é público. As fases das duas avenidas são as que o SUMO gera para o cruzamento; as duas fases de conversão à esquerda foram acrescentadas porque, com só 2 fases, a rede travava no pico (102 veículos sem concluir a viagem e até 671 s de espera para quem virava à esquerda).
- **A demanda é hipotética:** 55% do fluxo crítico na Nove de Julho, sentido oposto com 80% do principal, 15% de conversões à direita e 10% à esquerda onde permitidas.
- **Ficaram de fora** os semáforos vizinhos (o mais próximo a ~210 m) e os pedestres.
- **Dois dos três treinos ainda colapsam no pico,** como no Caxambu. O resultado depende da escolha do modelo.
- **O teste de comportamento não foi feito** neste cruzamento. A contagem de colapsos foi usada no lugar.
- **Não foi feito teste de hipótese.**

## Reprodução (Latorre simplificada)

```bash
.\run.cmd train-latorre-imitacao 1 327680
```

```bash
.\run.cmd train-latorre-imitacao 2 327680
```

```bash
.\run.cmd train-latorre-imitacao 3 327680
```

```bash
.\run.cmd evaluate-latorre 11001 30 runs\latorre-imitacao-train-seed1\model runs\latorre-imitacao-train-seed2\model runs\latorre-imitacao-train-seed3\model
```

Os números vêm de `runs/latorre-simplificada/latorre-evaluation-11001/`, `-11009/`, `-11017/` e `-11024/`, porque a avaliação foi dividida em 4 processos paralelos. A escolha usou `runs/latorre-simplificada/latorre-evaluation-10001/` a `-10016/`. Esses comandos só reproduzem esta versão a partir do commit `aaa9e57`, que tem a rede simplificada (`sumo/latorre.nod.xml`, `latorre.edg.xml` e `latorre.con.xml`, gerada com `netconvert`).

# Caxambu: 1ª avaliação

Registro da primeira versão do Caxambu, com observação de 18 valores e divisão fixa entre as fases no treino. Foi substituída pela versão final acima. O código e os modelos dessa versão estão guardados em `runs/v3-8001/`, pasta que não é versionada.

## Resposta à pergunta de pesquisa em um cruzamento real (v3, 1ª avaliação)

**Sim, o PPO superou o tempo fixo no Caxambu, com espera média de 45% a 80% menor. Não superou a regra atuada:** empatou em carga moderada e alta e perdeu em pico e em tráfego dinâmico. Só chegou a esse nível depois de um pré-treino copiando a própria regra.

Av. Humberto Cereser × Av. José Mezzalira (Caxambu, Jundiaí-SP), seeds 8001 a 8030. **A demanda é estimada:** não há contagem pública de veículos neste cruzamento.

| Cenário | Webster (s) | Regra atuada (s) | PPO escolhido (s) | Em relação ao Webster | Em relação à regra |
|---|---|---|---|---|---|
| Moderado (carga 70%) | 18,51 | 10,24 | 10,26 | −45% | +0,2% |
| Alto (carga 85%) | 30,20 | 14,67 | 14,71 | −51% | +0,3% |
| Pico (carga 95%) | 95,06 | 27,06 | 28,82 | −70% | +6,5% |
| Dinâmico | 100,43 | 14,64 | 20,29 | −80% | +39% |

O resultado dinâmico do modelo escolhido é puxado por uma seed (8023, 145,55 s). Os outros dois modelos ficaram em 15,12 s e 15,00 s nesse cenário, mas foram piores na soma das seeds de ajuste, e o modelo foi escolhido antes de rodar as seeds finais.

O PPO não acrescentou ganho sobre a regra: as diferenças em moderado e alto cabem na variação entre seeds, e em pico e dinâmico ele ficou atrás.

## Como foi medido (v3, 1ª avaliação)

- 3 modelos treinados com seeds 1, 2 e 3: 40 episódios de imitação da regra atuada e 327.680 decisões de PPO com taxa de aprendizado 3e-5. Cada treino levou cerca de 19 minutos, com os 3 rodando ao mesmo tempo em CPU.
- Modelo escolhido: **ppo-1** (treino com seed 1), pela menor soma de espera nos 4 cenários nas seeds de ajuste 7001 a 7010. A escolha foi feita antes de rodar as seeds 8001+.
- 4 cenários × 30 seeds (8001 a 8030), iguais para todos os controladores: 600 simulações. Essas seeds não foram usadas antes.
- No cenário dinâmico, cada seed sorteia de 3 a 6 trechos, com carga entre 50% e 95% e divisão própria entre as fases (cada fase com pelo menos 10%). O Webster recebe a média real da hora de cada seed, o que o favorece.
- A troca para `libsumo` deixou a avaliação 5,3 vezes mais rápida (644,7 s para 121,9 s, no mesmo teste) e deu resultados idênticos aos da `libtraci`.

Seeds de ajuste (7001 a 7010), usadas para escolher o modelo:

| Modelo | Moderado (s) | Alto (s) | Pico (s) | Dinâmico (s) | Soma (s) |
|---|---|---|---|---|---|
| Regra atuada | 10,26 | 14,76 | 32,92 | 15,94 | 73,88 |
| ppo-1 | 10,15 | 14,64 | 32,26 | 15,76 | 72,81 |
| ppo-2 | 10,54 | 14,89 | 35,55 | 16,65 | 77,63 |
| ppo-3 | 10,40 | 14,69 | 33,94 | 15,69 | 74,72 |

A vantagem de 0,8% a 2,0% do ppo-1 nessas seeds não se repetiu nas seeds finais.

## O que foi tentado (v3, 1ª avaliação)

Sequência de ajustes, sempre nas seeds 7001 a 7010, com o melhor dos 3 modelos em cada etapa. Espera média em segundos, nos cenários moderado / alto / pico.

| Etapa | Regra atuada | Melhor PPO | Observação |
|---|---|---|---|
| PPO sem pré-treino | 10,63 / 14,96 / 32,96 | 12,46 / 17,18 / 45,49 | Modelos muito diferentes entre si |
| Pular fases sem demanda | 10,26 / 14,76 / 32,92 | 14,81 / 21,95 / 59,93 | Ajudou pouco a regra; um modelo chegou a 330,89 s no pico |
| Pré-treino + PPO com taxa 3e-4 | 10,26 / 14,76 / 32,92 | 10,29 / 14,71 / 38,66 | O PPO piorou a cópia no pico |
| Pré-treino + PPO com taxa 3e-5 | 10,26 / 14,76 / 32,92 | 10,15 / 14,64 / 32,26 | Versão final |

O pré-treino reproduziu a regra com 97% a 99,8% de acerto nas decisões e eliminou a instabilidade entre treinos. A cópia sozinha não é apresentada como resultado do PPO.

## Médias (v3, 1ª avaliação)

Valores no formato média ± desvio padrão, com 30 execuções por linha. A linha "PPO, 3 modelos" agrupa 90 execuções.

| Cenário | Controlador | Espera média (s) | Fila média (veículos) | Vazão (veículos) | Não concluídos |
|---|---|---|---|---|---|
| Moderado | Webster | 18,51 ± 3,00 | 7,59 ± 1,19 | 1517,73 ± 32,01 | 0,00 |
| Moderado | Atuado | 10,24 ± 0,57 | 4,21 ± 0,30 | 1524,80 ± 34,33 | 0,00 |
| Moderado | PPO escolhido (ppo-1) | 10,26 ± 0,59 | 4,22 | 1524,7 | 0,00 |
| Moderado | PPO, 3 modelos | 10,33 ± 0,59 | 4,25 ± 0,31 | 1524,66 ± 33,84 | 0,00 |
| Alto | Webster | 30,20 ± 6,17 | 14,60 ± 2,88 | 1837,70 ± 31,23 | 0,00 |
| Alto | Atuado | 14,67 ± 1,70 | 7,26 ± 0,95 | 1849,97 ± 34,27 | 0,00 |
| Alto | PPO escolhido (ppo-1) | 14,71 ± 1,49 | 7,26 | 1850,3 | 0,00 |
| Alto | PPO, 3 modelos | 14,66 ± 1,50 | 7,25 ± 0,85 | 1850,07 ± 34,34 | 0,00 |
| Pico | Webster | 95,06 ± 39,07 | 30,00 ± 4,94 | 1978,17 ± 43,95 | 0,00 |
| Pico | Atuado | 27,06 ± 7,18 | 14,11 ± 3,30 | 2050,43 ± 30,07 | 0,00 |
| Pico | PPO escolhido (ppo-1) | 28,82 ± 10,01 | 14,82 | 2049,8 | 0,00 |
| Pico | PPO, 3 modelos | 29,96 ± 20,21 | 14,70 ± 4,44 | 2048,48 ± 33,40 | 0,00 |
| Dinâmico | Webster | 100,43 ± 71,84 | 19,77 ± 7,72 | 1374,93 ± 164,35 | 1,27 |
| Dinâmico | Atuado | 14,64 ± 5,48 | 5,40 ± 1,90 | 1423,13 ± 180,28 | 0,00 |
| Dinâmico | PPO escolhido (ppo-1) | 20,29 ± 25,54 | 6,08 | 1418,0 | 0,00 |
| Dinâmico | PPO, 3 modelos | 16,80 ± 15,46 | 5,74 ± 2,52 | 1420,36 ± 176,50 | 0,00 |

## Comparação por modelo e por seed (v3, 1ª avaliação)

Comparação na mesma seed. Diferença negativa significa que o PPO esperou menos.

| Cenário | Modelo | Espera média (s) | Diferença para o Webster (s) | Seeds melhores que o Webster | Diferença para a regra (s) | Seeds melhores que a regra |
|---|---|---|---|---|---|---|
| Moderado | ppo-1 | 10,26 | −8,25 | 30 de 30 | +0,02 | 15 de 30 |
| Moderado | ppo-2 | 10,46 | −8,05 | 30 de 30 | +0,22 | 9 de 30 |
| Moderado | ppo-3 | 10,27 | −8,24 | 30 de 30 | +0,03 | 13 de 30 |
| Alto | ppo-1 | 14,71 | −15,50 | 30 de 30 | +0,03 | 13 de 30 |
| Alto | ppo-2 | 14,67 | −15,54 | 30 de 30 | −0,01 | 14 de 30 |
| Alto | ppo-3 | 14,61 | −15,59 | 30 de 30 | −0,06 | 13 de 30 |
| Pico | ppo-1 | 28,82 | −66,24 | 30 de 30 | +1,76 | 10 de 30 |
| Pico | ppo-2 | 28,12 | −66,94 | 30 de 30 | +1,06 | 15 de 30 |
| Pico | ppo-3 | 32,95 | −62,12 | 29 de 30 | +5,88 | 14 de 30 |
| Dinâmico | ppo-1 | 20,29 | −80,14 | 29 de 30 | +5,65 | 12 de 30 |
| Dinâmico | ppo-2 | 15,12 | −85,31 | 30 de 30 | +0,48 | 7 de 30 |
| Dinâmico | ppo-3 | 15,00 | −85,43 | 30 de 30 | +0,36 | 11 de 30 |

## Comportamento do semáforo (v3, 1ª avaliação)

Medido na hora de demanda, nas seeds de ajuste 7001 a 7010 (200 simulações). Com 3 fases, verde mínimo de 10 s e verde máximo de 60 s, o teto é de 240 trocas por hora, e uma fase pode esperar até 135 s sem verde.

"Maior tempo com fila sem verde" é o máximo entre as 3 fases e as 10 seeds, considerando só os momentos em que havia veículo parado esperando aquela fase.

| Cenário | Controlador | Trocas por hora | Verde médio (s) | Maior tempo com fila sem verde (s) | Percentil 95 da espera (s) | Pior espera (s) | Veículos acima de 60 s, por hora |
|---|---|---|---|---|---|---|---|
| Moderado | Webster | 163 | 17,0 | 55 | 72,4 | 337 | 103 |
| Moderado | Atuado | 195 | 13,5 | 73 | 34,5 | 73 | 1 |
| Moderado | PPO escolhido (ppo-1) | 195 | 13,4 | 66 | 34,2 | 78 | 1 |
| Alto | Webster | 113 | 26,8 | 78 | 131,2 | 429 | 405 |
| Alto | Atuado | 156 | 18,1 | 110 | 49,6 | 164 | 40 |
| Alto | PPO escolhido (ppo-1) | 157 | 17,9 | 106 | 48,9 | 115 | 36 |
| Pico | Webster | 81 | 39,0 | 108 | 447,7 | 1035 | 1112 |
| Pico | Atuado | 117 | 25,9 | 128 | 104,9 | 289 | 365 |
| Pico | PPO escolhido (ppo-1) | 121 | 25,0 | 123 | 98,7 | 265 | 375 |
| Dinâmico | Webster | 146 | 19,8 | 67 | 432,2 | 1008 | 744 |
| Dinâmico | Atuado | 166 | 16,9 | 105 | 59,1 | 204 | 58 |
| Dinâmico | PPO escolhido (ppo-1) | 165 | 16,9 | 116 | 54,9 | 175 | 62 |

- **Trocas sem parar não ocorreram** nas seeds de ajuste. Os modelos de PPO fizeram no máximo 0,2 troca por hora para fases sem demanda.
- **Nenhuma fase foi abandonada.** O limite de 135 s nunca foi atingido, e o PPO ficou no mesmo nível da regra.
- **Falha rara em sobrecarga, vista nas seeds finais.** Na seed 8023 do dinâmico, o ppo-1 fez 184 trocas com verde médio de 14,5 s, contra 151 e 18,7 s da regra, e a espera subiu para 145,55 s. Na seed 8010 do pico, o ppo-3 fez 167 trocas com verde médio de 16,6 s, contra 101 e 30,6 s da regra, e chegou a 197,30 s. Em sobrecarga, trocar demais gasta capacidade com amarelo e all-red. Essas duas seeds foram rodadas só para diagnóstico, sem alterar o modelo escolhido.

Este teste usa um script à parte, fora do código do projeto. O script e os dados brutos estão em `runs/comportamento-caxambu/`, pasta que não é versionada.

## Premissas e limitações (v3, 1ª avaliação)

- **A demanda é hipotética.** As cargas (70%, 85% e 95%) e as proporções entre os movimentos são suposições, porque não há contagem pública. Os números servem para comparar controladores, não para prever o trânsito real do cruzamento.
- **A geometria é uma aproximação.** Rumos, limites de velocidade e número de faixas vêm do OpenStreetMap; os braços têm cerca de 300 m e não há ruas laterais. As faixas de conversão de 50 m e a faixa de aceleração na saída da Mezzalira são supostas.
- **As fases seguem a descrição da prefeitura**, e o verde do sentido Jarinu em frente na fase 2 foi deduzido da geometria. A ordem das fases é fixa, com pulo das fases sem demanda só para quem usa detector.
- **Ficaram de fora** os semáforos vizinhos (a 224 m e 341 m) e os pedestres.
- **O Webster usa a capacidade de uma via reta** e ignora a faixa única compartilhada da Mezzalira, então é uma referência fraca neste cruzamento. A referência justa é a regra atuada.
- **O PPO começa da regra.** Sem o pré-treino, ele ficou muito atrás dela nessas condições de treino.
- **O treino não varia a divisão entre os movimentos,** só a carga. Os modelos foram avaliados no cenário dinâmico sem terem visto esse tipo de variação; isso pode explicar parte da desvantagem, mas não foi testado.
- **O comportamento foi medido com 10 seeds,** só em simulação.
- **Não foi feito teste de hipótese.** A comparação usa médias, desvios e contagem de seeds.

Referências sobre o cruzamento: [Prefeitura de Jundiaí](https://jundiai.sp.gov.br/noticias/2026/04/04/novo-conjunto-semaforico-no-caxambu-aumenta-em-60-a-fluidez-do-transito/) e [Tribuna de Jundiaí](https://tribunadejundiai.com.br/cidades/jundiai/jundiai-semaforo-inteligente-caxambu/). A melhora de 60% divulgada é de velocidade média em um trecho não identificado, com alargamento da via junto, e não é comparável aos números acima.

## Reprodução (v3, 1ª avaliação)

Suíte automatizada: 137 testes, todos passando.

```bash
.\run.cmd train-caxambu-imitacao 1 327680
```

```bash
.\run.cmd train-caxambu-imitacao 2 327680
```

```bash
.\run.cmd train-caxambu-imitacao 3 327680
```

```bash
.\run.cmd evaluate-caxambu 8001 30 runs\caxambu-imitacao-train-seed1\model runs\caxambu-imitacao-train-seed2\model runs\caxambu-imitacao-train-seed3\model
```

Os números vêm de `runs/caxambu-evaluation-8001/`. Os das etapas intermediárias estão nas pastas `runs/caxambu-evaluation-7001*`. Com o código atual, esses comandos geram a versão final; para repetir esta avaliação é preciso o código guardado em `runs/v3-8001/codigo/`.

# Versão anterior (v2)

Cruzamento sintético de 2 fases.

## Resposta à pergunta de pesquisa (v2)

**Sim: com detector a 30 m e decisão a cada 1 s, o PPO superou o melhor tempo fixo nos 3 cenários, com espera média de 25% a 29% menor.** Os 3 modelos treinados foram melhores que o tempo fixo em todas as 30 seeds de cada cenário.

**Mas o PPO não superou uma regra simples com o mesmo detector.** A regra atuada, de poucas linhas e sem treino, ficou um pouco à frente do modelo escolhido nos 3 cenários. O ganho veio principalmente da informação nova e da decisão mais frequente, e não do aprendizado em si.

| Cenário | Melhor tempo fixo (s) | PPO escolhido (s) | Redução | Regra atuada (s) | Redução |
|---|---|---|---|---|---|
| Balanceado | 10,14 (Webster) | 7,41 | 27% | 7,14 | 30% |
| Via principal pesada | 7,81 (Webster) | 5,87 | 25% | 5,79 | 26% |
| Demanda variável | 8,27 (Webster por período) | 5,91 | 29% | 5,77 | 30% |

Contra o Webster de plano único na demanda variável (33,70 s), a redução do PPO é de 82%, mas esse plano não acompanha as mudanças de demanda e serve só de referência.

Em relação ao PPO da v1, a média dos 3 modelos caiu de 12,98 / 8,70 / 8,97 s para 7,55 / 6,03 / 5,99 s: 42% / 31% / 33% menos. As duas versões foram avaliadas em seeds diferentes (5001+ e 6001+), então essa comparação é aproximada.

A vazão ficou praticamente igual entre os controladores (diferença de até 0,17%), e nenhum veículo deixou de concluir a viagem.

## Como foi medido (v2)

- Mudanças em relação à v1: 4 valores novos na observação (veículos a até 30 m da linha de retenção), decisão a cada 1 s, `λ` com expoente `τ` no GAE e atualizações de 8192 decisões. Detalhes em [mdp.md](mdp.md).
- 3 modelos de PPO, treinados com seeds 1, 2 e 3, com 327.680 decisões cada. Cada treino levou de 1,7 a 2,6 horas em CPU.
- Modelo escolhido: **ppo-2** (treino com seed 2), pela menor espera média nas seeds de validação 4001 a 4010. A escolha foi feita antes de rodar as seeds 6001+.
- Regra atuada (`ActuatedController`): troca a fase quando não há veículo a até 30 m no verde e existe fila no vermelho.
- 3 cenários × 30 seeds (6001 a 6030), iguais para todos os controladores: 480 simulações. Essas seeds não foram usadas antes.

Validação (seeds 4001 a 4010), média dos 3 cenários:

| Modelo | Balanceado (s) | Via principal pesada (s) | Demanda variável (s) | Média (s) |
|---|---|---|---|---|
| ppo-1 | 6,98 | 6,12 | 5,85 | 6,32 |
| ppo-2 | 7,04 | 5,99 | 5,83 | 6,29 |
| ppo-3 | 7,82 | 6,07 | 5,96 | 6,62 |

## Médias (v2)

Valores no formato média ± desvio padrão, com 30 execuções por linha. A linha "PPO, 3 modelos" agrupa 90 execuções.

| Cenário | Controlador | Espera média (s) | Fila média (veículos) | Vazão (veículos) | Espera total (veículo·s) |
|---|---|---|---|---|---|
| Balanceado | Webster | 10,14 ± 0,61 | 4,88 ± 0,39 | 1755,50 ± 41,67 | 17.566,27 ± 1.415,38 |
| Balanceado | Atuado | 7,14 ± 0,45 | 3,41 ± 0,28 | 1758,37 ± 41,85 | 12.265,07 ± 1.014,16 |
| Balanceado | PPO escolhido (ppo-2) | 7,41 ± 0,47 | 3,54 ± 0,29 | 1757,80 ± 42,32 | 12.735,07 ± 1.060,16 |
| Balanceado | PPO, 3 modelos | 7,55 ± 0,68 | 3,61 ± 0,38 | 1757,91 ± 41,57 | 12.999,98 ± 1.379,18 |
| Via principal pesada | Webster | 7,81 ± 0,38 | 3,84 ± 0,23 | 1867,57 ± 38,43 | 13.827,33 ± 828,14 |
| Via principal pesada | Atuado | 5,79 ± 0,27 | 2,80 ± 0,17 | 1870,67 ± 38,09 | 10.075,63 ± 614,95 |
| Via principal pesada | PPO escolhido (ppo-2) | 5,87 ± 0,36 | 2,84 ± 0,21 | 1869,90 ± 37,80 | 10.212,27 ± 756,46 |
| Via principal pesada | PPO, 3 modelos | 6,03 ± 0,36 | 2,92 ± 0,21 | 1870,17 ± 37,82 | 10.519,88 ± 748,99 |
| Demanda variável | Webster | 33,70 ± 5,49 | 12,19 ± 1,49 | 1545,33 ± 39,36 | 43.872,53 ± 5.353,01 |
| Demanda variável | Webster por período | 8,27 ± 0,59 | 3,46 ± 0,30 | 1545,27 ± 39,71 | 12.465,27 ± 1.083,92 |
| Demanda variável | Atuado | 5,77 ± 0,28 | 2,39 ± 0,17 | 1547,43 ± 39,11 | 8.591,83 ± 595,29 |
| Demanda variável | PPO escolhido (ppo-2) | 5,91 ± 0,35 | 2,44 ± 0,19 | 1547,13 ± 39,07 | 8.799,10 ± 687,75 |
| Demanda variável | PPO, 3 modelos | 5,99 ± 0,35 | 2,48 ± 0,19 | 1547,34 ± 38,54 | 8.928,41 ± 701,74 |

## Comparação por modelo e por seed (v2)

Comparação na mesma seed. Diferença negativa significa que o PPO esperou menos. A referência de tempo fixo é a melhor de cada cenário: Webster nos dois primeiros e Webster por período na demanda variável.

| Cenário | Modelo | Espera média (s) | Diferença para o tempo fixo (s) | Seeds melhores que o tempo fixo | Diferença para a regra atuada (s) | Seeds melhores que a regra |
|---|---|---|---|---|---|---|
| Balanceado | ppo-1 | 7,11 | −3,04 | 30 de 30 | −0,03 | 17 de 30 |
| Balanceado | ppo-2 | 7,41 | −2,73 | 30 de 30 | +0,27 | 4 de 30 |
| Balanceado | ppo-3 | 8,15 | −1,99 | 30 de 30 | +1,01 | 0 de 30 |
| Via principal pesada | ppo-1 | 6,09 | −1,72 | 30 de 30 | +0,29 | 7 de 30 |
| Via principal pesada | ppo-2 | 5,87 | −1,94 | 30 de 30 | +0,08 | 11 de 30 |
| Via principal pesada | ppo-3 | 6,15 | −1,66 | 30 de 30 | +0,35 | 1 de 30 |
| Demanda variável | ppo-1 | 5,92 | −2,34 | 30 de 30 | +0,15 | 7 de 30 |
| Demanda variável | ppo-2 | 5,91 | −2,36 | 30 de 30 | +0,14 | 14 de 30 |
| Demanda variável | ppo-3 | 6,15 | −2,12 | 30 de 30 | +0,38 | 1 de 30 |

## Comportamento do semáforo (v2)

A espera média pode esconder comportamentos ruins, como trocar de fase sem parar ou deixar uma via fechada por muito tempo. Por isso foi medido o que cada controlador faz na hora de demanda, nas seeds 4001 a 4010 (160 simulações). Essas seeds são as de validação, e as seeds finais não foram usadas. As esperas médias reproduziram exatamente os valores da validação.

As regras de segurança limitam o pior caso: com verde mínimo de 10 s e troca de 5 s, o teto é de 240 trocas por hora, e com verde máximo de 60 s uma via fica no máximo 70 s sem verde.

Trocas, verde médio, percentil 95 e veículos acima de 60 s são médias entre as seeds. O maior tempo sem verde e a pior espera são os máximos entre as 10 seeds.

| Cenário | Controlador | Trocas por hora | Verde médio (s) | Verdes que atingiram 60 s | Maior tempo sem verde (s) | Percentil 95 da espera (s) | Pior espera de um veículo (s) | Veículos acima de 60 s, por hora |
|---|---|---|---|---|---|---|---|---|
| Balanceado | Webster | 171 | 16,0 | 0% | 26 | 23,8 | 56 | 0,0 |
| Balanceado | Atuado | 174 | 15,7 | 0% | 60 | 22,3 | 57 | 0,0 |
| Balanceado | PPO escolhido (ppo-2) | 193 | 13,6 | 0% | 43 | 20,4 | 63 | 0,1 |
| Via principal pesada | Webster | 144 | 20,0 | 0% | 40 | 24,6 | 87 | 1,5 |
| Via principal pesada | Atuado | 133 | 22,0 | 3,9% | 70 | 22,0 | 66 | 2,1 |
| Via principal pesada | PPO escolhido (ppo-2) | 143 | 20,1 | 1,4% | 70 | 20,3 | 71 | 1,5 |
| Demanda variável | Webster por período | 183 | 14,7 | 0% | 35 | 24,4 | 82 | 3,0 |
| Demanda variável | Atuado | 172 | 15,9 | 0,2% | 70 | 18,7 | 63 | 0,1 |
| Demanda variável | PPO escolhido (ppo-2) | 175 | 15,6 | 0,2% | 70 | 19,0 | 65 | 0,2 |

- **Trocas sem parar não ocorreram.** O modelo escolhido fez de 143 a 193 trocas por hora, próximo do tempo fixo e abaixo do teto de 240.
- **Trocas para uma via vazia quase não ocorreram.** Os 3 modelos fizeram no máximo 0,4 troca por hora nessa situação, contra até 7,1 do melhor tempo fixo.
- **O limite de 70 s sem verde nunca foi ultrapassado.** A regra atuada também chegou a esse limite, então isso não é exclusivo do PPO.
- **ppo-1 na via principal pesada:** 15,6% dos verdes atingiram 60 s, a pior espera chegou a 120 s e, em média, 7,8 veículos por hora esperaram mais de 60 s. A espera média dele (6,12 s) não mostra isso. A causa não foi medida por aproximação.
- **ppo-3 no balanceado:** foi o que mais trocou, com 204 trocas por hora. Em 40% das vezes, dois verdes seguidos duraram até 12 s, e ele teve a pior espera média do cenário entre os modelos.

Este teste usa um script à parte, fora do código do projeto. O script e os dados brutos estão em `runs/comportamento-4001/`, pasta que não é versionada.

## Estudo que motivou a v2

Experimento exploratório com a v1, seeds 4001 a 4010, antes de qualquer mudança no projeto:

| Controlador | Balanceado (s) | Via principal pesada (s) | Demanda variável (s) |
|---|---|---|---|
| PPO v1 (média dos modelos) | 12,12 | 8,80 | 8,54 |
| Melhor plano de Webster | 9,92 | 7,99 | 8,22 |
| Regra com detector de 30 m, decisão a cada 5 s | 10,04 | 6,81 | 7,48 |
| Regra com detector de 30 m, decisão a cada 1 s | 7,08 | 5,96 | 5,88 |

Uma regra que via só as filas paradas teve de 13,05 a 13,47 s no cenário balanceado, pior que o PPO v1. Por isso o problema foi identificado na observação e no intervalo de decisão, e não no algoritmo.

## Limitações (v2)

- **O detector não é oferecido aos planos fixos.** Eles não usam sensor por definição. A comparação mede controle com sensor contra controle sem sensor, e não só PPO contra tempo fixo.
- **Uma regra simples foi suficiente.** Neste cruzamento isolado, a regra atuada teve desempenho igual ou um pouco melhor, sem treino. O PPO custou de 1,7 a 2,6 horas de CPU por modelo e não trouxe ganho sobre ela. Em cenários mais complexos o resultado pode ser outro, mas isso não foi testado.
- **A regra atuada foi definida com as seeds 4001+.** Os números acima vêm de seeds novas, então isso não infla o resultado final.
- **A escolha do modelo trouxe pouco.** O ppo-1 e o ppo-2 ficaram separados por 0,03 s na validação. Nas seeds finais, o ppo-1 foi melhor no balanceado e o ppo-2 na via principal pesada.
- **Há variação entre treinos.** O ppo-3 foi o pior em todos os cenários e levou mais tempo para sair da fase inicial do treino.
- **O Webster recebe a demanda exata** de cada cenário ou trecho, como na v1. Demanda errada ou eventos fora do previsto não foram testados.
- **O comportamento do semáforo foi medido com 10 seeds**, só em simulação. A reação de motoristas reais a verdes curtos não foi avaliada.
- **Não foi feito teste de hipótese.** A comparação usa médias, desvios e contagem de seeds.
- **O escopo é pequeno:** um cruzamento simulado, com uma faixa por aproximação e sem conversão à esquerda. Os resultados não se estendem a redes ou tráfego real.

## Reprodução (v2)

Suíte automatizada: 103 testes, todos passando.

```bash
.\run.cmd train 1 327680
```

```bash
.\run.cmd train 2 327680
```

```bash
.\run.cmd train 3 327680
```

```bash
.\run.cmd evaluate 6001 30 runs\train-seed1\model runs\train-seed2\model runs\train-seed3\model
```

Os números vêm de `runs/evaluation-6001/`. As validações de cada modelo estão em `runs/validation-4001-treino<N>/`.

# Versão anterior (v1)

Primeira versão: observação de 7 valores, sem detector, e decisão a cada 5 s. Estes números vêm das seeds 5001 a 5030 e são mantidos como registro.

## Resposta à pergunta de pesquisa (v1)

**O PPO não superou o tempo fixo quando o plano fixo foi bem ajustado à demanda.** Ele só foi melhor contra um plano único em um cenário cuja demanda muda:

| Cenário | Comparação | Resultado do PPO |
|---|---|---|
| Balanceado | Webster | Pior: espera média 26% maior |
| Via principal pesada | Webster | Pior na média: espera média 12% maior. Só 1 dos 3 modelos foi melhor |
| Demanda variável | Webster com plano único | Melhor: espera média 75% menor |
| Demanda variável | Webster com plano por período | Pior: espera média 8% maior (0,63 s), com um dos modelos praticamente empatado |

O plano por período é o melhor caso do tempo fixo: ele conhece a demanda exata de cada trecho e o instante exato de cada mudança. O PPO, que só observa as filas e não recebe essas informações, ficou perto desse resultado.

A vazão foi praticamente igual em todos os casos (diferença de até 0,16%), e nenhum veículo deixou de concluir a viagem.

## Como foi medido

- Webster contra 3 modelos de PPO, treinados com seeds 1, 2 e 3, com 204.800 decisões cada.
- 3 cenários × 30 seeds de avaliação (5001 a 5030), iguais para todos os controladores. São 360 simulações.
- Depois, o Webster com plano por período foi acrescentado no cenário de demanda variável, nas mesmas 30 seeds, sem retreinar o PPO. Os outros dois cenários têm demanda constante, então o plano por período seria igual ao plano único.
- Essa rodada repetiu também o Webster original: as 90 execuções deram exatamente os mesmos números da primeira avaliação.
- As seeds 5001 em diante não foram usadas com o PPO antes desta avaliação. Os ajustes usaram as seeds 4001 em diante.
- Cada simulação tem 3600 s de demanda e mais 900 s para esvaziar a rede. As definições das métricas estão em [mdp.md](mdp.md).

## Médias

Valores no formato média ± desvio padrão. O PPO agrupa os 3 modelos (90 execuções por cenário); o Webster tem 30.

| Cenário | Controlador | Espera média (s) | Fila média (veículos) | Vazão (veículos) | Espera total (veículo·s) |
|---|---|---|---|---|---|
| Balanceado | Webster | 10,33 ± 0,82 | 5,02 ± 0,48 | 1772,90 ± 39,87 | 18.081,60 ± 1.729,12 |
| Balanceado | PPO | 12,98 ± 1,78 | 6,32 ± 0,97 | 1770,12 ± 38,78 | 22.769,51 ± 3.494,18 |
| Via principal pesada | Webster | 7,76 ± 0,51 | 3,81 ± 0,31 | 1859,83 ± 40,36 | 13.710,00 ± 1.106,09 |
| Via principal pesada | PPO | 8,70 ± 1,20 | 4,29 ± 0,65 | 1859,78 ± 40,42 | 15.445,03 ± 2.344,85 |
| Demanda variável | Webster | 35,32 ± 9,11 | 12,55 ± 2,41 | 1556,97 ± 42,59 | 45.164,80 ± 8.658,09 |
| Demanda variável | Webster por período | 8,34 ± 0,53 | 3,52 ± 0,29 | 1558,53 ± 42,70 | 12.683,73 ± 1.053,49 |
| Demanda variável | PPO | 8,97 ± 0,98 | 3,79 ± 0,48 | 1557,11 ± 41,94 | 13.643,04 ± 1.737,11 |

## Comparação por modelo e por seed

Como as seeds são as mesmas, cada execução do PPO pode ser comparada com o Webster na mesma seed. Diferença negativa significa que o PPO esperou menos. Nesta primeira tabela, o Webster usa um plano único.

| Cenário | Modelo | Espera média (s) | Diferença média (s) | Seeds em que o PPO foi melhor |
|---|---|---|---|---|
| Balanceado | ppo-1 | 12,54 | +2,20 | 0 de 30 |
| Balanceado | ppo-2 | 13,40 | +3,07 | 0 de 30 |
| Balanceado | ppo-3 | 13,01 | +2,67 | 0 de 30 |
| Via principal pesada | ppo-1 | 7,30 | −0,46 | 23 de 30 |
| Via principal pesada | ppo-2 | 9,35 | +1,59 | 0 de 30 |
| Via principal pesada | ppo-3 | 9,44 | +1,68 | 0 de 30 |
| Demanda variável | ppo-1 | 8,44 | −26,87 | 30 de 30 |
| Demanda variável | ppo-2 | 9,52 | −25,80 | 30 de 30 |
| Demanda variável | ppo-3 | 8,95 | −26,37 | 30 de 30 |

Contra o Webster com plano por período (demanda variável, 8,34 s):

| Modelo | Espera média (s) | Diferença média (s) | Seeds em que o PPO foi melhor |
|---|---|---|---|
| ppo-1 | 8,44 | +0,11 | 13 de 30 |
| ppo-2 | 9,52 | +1,19 | 1 de 30 |
| ppo-3 | 8,95 | +0,62 | 2 de 30 |

## Validação do PPO

- Antes do SUMO, o PPO foi validado no CartPole: retorno guloso de 500,0 nas 3 seeds (critério: pelo menos 450).
- Suíte automatizada: 92 testes, todos passando.
- Cada treino levou cerca de 1,5 hora, com os 3 rodando ao mesmo tempo em CPU de 4 núcleos.

## Limitações

- **A vitória contra o plano único não vale como vantagem geral.** Esse plano usa os fluxos médios da hora inteira e por isso não acompanha as mudanças de demanda. Com um plano por período, a vantagem desaparece.
- **O Webster recebe informação que o PPO não tem.** Os planos são calculados com a demanda exata de cada cenário ou trecho, e o plano por período troca no instante exato da mudança. Na prática, as contagens de tráfego são aproximadas e envelhecem. Isso não foi testado: nenhum cenário avalia planos calculados com demanda errada, nem acidentes ou eventos fora do previsto.
- **Não foi testado um controlador atuado**, que ajusta o verde com sensores.
- **Há variação entre seeds de treino.** Na via principal pesada, o ppo-1 foi melhor que o Webster e os outros dois foram piores. Com 3 seeds, não dá para concluir qual desempenho é típico.
- **Não foi feito teste de hipótese.** A comparação usa médias, desvios e contagem de seeds.
- **A causa da desvantagem nos cenários estáveis não foi investigada.**
- **O escopo é pequeno:** um cruzamento simulado, com uma faixa por aproximação e sem conversão à esquerda. Os resultados não se estendem a redes ou tráfego real.

## Reprodução (v1)

Estes comandos reproduzem a v1 somente a partir do commit `ee2ac21`, porque a observação e o GAE mudaram depois dele. Os dados brutos dos treinos ficam em `runs/v1/`.

```bash
.\run.cmd train 1 204800
```

```bash
.\run.cmd train 2 204800
```

```bash
.\run.cmd train 3 204800
```

```bash
.\run.cmd evaluate 5001 30 runs\train-seed1\model runs\train-seed2\model runs\train-seed3\model
```

Para rodar apenas os planos fixos, sem modelos:

```bash
.\run.cmd evaluate 5001 30
```

Os números deste relatório vêm de `runs/evaluation-5001/` (Webster e PPO) e `runs/baseline-5001/` (planos fixos, incluindo o plano por período). Cada pasta tem `results.csv`, com os dados brutos, e `summary.csv`, com o resumo. O comando completo de avaliação agora inclui também o plano por período na mesma pasta.
