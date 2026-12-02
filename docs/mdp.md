# Definição do problema de aprendizado

## Cruzamento

- 4 aproximações (Norte, Sul, Leste, Oeste), 1 faixa cada, 300 m, 50 km/h.
- Só seguir em frente (80%) ou virar à direita (20%). Sem conversão à esquerda, as duas fases são compatíveis.
- Fase 0: Norte-Sul verde. Fase 1: Leste-Oeste verde.
- Passo de simulação: 1 s. Teleporte desligado (`--time-to-teleport -1`).

## Regras de segurança

Aplicadas somente por `SignalController`, independente do controlador:

| Regra | Valor |
|---|---|
| Verde mínimo | 10 s |
| Verde máximo | 60 s (a troca é forçada) |
| Amarelo | 3 s |
| All-red | 2 s |

## Observação (11 valores)

| Índice | Significado | Normalização |
|---|---|---|
| 0–3 | Veículos parados (velocidade < 0,1 m/s) em N, S, L, O | `min(q / 40, 1)` |
| 4–5 | Fase atual, em one-hot | 0 ou 1 |
| 6 | Tempo de verde da fase atual | `min(t / 60, 1)` |
| 7–10 | Veículos a até 30 m da linha de retenção em N, S, L, O, parados ou em movimento | `min(n / 4, 1)` |

40 é a capacidade aproximada da faixa: 300 m / 7,5 m por veículo. Pelo mesmo cálculo, cabem 4 veículos em 30 m.

Os índices 7–10 funcionam como um detector de laço perto da linha de retenção. Na v1 a observação tinha só os índices 0–6, e o agente não via os carros que ainda estavam chegando.

## Ações

| Ação | Efeito | Duração até a próxima decisão |
|---|---|---|
| 0 (manter) | Continua no verde | 1 s |
| 1 (trocar) | Amarelo + all-red + verde mínimo da outra fase | 15 s |

Na v1, manter durava 5 s.

O agente só é consultado quando a troca é permitida. Quando o verde atinge 60 s, a troca forçada acontece dentro do mesmo passo.

## Recompensa

Com `H_l(s)` = veículos parados na aproximação `l` no segundo `s`, para um intervalo de decisão que vai de `t+1` a `t+Δ`:

```
r_t = -(1/C) · Σ_{s=t+1..t+Δ} Σ_l H_l(s),    C = 1000
```

- O total de um episódio é exatamente o tempo parado (veículo·s) dividido por `C`. Há um teste que confirma isso.
- Não é usado `getAccumulatedWaitingTime`, que tem janela de memória.
- `C` é uma constante fixa: não há normalização móvel, então a recompensa não muda entre execuções.
- `C` foi calibrada em um treino piloto: com `C = 100`, o crítico dominava o gradiente (norma de 21 a 43 contra o limite de 0,5).

## Desconto com duração variável

Cada passo tem duração `τ = Δ / 5`. O GAE usa:

```
δ_t = r_t + γ^τ · (1 − terminated_t) · V(s_{t+1}) − V(s_t)
A_t = δ_t + γ^τ · λ^τ · (1 − fim_de_episódio_t) · A_{t+1}
```

A unidade de 5 s é fixa e não depende do intervalo de decisão, então `γ = 0,99` e `λ = 0,95` valem o mesmo por segundo com decisões de 1 s ou de 5 s. Um teste confirma que dividir um passo em dois mantém o mesmo horizonte. Na v1, `λ` não tinha o expoente `τ`.

Parâmetros do PPO no semáforo (`PpoConfig.trafficLight()`): 8192 decisões por atualização, 10 épocas, minibatch de 256 e rede com 64 neurônios por camada. Com decisões a cada 1 s, foi preciso aumentar o tamanho da atualização para ela continuar cobrindo vários episódios.

## Fim de episódio

O episódio de treino dura 3600 s e sempre termina por truncamento (`terminated = false`), pois o tráfego continuaria depois dele. Por isso o último passo ainda usa `V(s_T)`.

## Treino e avaliação

| | Treino | Avaliação |
|---|---|---|
| Demanda | Aleatória: 1 a 3 trechos iguais, soma dos eixos entre 300 e 1000 veículos/h | 3 cenários fixos |
| Seeds | `seed_de_treino × 1.000.000 + episódio` | 4001+ para validação; 5001+ para o resultado da v1; 6001+ para o da v2 |
| Política | Amostrada | Ação mais provável |

O cenário de demanda variável da avaliação tem trechos desiguais, diferentes dos usados no treino.

## Cruzamento real (v3)

Av. Humberto Cereser × Av. José Mezzalira (Caxambu, Jundiaí-SP), um cruzamento em T com 3 fases. O restante do problema (regras de segurança, ações, recompensa e desconto) é o mesmo. O código fica em `Intersection.caxambu()`, `Caxambu` e `sumo/caxambu.*`.

| Fase | Movimentos | Estado |
|---|---|---|
| 0 | Mezzalira (direita e esquerda), sentido Centro em frente | `GrGGrr` |
| 1 | Sentido Jarinu (direita e em frente), sentido Centro em frente | `GrrrGG` |
| 2 | Sentido Centro à esquerda e em frente | `GGrrrr` |

O sentido Centro em frente tem verde em todas as fases, então não conta como demanda de nenhuma delas. Na troca, a ligação que continua verde na fase seguinte não passa por amarelo.

**Observação (33 valores):**

| Índice | Significado | Normalização |
|---|---|---|
| 0–6 | Veículos parados em `E_C_0`, `E_C_1`, `W_C_0`, `W_C_1`, `M_C_0`, `E_up_0`, `W_up_0` | `min(q / 40, 1)` |
| 7–9 | Fase atual, em one-hot | 0 ou 1 |
| 10 | Tempo de verde da fase atual | `min(t / 60, 1)` |
| 11–17 | Veículos a até 30 m do fim de cada faixa | `min(n / 4, 1)` |
| 18–20 | Tempo desde o último verde de cada fase | `min(t / 120, 1)` |
| 21–27 | Veículos, parados ou não, em toda a faixa | `min(n / 40, 1)` |
| 28–32 | Tempo de travessia da zona de 30 m nas 5 faixas que terminam no semáforo | `min(t / 60, 1)` |

O tempo de travessia, por faixa, é o maior entre a média dos veículos que cruzaram a linha de retenção nos últimos 30 s (do momento em que entraram na zona ao momento em que saíram) e o tempo do veículo que está há mais tempo na zona. O segundo termo faz uma fila travada aparecer mesmo sem ninguém cruzar. Na 1ª avaliação, a observação tinha só os índices 0–17.

**Pulo de fases sem demanda:** na troca, o sinal vai para a próxima fase, na ordem do ciclo, com veículo parado ou a até 30 m em uma faixa que depende dela. Sem nenhuma, segue o ciclo. Vale para o PPO e para a regra atuada, que usam detector, e não vale para o tempo fixo. Com 2 fases, como no cruzamento sintético, não muda nada.

**Pré-treino:** o treino começa com 40 episódios guiados pela regra atuada. O ator aprende a copiar as ações (entropia cruzada) e o crítico aprende o retorno descontado obtido por ela, em 50 épocas, com taxa de aprendizado 3e-4. Os últimos passos de cada episódio ficam de fora, porque o corte no tempo deixa o retorno deles incompleto. Depois disso, o PPO continua com taxa 3e-5.

**Demanda:** definida pela carga (razão entre demanda e capacidade), porque não há contagem pública.

| | Treino | Avaliação |
|---|---|---|
| Demanda | 1 a 3 trechos iguais, carga entre 40% e 100%, divisão entre as fases sorteada em cada trecho (pelo menos 10% por fase) | Moderado (70%), alto (85%), pico (95%) e dinâmico |
| Seeds | `seed_de_treino × 1.000.000 + episódio`; imitação com `+ 900.000` | 7001+ para ajustes; 8001+ para a 1ª avaliação; 9001+ para o resultado final |

Na 1ª avaliação, a divisão entre as fases era fixa no treino (35% Mezzalira, 45% sentido Jarinu, 20% conversão à esquerda).

No cenário dinâmico, cada seed sorteia de 3 a 6 trechos, com carga entre 50% e 95% e divisão própria entre as fases, com pelo menos 10% para cada uma.

## Segundo cruzamento: Nove de Julho × Latorre

Av. Nove de Julho × Av. Prefeito Luís Latorre (Jundiaí-SP): duas avenidas com canteiro central; a Nove de Julho tem 3 faixas por sentido e a Latorre, 2. O problema é o mesmo; só mudam as vias, as fases e a demanda. O código fica em `Intersection.latorre()`, `Latorre` e `sumo/latorre.*`, e o que é próprio de cada cruzamento é reunido em `Site`.

- **Rede:** importada do OpenStreetMap (© colaboradores do OpenStreetMap, licença ODbL) por `sumo/latorre-gerar.cmd`, em um recorte de ~200 m em volta do cruzamento. Cada pista da Nove de Julho é um nó, e os dois são ligados pelos trechos da Latorre no canteiro, de ~9 m, onde quem vai virar à esquerda espera. Três das quatro conversões à direita têm alça livre, fora do semáforo. O SUMO junta as duas metades em um semáforo só, com 20 ligações. O OpenStreetMap marca 3 faixas na Latorre; a equipe conferiu no local que são 2, e a cópia local do mapa foi corrigida (comentário no início de `sumo/latorre.osm`).
- **Faixas observadas (14):** as faixas de cada aproximação (3 na Nove de Julho, 2 na Latorre) e as 2 de cada trecho do canteiro. Como o OpenStreetMap divide a via em vários trechos, cada faixa observada é uma sequência de trechos, da linha de retenção para trás (no código, `"A_0+B_0"`). A fila e os veículos somam a sequência, e a distância de 30 m do detector é medida ao longo dela. Todas as faixas terminam em semáforo, então todas têm tempo de travessia medido.
- **Rede anterior:** até o commit `aaa9e57`, a rede era desenhada à mão, com canteiro de 24 m e braços retos de 300 m. Os resultados dela estão registrados em `docs/resultados.md`.
- **Observação (65 valores):** os mesmos tipos de informação do Caxambu, contados para 14 faixas e 4 fases.
- **Demanda:** o fluxo crítico por faixa é o mesmo nas duas avenidas, então a Latorre, com 2 faixas, recebe 2/3 dos veículos que receberia com 3.
- **Versão com 3 faixas na Latorre:** até o commit `f6e29b2`, com 18 faixas observadas, 81 valores e 25 ligações (seeds 12001+ e 13001+).

| Fase | Verde para | Faixas que definem a demanda da fase |
|---|---|---|
| 0 | Nove de Julho nos dois sentidos | Aproximações norte e sul |
| 1 | Nove de Julho norte, com o canteiro se esvaziando | Faixa da esquerda da Nove de Julho norte e o canteiro onde quem sobe a Nove de Julho espera para virar |
| 2 | Latorre nos dois sentidos; a esquerda do sentido leste cede ao sentido oeste | Aproximações leste e oeste e os dois trechos do canteiro |
| 3 | Latorre leste com esquerda protegida | Faixa da esquerda da Latorre leste e o canteiro onde quem vai para leste espera para virar |

Nas fases 1 e 3 entra a faixa da esquerda da aproximação porque o canteiro só cabe 1 carro por faixa: a fila de quem vai virar fica antes do cruzamento.

As fases 1 e 3 são puladas quando ninguém espera para virar.

| | Treino | Avaliação |
|---|---|---|
| Demanda | 1 a 3 trechos, carga entre 40% e 100%, parte da Nove de Julho sorteada entre 20% e 80% | Moderado, alto e pico (55% na Nove de Julho) e dinâmico |
| Seeds | As mesmas do Caxambu | 14001+ para ajustes; 15001+ para o resultado final (a versão com 3 faixas na Latorre usou 12001+ e 13001+; a rede simplificada, 10001+ e 11001+) |

## Métricas

Calculadas na hora de demanda (0 a 3600 s), seguida de 900 s sem novos veículos para esvaziar a rede:

| Métrica | Definição |
|---|---|
| Espera média | Média por veículo de `waitingTime + departDelay` (inclui quem aguardou para entrar na rede) |
| Fila média | Média por segundo do total de veículos parados |
| Vazão | Viagens concluídas até 3600 s |
| Espera total | Soma dos veículos parados, em veículo·s, até 3600 s |
| Não concluídos | Veículos ainda na rede ao fim dos 900 s extras |
