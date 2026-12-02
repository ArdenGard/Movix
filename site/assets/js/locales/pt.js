/**
 * Movix — Português (Brasil)
 * Keep keys in sync with en.js. Strings used with data-i18n-html may contain
 * simple markup.
 */
window.Movix = window.Movix || {};
window.Movix.locales = window.Movix.locales || {};

window.Movix.locales.pt = {
  /* Meta */
  'meta.title': 'Movix — Semáforos inteligentes para cidades que fluem',
  'meta.description':
    'A Movix usa inteligência artificial e aprendizado por reforço para controlar semáforos em tempo real, adaptando-se ao fluxo de veículos e tornando a mobilidade urbana mais eficiente.',

  /* Header & navigation */
  skip: 'Pular para o conteúdo',
  'brand.home': 'Movix — voltar ao início',
  'nav.label': 'Navegação principal',
  'nav.problem': 'O problema',
  'nav.solution': 'Solução',
  'nav.how': 'Como funciona',
  'nav.vision': 'Visão',
  'nav.licensing': 'Licenciamento',
  'nav.faq': 'FAQ',
  'nav.login': 'Entrar',
  'nav.language': 'Idioma',
  'nav.menuOpen': 'Abrir menu',
  'nav.menuClose': 'Fechar menu',
  'theme.toLight': 'Ativar tema claro',
  'theme.toDark': 'Ativar tema escuro',

  /* Hero */
  'hero.eyebrow': 'Gestão de tráfego com inteligência artificial',
  'hero.title': 'Semáforos que decidem.<br><span class="text-accent">Cidades que fluem.</span>',
  'hero.lead':
    'A Movix substitui tempos fixos por decisões em tempo real. Nossa IA observa a quantidade de veículos em cada via e escolhe a melhor fase do semáforo, aprendendo a reduzir filas e tempo de espera.',
  'hero.ctaPrimary': 'Solicitar apresentação',
  'hero.ctaSecondary': 'Ver como funciona',
  'hero.fact1': 'Aprendizado por reforço (PPO)',
  'hero.fact2': 'Validado no simulador SUMO',
  'hero.fact3': 'Arquitetura pensada para a cidade inteira',

  /* Simulation */
  'sim.title': 'Interseção em tempo real',
  'sim.badge': 'Simulação ilustrativa',
  'sim.modeLabel': 'Modo de controle do semáforo',
  'sim.fixed': 'Tempo fixo',
  'sim.adaptive': 'Movix (adaptativo)',
  'sim.canvasLabel':
    'Animação de um cruzamento com quatro vias, mostrando veículos em movimento, veículos parados e o estado de cada semáforo.',
  'sim.pause': 'Pausar simulação',
  'sim.play': 'Retomar simulação',
  'sim.reset': 'Reiniciar simulação',
  'sim.legendMoving': 'Em movimento',
  'sim.legendStopped': 'Parado',
  'sim.legendZone': 'Zona de detecção',
  'sim.waitFixed': 'Espera média · tempo fixo',
  'sim.waitAdaptive': 'Espera média · Movix',
  'sim.stopped': 'Veículos parados agora',
  'sim.note':
    'Visualização simplificada: os dois modos recebem exatamente o mesmo fluxo de veículos. O agente real da Movix é treinado com PPO no simulador SUMO.',

  /* Problem */
  'problem.eyebrow': 'O problema',
  'problem.title': 'O trânsito muda a cada minuto. A maioria dos semáforos, não.',
  'problem.lead':
    'Grande parte dos semáforos ainda opera com planos de tempo fixo, definidos a partir de contagens feitas no passado. Quando o fluxo real foge do previsto, toda a cidade paga a conta.',
  'problem.card1Title': 'Tempos fixos, ruas dinâmicas',
  'problem.card1Text':
    'Ciclos programados não percebem acidentes, eventos, obras ou picos fora do horário previsto. O plano continua o mesmo, mesmo quando a rua já mudou.',
  'problem.card2Title': 'Espera sem motivo',
  'problem.card2Text':
    'Motoristas, ônibus e veículos de emergência param no vermelho enquanto a via transversal está vazia. Cada segundo perdido se multiplica por milhares de pessoas.',
  'problem.card3Title': 'Custos que se acumulam',
  'problem.card3Text':
    'Horas improdutivas, combustível desperdiçado, mais emissões e um transporte público menos previsível. Um custo invisível pago todos os dias.',
  'problem.quote':
    'Imagine esperar no sinal vermelho enquanto a via à frente está completamente vazia. Agora imagine uma cidade inteira onde os semáforos <strong>tomam decisões mais inteligentes.</strong>',

  /* Solution */
  'solution.eyebrow': 'A solução',
  'solution.title': 'Um controlador que aprende com o próprio trânsito',
  'solution.lead':
    'Nosso MVP é um controlador inteligente de semáforos desenvolvido em Java. Em vez de seguir um cronograma, ele usa aprendizado por reforço para decidir, a cada momento, qual fase do semáforo atende melhor a interseção.',
  'solution.f1Title': 'Decisões em tempo real',
  'solution.f1Text':
    'Cada mudança de fase considera as condições atuais da interseção, como a quantidade de veículos aguardando em cada via.',
  'solution.f2Title': 'Aprendizado por reforço (PPO)',
  'solution.f2Text':
    'Usamos o Proximal Policy Optimization, um algoritmo estável e amplamente adotado, para treinar o agente a reduzir filas e tempo de espera.',
  'solution.f3Title': 'Testado sem riscos',
  'solution.f3Text':
    'Todo o aprendizado acontece no SUMO, um simulador de tráfego, antes de qualquer contato com ruas reais.',
  'solution.f4Title': 'Pensado para escalar',
  'solution.f4Text':
    'A arquitetura foi projetada para evoluir de uma única interseção para corredores, regiões e, por fim, a cidade inteira.',

  'compare.title': 'Tempo fixo × Movix',
  'compare.caption': 'Comparação entre semáforos de tempo fixo e o controle adaptativo da Movix',
  'compare.criterion': 'Critério',
  'compare.fixed': 'Tempo fixo',
  'compare.row1': 'Base da decisão',
  'compare.row1Fixed': 'Cronograma pré-definido',
  'compare.row1Movix': 'Condições atuais do tráfego',
  'compare.row2': 'Reação a imprevistos',
  'compare.row2Fixed': 'Só após reprogramação manual',
  'compare.row2Movix': 'A cada nova decisão do agente',
  'compare.row3': 'Evolução',
  'compare.row3Fixed': 'Depende de novos estudos de campo',
  'compare.row3Movix': 'Política refinada com treinamento',
  'compare.row4': 'Escala',
  'compare.row4Fixed': 'Cruzamentos isolados',
  'compare.row4Movix': 'Rede coordenada e hierárquica',

  /* How it works */
  'how.eyebrow': 'Como funciona',
  'how.title': 'Observar, decidir, aprender',
  'how.lead':
    'O agente da Movix segue o ciclo do aprendizado por reforço. Durante o treinamento, cada decisão gera um retorno que ensina o sistema a agir melhor na próxima vez.',
  'how.step1Title': 'Observar',
  'how.step1Text':
    'O agente lê o estado da interseção: veículos aguardando, tamanho das filas e a fase atual de cada semáforo.',
  'how.step2Title': 'Decidir',
  'how.step2Text':
    'Com base nesse estado, a política escolhe a próxima ação do semáforo, como manter a fase atual ou alternar para outra.',
  'how.step3Title': 'Receber feedback',
  'how.step3Text':
    'No treinamento, cada ação recebe uma recompensa, que é maior quando as filas e o tempo de espera diminuem.',
  'how.step4Title': 'Aprender',
  'how.step4Text':
    'O PPO ajusta a política aos poucos. Com o tempo, o agente descobre estratégias eficientes para gerenciar o tráfego.',
  'how.loop':
    'O ciclo se repete milhares de vezes durante o treinamento, refinando a política a cada iteração.',
  'how.labTitle': 'Um laboratório seguro: o simulador SUMO',
  'how.labText':
    'Treinamos e avaliamos o agente em um ambiente controlado, criado no SUMO (Simulation of Urban MObility). Assim, podemos testar cenários diversos, como horários de pico e mudanças repentinas de demanda, sem afetar o trânsito real.',
  'how.stackLabel': 'Base tecnológica do MVP',
  'how.chipRl': 'Aprendizado por reforço',

  /* Vision */
  'vision.eyebrow': 'Nossa visão',
  'vision.title': 'De uma interseção inteligente a uma cidade inteligente',
  'vision.lead':
    'Controlar um cruzamento é só o começo. Nossa visão de longo prazo é uma rede hierárquica de semáforos inteligentes, em que diferentes níveis de inteligência trabalham juntos.',
  'vision.current': 'MVP atual',
  'vision.l1Title': 'Interseção',
  'vision.l1Text': 'Agentes de IA controlam cada cruzamento individualmente, reagindo às filas locais.',
  'vision.l2Title': 'Zona',
  'vision.l2Text':
    'Gestores coordenam grupos de interseções vizinhas, evitando que as filas se propaguem e criando ondas verdes.',
  'vision.l3Title': 'Região',
  'vision.l3Text': 'Camadas superiores equilibram o fluxo entre bairros e grandes corredores de tráfego.',
  'vision.l4Title': 'Cidade',
  'vision.l4Text':
    'Uma visão integrada da mobilidade urbana, conectando todas as regiões em um único sistema.',
  'vision.diagramLabel':
    'Diagrama da rede hierárquica: interseções coordenadas por zonas, zonas por regiões e regiões pela cidade.',

  /* Benefits */
  'benefits.eyebrow': 'Benefícios',
  'benefits.title': 'Valor para quem governa e para quem circula',
  'benefits.lead':
    'Uma mobilidade mais eficiente gera impacto direto na qualidade de vida, no meio ambiente e na gestão pública.',
  'benefits.b1Title': 'Menos tempo parado',
  'benefits.b1Text': 'Fases ajustadas à demanda real reduzem filas e esperas desnecessárias nos cruzamentos.',
  'benefits.b2Title': 'Menos emissões',
  'benefits.b2Text':
    'Menos motores em marcha lenta e menos ciclos de frenagem e aceleração significam menos poluentes no ar.',
  'benefits.b3Title': 'Transporte público mais previsível',
  'benefits.b3Text': 'Um fluxo mais estável ajuda ônibus e serviços essenciais a cumprir horários e trajetos.',
  'benefits.b4Title': 'Decisões baseadas em dados',
  'benefits.b4Text':
    'Informações agregadas de fluxo apoiam o planejamento urbano e a priorização de investimentos públicos.',
  'benefits.b5Title': 'Implantação gradual',
  'benefits.b5Text':
    'Comece por uma interseção ou um corredor piloto e expanda conforme os resultados forem comprovados.',
  'benefits.b6Title': 'Infraestrutura aproveitada',
  'benefits.b6Text':
    'A proposta é integrar a inteligência da Movix aos controladores existentes, reduzindo custos de substituição.',
  'benefits.note':
    'Benefícios esperados com base nos objetivos do sistema. Os resultados serão quantificados nas próximas fases de validação.',

  /* Roadmap */
  'roadmap.eyebrow': 'Roadmap',
  'roadmap.title': 'Do protótipo à cidade',
  'roadmap.lead':
    'Uma ideia não basta: começamos construindo algo real. Este é o caminho que planejamos percorrer.',
  'roadmap.statusCurrent': 'Em andamento',
  'roadmap.statusNext': 'Próximo passo',
  'roadmap.statusPlanned': 'Planejado',
  'roadmap.statusVision': 'Visão',
  'roadmap.p1Phase': 'Fase 1',
  'roadmap.p1Title': 'MVP de interseção',
  'roadmap.p1Text':
    'Controlador inteligente de um cruzamento, desenvolvido em Java, treinado com PPO e integrado ao SUMO.',
  'roadmap.p2Phase': 'Fase 2',
  'roadmap.p2Title': 'Coordenação entre interseções',
  'roadmap.p2Text': 'Múltiplos agentes e gestores de zona coordenando cruzamentos vizinhos em simulação.',
  'roadmap.p3Phase': 'Fase 3',
  'roadmap.p3Title': 'Projeto piloto',
  'roadmap.p3Text':
    'Implantação controlada em um corredor real, em parceria com um município, com monitoramento e métricas de impacto.',
  'roadmap.p4Phase': 'Fase 4',
  'roadmap.p4Title': 'Escala urbana',
  'roadmap.p4Text': 'Plataforma hierárquica completa, coordenando regiões e cidades inteiras.',

  /* Licensing */
  'licensing.eyebrow': 'Licenciamento',
  'licensing.title': 'Modelos flexíveis para cada esfera de governo',
  'licensing.lead':
    'A Movix é oferecida por meio de licenças de uso, por aquisição ou por assinatura, e pode ser implantada em cidades e regiões de qualquer lugar do mundo.',
  'licensing.municipal': 'Prefeituras',
  'licensing.state': 'Governos estaduais',
  'licensing.national': 'Governos nacionais',
  'licensing.priceLabel': 'Investimento',
  'licensing.price': 'Sob consulta',
  'licensing.cta': 'Falar com a equipe',
  'licensing.pilotAudience': 'Para validar resultados',
  'licensing.pilotName': 'Programa Piloto',
  'licensing.pilotDesc':
    'Implantação em um corredor ou conjunto reduzido de interseções, com prazo definido e avaliação de impacto.',
  'licensing.pilotF1': 'Escopo limitado e controlado',
  'licensing.pilotF2': 'Calibração com dados locais',
  'licensing.pilotF3': 'Relatório de resultados',
  'licensing.pilotF4': 'Conversão para licença completa',
  'licensing.subAudience': 'Para prefeituras',
  'licensing.subBadge': 'Mais flexível',
  'licensing.subName': 'Assinatura',
  'licensing.subDesc':
    'Licença de uso recorrente (aluguel), com custos previsíveis e evolução contínua da plataforma.',
  'licensing.subF1': 'Cobrança anual por interseção',
  'licensing.subF2': 'Atualizações dos modelos de IA',
  'licensing.subF3': 'Painel de monitoramento do tráfego',
  'licensing.subF4': 'Suporte técnico dedicado',
  'licensing.instAudience': 'Para estados e países',
  'licensing.instName': 'Licença Institucional',
  'licensing.instDesc':
    'Aquisição de licença de longo prazo para implantações em grande escala, com governança e soberania sobre os dados.',
  'licensing.instF1': 'Implantação em escala regional ou nacional',
  'licensing.instF2': 'Opção de hospedagem própria (on‑premise)',
  'licensing.instF3': 'Integração com centros de controle',
  'licensing.instF4': 'Capacitação das equipes técnicas',

  /* FAQ */
  'faq.eyebrow': 'Perguntas frequentes',
  'faq.title': 'O que gestores públicos costumam perguntar',
  'faq.helpTitle': 'Ainda tem dúvidas?',
  'faq.helpText': 'Nossa equipe pode apresentar a solução em detalhes para a sua instituição.',
  'faq.helpCta': 'Entrar em contato',
  'faq.q1': 'A Movix já funciona em ruas reais?',
  'faq.a1':
    'Ainda não. Hoje temos um MVP funcional: um controlador de semáforo com IA, desenvolvido em Java e testado no simulador SUMO. Os próximos passos são a coordenação entre várias interseções e, depois, um projeto piloto com um município parceiro.',
  'faq.q2': 'Por que treinar a IA em simulação?',
  'faq.a2':
    'A simulação permite treinar e avaliar o agente em uma enorme variedade de cenários, incluindo picos e situações atípicas, sem qualquer risco para motoristas e pedestres.',
  'faq.q3': 'O que é PPO?',
  'faq.a3':
    'Proximal Policy Optimization é um algoritmo de aprendizado por reforço. Ele melhora a política de decisão do agente em pequenos passos controlados, o que torna o treinamento mais estável e confiável.',
  'faq.q4': 'Será preciso trocar todos os semáforos?',
  'faq.a4':
    'Nossa proposta é aproveitar ao máximo a infraestrutura existente, integrando a inteligência da Movix aos controladores semafóricos, com implantação gradual por interseção ou corredor.',
  'faq.q5': 'E se o sistema falhar?',
  'faq.a5':
    'Segurança é um requisito de projeto: em caso de falha de comunicação ou de sensores, a interseção deve retornar automaticamente a um plano de tempo fixo seguro.',
  'faq.q6': 'Quais dados o sistema utiliza?',
  'faq.a6':
    'O sistema trabalha com informações agregadas de tráfego, como contagem de veículos e tamanho das filas. O objetivo é medir o fluxo, não identificar pessoas.',
  'faq.q7': 'Como funciona o licenciamento?',
  'faq.a7':
    'Oferecemos licenças por assinatura (aluguel) ou por aquisição de longo prazo, dimensionadas pelo número de interseções e pela esfera de governo. Um programa piloto permite validar os resultados antes da expansão.',

  /* Contact */
  'contact.eyebrow': 'Contato',
  'contact.title': 'Vamos levar a Movix para a sua cidade?',
  'contact.lead':
    'Fale com a nossa equipe para agendar uma apresentação técnica, discutir um projeto piloto ou entender o modelo de licenciamento ideal para a sua instituição.',
  'contact.point1': 'Apresentação técnica da solução',
  'contact.point2': 'Estudo de viabilidade para projeto piloto',
  'contact.point3': 'Proposta de licenciamento sob medida',

  /* Form */
  'form.name': 'Nome completo',
  'form.email': 'E-mail institucional',
  'form.org': 'Instituição',
  'form.role': 'Cargo',
  'form.sphere': 'Esfera de governo',
  'form.sphereSelect': 'Selecione uma opção',
  'form.sphereMunicipal': 'Municipal',
  'form.sphereState': 'Estadual',
  'form.sphereNational': 'Nacional / Federal',
  'form.sphereOther': 'Outra instituição',
  'form.message': 'Mensagem',
  'form.optional': '(opcional)',
  'form.messagePlaceholder': 'Conte um pouco sobre os desafios de mobilidade da sua região.',
  'form.privacy': 'Seus dados serão usados apenas para retornarmos o contato.',
  'form.submit': 'Enviar solicitação',
  'form.errorRequired': 'Preencha este campo.',
  'form.errorEmail': 'Informe um e-mail válido.',
  'form.errorSelect': 'Selecione uma opção.',
  'form.success':
    'Obrigado! Recebemos sua solicitação e entraremos em contato em breve. (Versão de demonstração: nenhum dado foi enviado.)',

  /* Footer */
  'footer.tagline': 'Inteligência artificial para semáforos que se adaptam ao trânsito real.',
  'footer.product': 'Produto',
  'footer.benefits': 'Benefícios',
  'footer.project': 'Projeto',
  'footer.roadmap': 'Roadmap',
  'footer.contact': 'Contato',
  'footer.access': 'Acesso',
  'footer.login': 'Entrar na plataforma',
  'footer.rights': 'Todos os direitos reservados.',
  'footer.academic': 'Projeto acadêmico em desenvolvimento.',
};
