/**
 * Movix — English
 * Keep keys in sync with pt.js. Strings used with data-i18n-html may contain
 * simple markup.
 */
window.Movix = window.Movix || {};
window.Movix.locales = window.Movix.locales || {};

window.Movix.locales.en = {
  /* Meta */
  'meta.title': 'Movix — Intelligent traffic lights for cities that flow',
  'meta.description':
    'Movix uses artificial intelligence and reinforcement learning to control traffic lights in real time, adapting to vehicle flow and making urban mobility more efficient.',

  /* Header & navigation */
  skip: 'Skip to content',
  'brand.home': 'Movix — back to top',
  'nav.label': 'Main navigation',
  'nav.problem': 'The problem',
  'nav.solution': 'Solution',
  'nav.how': 'How it works',
  'nav.vision': 'Vision',
  'nav.licensing': 'Licensing',
  'nav.faq': 'FAQ',
  'nav.login': 'Log in',
  'nav.language': 'Language',
  'nav.menuOpen': 'Open menu',
  'nav.menuClose': 'Close menu',
  'theme.toLight': 'Switch to light theme',
  'theme.toDark': 'Switch to dark theme',

  /* Hero */
  'hero.eyebrow': 'AI-powered traffic management',
  'hero.title': 'Traffic lights that decide.<br><span class="text-accent">Cities that flow.</span>',
  'hero.lead':
    'Movix replaces fixed timings with real-time decisions. Our AI observes how many vehicles are on each road and picks the best signal phase, learning to reduce queues and waiting times.',
  'hero.ctaPrimary': 'Request a briefing',
  'hero.ctaSecondary': 'See how it works',
  'hero.fact1': 'Reinforcement learning (PPO)',
  'hero.fact2': 'Validated in the SUMO simulator',
  'hero.fact3': 'Architecture designed for the whole city',

  /* Simulation */
  'sim.title': 'Live intersection',
  'sim.badge': 'Illustrative simulation',
  'sim.modeLabel': 'Traffic light control mode',
  'sim.fixed': 'Fixed timing',
  'sim.adaptive': 'Movix (adaptive)',
  'sim.canvasLabel':
    'Animation of a four-way intersection showing moving vehicles, stopped vehicles and the state of each traffic light.',
  'sim.pause': 'Pause simulation',
  'sim.play': 'Resume simulation',
  'sim.reset': 'Restart simulation',
  'sim.legendMoving': 'Moving',
  'sim.legendStopped': 'Stopped',
  'sim.legendZone': 'Detection zone',
  'sim.waitFixed': 'Average wait · fixed timing',
  'sim.waitAdaptive': 'Average wait · Movix',
  'sim.stopped': 'Vehicles stopped now',
  'sim.note':
    'Simplified visualisation: both modes receive exactly the same vehicle flow. The real Movix agent is trained with PPO in the SUMO simulator.',

  /* Problem */
  'problem.eyebrow': 'The problem',
  'problem.title': 'Traffic changes every minute. Most traffic lights don’t.',
  'problem.lead':
    'Many traffic lights still run on fixed-time plans, based on vehicle counts taken in the past. When real traffic deviates from the forecast, the whole city pays the price.',
  'problem.card1Title': 'Fixed timings, dynamic streets',
  'problem.card1Text':
    'Pre-programmed cycles can’t see accidents, events, roadworks or unexpected peaks. The plan stays the same even after the street has changed.',
  'problem.card2Title': 'Waiting for no reason',
  'problem.card2Text':
    'Drivers, buses and emergency vehicles stop at red lights while the crossing road is empty. Every lost second is multiplied by thousands of people.',
  'problem.card3Title': 'Costs that add up',
  'problem.card3Text':
    'Lost hours, wasted fuel, higher emissions and less reliable public transport. An invisible cost paid every single day.',
  'problem.quote':
    'Imagine waiting at a red light while the road ahead is completely empty. Now imagine an entire city where traffic lights <strong>make smarter decisions.</strong>',

  /* Solution */
  'solution.eyebrow': 'The solution',
  'solution.title': 'A controller that learns from traffic itself',
  'solution.lead':
    'Our MVP is an intelligent traffic light controller built in Java. Instead of following a fixed schedule, it uses reinforcement learning to decide, at every moment, which signal phase best serves the intersection.',
  'solution.f1Title': 'Real-time decisions',
  'solution.f1Text':
    'Every phase change considers current conditions at the intersection, such as the number of vehicles waiting on each road.',
  'solution.f2Title': 'Reinforcement learning (PPO)',
  'solution.f2Text':
    'We use Proximal Policy Optimization, a stable and widely adopted algorithm, to train the agent to reduce queues and waiting times.',
  'solution.f3Title': 'Tested without risk',
  'solution.f3Text':
    'All learning takes place in SUMO, a traffic simulator, before any contact with real streets.',
  'solution.f4Title': 'Built to scale',
  'solution.f4Text':
    'The architecture is designed to grow from a single intersection to corridors, regions and, ultimately, the entire city.',

  'compare.title': 'Fixed timing vs. Movix',
  'compare.caption': 'Comparison between fixed-time traffic lights and Movix adaptive control',
  'compare.criterion': 'Criterion',
  'compare.fixed': 'Fixed timing',
  'compare.row1': 'Decision basis',
  'compare.row1Fixed': 'Pre-defined schedule',
  'compare.row1Movix': 'Current traffic conditions',
  'compare.row2': 'Response to the unexpected',
  'compare.row2Fixed': 'Only after manual reprogramming',
  'compare.row2Movix': 'With every new agent decision',
  'compare.row3': 'Improvement',
  'compare.row3Fixed': 'Depends on new field studies',
  'compare.row3Movix': 'Policy refined through training',
  'compare.row4': 'Scale',
  'compare.row4Fixed': 'Isolated intersections',
  'compare.row4Movix': 'Coordinated, hierarchical network',

  /* How it works */
  'how.eyebrow': 'How it works',
  'how.title': 'Observe, decide, learn',
  'how.lead':
    'The Movix agent follows the reinforcement learning loop. During training, every decision produces feedback that teaches the system to act better next time.',
  'how.step1Title': 'Observe',
  'how.step1Text':
    'The agent reads the state of the intersection: vehicles waiting, queue lengths and the current phase of each traffic light.',
  'how.step2Title': 'Decide',
  'how.step2Text':
    'Based on that state, the policy chooses the next signal action, such as keeping the current phase or switching to another.',
  'how.step3Title': 'Get feedback',
  'how.step3Text':
    'During training, each action receives a reward, which is higher when queues and waiting times go down.',
  'how.step4Title': 'Learn',
  'how.step4Text':
    'PPO gradually adjusts the policy. Over time, the agent discovers efficient strategies to manage traffic.',
  'how.loop': 'The loop repeats thousands of times during training, refining the policy with every iteration.',
  'how.labTitle': 'A safe laboratory: the SUMO simulator',
  'how.labText':
    'We train and evaluate the agent in a controlled environment built with SUMO (Simulation of Urban MObility). This lets us test a wide range of scenarios, such as rush hours and sudden changes in demand, without affecting real traffic.',
  'how.stackLabel': 'MVP technology stack',
  'how.chipRl': 'Reinforcement learning',

  /* Vision */
  'vision.eyebrow': 'Our vision',
  'vision.title': 'From one intelligent intersection to an intelligent city',
  'vision.lead':
    'Controlling one intersection is just the beginning. Our long-term vision is a hierarchical network of intelligent traffic lights, where different levels of intelligence work together.',
  'vision.current': 'Current MVP',
  'vision.l1Title': 'Intersection',
  'vision.l1Text': 'AI agents control each intersection individually, reacting to local queues.',
  'vision.l2Title': 'Zone',
  'vision.l2Text':
    'Managers coordinate groups of neighbouring intersections, preventing queues from spreading and creating green waves.',
  'vision.l3Title': 'Region',
  'vision.l3Text': 'Higher layers balance traffic flow between districts and major corridors.',
  'vision.l4Title': 'City',
  'vision.l4Text': 'An integrated view of urban mobility, connecting every region into a single system.',
  'vision.diagramLabel':
    'Hierarchical network diagram: intersections coordinated by zones, zones by regions and regions by the city.',

  /* Benefits */
  'benefits.eyebrow': 'Benefits',
  'benefits.title': 'Value for those who govern and those who travel',
  'benefits.lead':
    'More efficient mobility has a direct impact on quality of life, the environment and public management.',
  'benefits.b1Title': 'Less time stopped',
  'benefits.b1Text': 'Phases adjusted to real demand reduce queues and unnecessary waiting at intersections.',
  'benefits.b2Title': 'Lower emissions',
  'benefits.b2Text':
    'Fewer idling engines and fewer stop-and-go cycles mean fewer pollutants in the air.',
  'benefits.b3Title': 'More reliable public transport',
  'benefits.b3Text': 'A steadier flow helps buses and essential services keep to their schedules and routes.',
  'benefits.b4Title': 'Data-driven decisions',
  'benefits.b4Text':
    'Aggregated flow information supports urban planning and the prioritisation of public investment.',
  'benefits.b5Title': 'Gradual rollout',
  'benefits.b5Text': 'Start with one intersection or a pilot corridor and expand as results are proven.',
  'benefits.b6Title': 'Existing infrastructure',
  'benefits.b6Text':
    'The goal is to integrate Movix intelligence with existing controllers, reducing replacement costs.',
  'benefits.note':
    'Expected benefits based on the system’s objectives. Results will be quantified in the upcoming validation phases.',

  /* Roadmap */
  'roadmap.eyebrow': 'Roadmap',
  'roadmap.title': 'From prototype to city',
  'roadmap.lead': 'A great idea is not enough: we started by building something real. This is the path ahead.',
  'roadmap.statusCurrent': 'In progress',
  'roadmap.statusNext': 'Next step',
  'roadmap.statusPlanned': 'Planned',
  'roadmap.statusVision': 'Vision',
  'roadmap.p1Phase': 'Phase 1',
  'roadmap.p1Title': 'Intersection MVP',
  'roadmap.p1Text':
    'An intelligent controller for one intersection, built in Java, trained with PPO and integrated with SUMO.',
  'roadmap.p2Phase': 'Phase 2',
  'roadmap.p2Title': 'Coordinated intersections',
  'roadmap.p2Text': 'Multiple agents and zone managers coordinating neighbouring intersections in simulation.',
  'roadmap.p3Phase': 'Phase 3',
  'roadmap.p3Title': 'Pilot project',
  'roadmap.p3Text':
    'A controlled deployment on a real corridor, in partnership with a city, with monitoring and impact metrics.',
  'roadmap.p4Phase': 'Phase 4',
  'roadmap.p4Title': 'Urban scale',
  'roadmap.p4Text': 'A complete hierarchical platform coordinating regions and entire cities.',

  /* Licensing */
  'licensing.eyebrow': 'Licensing',
  'licensing.title': 'Flexible models for every level of government',
  'licensing.lead':
    'Movix is offered through usage licences, either purchased or by subscription, and can be deployed in cities and regions anywhere in the world.',
  'licensing.municipal': 'City governments',
  'licensing.state': 'State governments',
  'licensing.national': 'National governments',
  'licensing.priceLabel': 'Investment',
  'licensing.price': 'On request',
  'licensing.cta': 'Talk to our team',
  'licensing.pilotAudience': 'To validate results',
  'licensing.pilotName': 'Pilot Programme',
  'licensing.pilotDesc':
    'Deployment on a corridor or a small group of intersections, with a defined timeframe and impact assessment.',
  'licensing.pilotF1': 'Limited, controlled scope',
  'licensing.pilotF2': 'Calibration with local data',
  'licensing.pilotF3': 'Results report',
  'licensing.pilotF4': 'Upgrade to a full licence',
  'licensing.subAudience': 'For city governments',
  'licensing.subBadge': 'Most flexible',
  'licensing.subName': 'Subscription',
  'licensing.subDesc':
    'A recurring usage licence (rental) with predictable costs and continuous platform improvements.',
  'licensing.subF1': 'Annual fee per intersection',
  'licensing.subF2': 'AI model updates',
  'licensing.subF3': 'Traffic monitoring dashboard',
  'licensing.subF4': 'Dedicated technical support',
  'licensing.instAudience': 'For states and countries',
  'licensing.instName': 'Institutional Licence',
  'licensing.instDesc':
    'A long-term licence purchase for large-scale deployments, with governance and data sovereignty.',
  'licensing.instF1': 'Regional or national scale deployment',
  'licensing.instF2': 'Self-hosting option (on‑premise)',
  'licensing.instF3': 'Integration with traffic control centres',
  'licensing.instF4': 'Training for technical teams',

  /* FAQ */
  'faq.eyebrow': 'FAQ',
  'faq.title': 'What public managers usually ask',
  'faq.helpTitle': 'Still have questions?',
  'faq.helpText': 'Our team can present the solution in detail to your institution.',
  'faq.helpCta': 'Get in touch',
  'faq.q1': 'Is Movix already running on real streets?',
  'faq.a1':
    'Not yet. Today we have a working MVP: an AI traffic light controller built in Java and tested in the SUMO simulator. The next steps are coordination across multiple intersections and then a pilot project with a partner city.',
  'faq.q2': 'Why train the AI in simulation?',
  'faq.a2':
    'Simulation lets us train and evaluate the agent across a huge variety of scenarios, including peaks and unusual situations, with no risk to drivers or pedestrians.',
  'faq.q3': 'What is PPO?',
  'faq.a3':
    'Proximal Policy Optimization is a reinforcement learning algorithm. It improves the agent’s decision policy in small, controlled steps, which makes training more stable and reliable.',
  'faq.q4': 'Will every traffic light need to be replaced?',
  'faq.a4':
    'Our approach is to make the most of existing infrastructure, integrating Movix intelligence with traffic signal controllers and rolling out gradually by intersection or corridor.',
  'faq.q5': 'What if the system fails?',
  'faq.a5':
    'Safety is a design requirement: if communication or sensors fail, the intersection must automatically fall back to a safe fixed-time plan.',
  'faq.q6': 'What data does the system use?',
  'faq.a6':
    'The system works with aggregated traffic information, such as vehicle counts and queue lengths. The goal is to measure flow, not to identify people.',
  'faq.q7': 'How does licensing work?',
  'faq.a7':
    'We offer subscription (rental) licences or long-term purchases, sized by the number of intersections and the level of government. A pilot programme lets you validate results before expanding.',

  /* Contact */
  'contact.eyebrow': 'Contact',
  'contact.title': 'Shall we bring Movix to your city?',
  'contact.lead':
    'Talk to our team to schedule a technical briefing, discuss a pilot project or find the right licensing model for your institution.',
  'contact.point1': 'Technical presentation of the solution',
  'contact.point2': 'Feasibility study for a pilot project',
  'contact.point3': 'Tailored licensing proposal',

  /* Form */
  'form.name': 'Full name',
  'form.email': 'Work email',
  'form.org': 'Institution',
  'form.role': 'Job title',
  'form.sphere': 'Level of government',
  'form.sphereSelect': 'Select an option',
  'form.sphereMunicipal': 'Municipal',
  'form.sphereState': 'State',
  'form.sphereNational': 'National / Federal',
  'form.sphereOther': 'Other institution',
  'form.message': 'Message',
  'form.optional': '(optional)',
  'form.messagePlaceholder': 'Tell us a little about the mobility challenges in your region.',
  'form.privacy': 'Your data will only be used to get back to you.',
  'form.submit': 'Send request',
  'form.errorRequired': 'Please fill in this field.',
  'form.errorEmail': 'Please enter a valid email address.',
  'form.errorSelect': 'Please select an option.',
  'form.success':
    'Thank you! We have received your request and will be in touch soon. (Demo version: no data was sent.)',

  /* Footer */
  'footer.tagline': 'Artificial intelligence for traffic lights that adapt to real traffic.',
  'footer.product': 'Product',
  'footer.benefits': 'Benefits',
  'footer.project': 'Project',
  'footer.roadmap': 'Roadmap',
  'footer.contact': 'Contact',
  'footer.access': 'Access',
  'footer.login': 'Log in to the platform',
  'footer.rights': 'All rights reserved.',
  'footer.academic': 'Academic project in development.',
};
