# Movix

MVP de controle inteligente de semáforos, iniciado como projeto de faculdade. O projeto explora aprendizado por reforço (PPO) com Java e SUMO em uma interseção.

Este repositório contém a página web do MVP, feita com HTML, CSS e JavaScript. A demonstração interativa compara tempos fixos com um controle adaptativo ilustrativo no navegador. Os arquivos do agente PPO e da integração Java/SUMO ficam fora deste pacote.

Abra `index.html` em um navegador para executar a demonstração.

## Estrutura

```
index.html              Landing page
login.html              Página de login (em branco por enquanto)
assets/
  css/
    tokens.css          Cores, fontes, espaçamentos e temas (escuro = padrão, claro)
    base.css            Reset, tipografia, layout, utilitários e animação de entrada
    components.css      Botões, badges, cards, header, footer, formulário, FAQ
    sections.css        Estilos de cada seção da página, na ordem em que aparecem
  js/
    theme-init.js       Aplica o tema salvo antes da renderização (carregado no <head>)
    core.js             Namespace `window.Movix`, localStorage seguro e eventos
    locales/pt.js       Textos em português
    locales/en.js       Textos em inglês
    i18n.js             Troca de idioma
    theme.js            Troca de tema
    navigation.js       Header fixo, menu mobile e destaque da seção atual
    reveal.js           Animação de entrada ao rolar a página
    hierarchy.js        Diagrama interativo da seção "Visão"
    traffic-sim.js      Simulação da interseção no hero (modelo + renderização)
    contact-form.js     Validação do formulário de contato
    main.js             Inicializa todos os módulos
  img/
    logo.svg, favicon.svg   Logo provisória
```

## Como editar

- **Textos:** todo texto visível tem uma chave em `data-i18n`. Altere a chave correspondente em `locales/pt.js` **e** em `locales/en.js`. O texto em português que está no HTML é só um fallback para quando o JavaScript não roda.
  - `data-i18n="chave"` substitui o texto.
  - `data-i18n-html="chave"` substitui o HTML (use só com textos que nós mesmos escrevemos).
  - `data-i18n-attr="aria-label:chave;placeholder:outra"` traduz atributos.
- **Cores e temas:** altere apenas `assets/css/tokens.css`. O tema claro sobrescreve só os tokens de cor.
- **Logo:** a marca aparece inline no header e no footer de `index.html` e também em `assets/img/`. Ao trocar a identidade visual, atualize os três lugares.
- **Simulação:** os parâmetros (taxa de chegada de veículos, tempos de verde etc.) ficam no objeto `CONFIG` em `traffic-sim.js`. A simulação é ilustrativa: compara um semáforo de tempo fixo com um controle adaptativo simples, ambos recebendo o mesmo fluxo de veículos. Ela não é o agente PPO real.

## Pendências

- `login.html`: autenticação ainda não implementada.
- Formulário de contato: só valida e confirma na tela. Ainda não há backend para enviar os dados.
