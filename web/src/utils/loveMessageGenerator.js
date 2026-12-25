// Telugish (Telugu in English script) & English Love Message Generator Engine for PWA
const openings = [
  "Nuvvu naa jeevithamlo ki vachina tarvatha nenu chaala happy ga unnanu.",
  "Naa day neetho matladithene complete avutundi, nuvvu lekunda naku em thochadu.",
  "Nuvvu naa life lo undadam naku dorikina pedda blessing ra.",
  "Nuvvu lekapothe naa prapancham chaala empty ga untundi.",
  "Naa prathi aalochana neethone modalavutundi, ninnu entho premistunnanu.",
  "Nuvvu thodu unte naku ye tension undadu, entho prasanthamga untundi.",
  "Nee prema naku prathi roju oka kotha energy isthundi ra.",
  "Nuvvu naa life ki ichina happiness nenu eppudoo maruvagalen.",
  "Prathi roju poddunne lechina ventane naa modhati aalochana nuvve.",
  "Neetho unnanni rojulu naa life lo srustinchabaddana best days.",
  "Nuvvu lekunda naa prathi roju chaala bore ga anipisthundi.",
  "Nee naduma nenu unte chaalu, prapancham tho naku pani ledu.",
  "Nuvvu naa kosam thoina prathi chinna vishayam naku chaala special.",
  "Prathi nimisham neetho gadapadanike nenu thapathamaapaduthunnanu.",
  "Nee pilupu vintene naa gundello kotha santosham nindipothundi.",
  "Nuvvu naku dorakadam nenu chesukunna adhrustam ra.",
  "Nee thodu naa jeevithaniki entho goppa velugu ichindi.",
  "Nuvvu naa hrudayamlo chinnappati kalala vachavu ra.",
  "Nee pakkana unte naku edaina sadhinchalane dhairyam vasthundi.",
  "Nuvvu lekunda oka roju gadapadame naku chaala kashtamga untundi."
];

const values = [
  "Neetho gadhipina prathi nimisham naku chaala special ga anipisthundi.",
  "Nuvvu naku chaala important, ninnu eppudoo chaala premaga chusukuntanu.",
  "Neetho unte naku ye kastam aina chaala chinnadiga anipisthundi.",
  "Ninnu eppudoo navvuthoo chudalani undi, ade naku pedda happiness.",
  "Nuvvu naku entha special o cheppadaniki maatalu saripovu.",
  "Neetho matladina tharvathe naa mood chaala refreshing ga maruthundi.",
  "Nuvvu naa life lo undadame naku sabse best thing.",
  "Prathi roju ninnu inka ekuvva preminchalani pistundi.",
  "Nee chirunavvu chusthe naa chaala tensions anni pothayi.",
  "Nee lanti manchi person naa partner ga raavadam naku chaala adhrustam.",
  "Nee thodu thone nenu ye problem inaa easily solve cheyagalanu.",
  "Nee prema naku ivvadam valla nenu prapanchamlo adhrustavanthudini.",
  "Nuvvu naku ichina support mathram nenu eppudoo marchipolenu.",
  "Nee sneham and prema naku naa life ki real dignity techindi.",
  "Neetho chusaaka prapancham chaala andhamga anipisthundi.",
  "Nee kannullo unde prema naku entho garvamga anipisthundi.",
  "Nuvvu naku unna anni relations lo chaala highest priority.",
  "Nee thodu lekunda nenu epanulu cheyagalanu ani anipinchadhu.",
  "Nee preme naku ee prapanchamlo sabse valuable asset.",
  "Nuvvu thodu unte naa life journey chaala smooth ga aypothundi."
];

const reflections = [
  "Neyyante naku pranam, ninnu eh parissithithilo ina vadulukolenu.",
  "Nee thodu unte chaalu, nenu edaina face cheyagalanu.",
  "Nuvvu pakkana unte aa prasanthathaye veru ra.",
  "Nee prema naku prathi roju kotha hopes isthundi.",
  "Nuvvu naku ichina love and care ki nenu eppudoo thank full ga untanu.",
  "Nee navvu chusthe naa gallery and life rendu bright aypothayi.",
  "Naa life ki real meaning nuvve ichavu ra.",
  "Nee gundello naku sthanam ivvadam nenu chesukunna goppa adhrustam.",
  "Prathi roju ninnu adharishtoo kotha ga preminchadaniki try chesthanu.",
  "Neetho undagane prathi nimisham gadipeyaalani pistundi.",
  "Nee prema naku chaala dhairyaniki, manchi energy ki karanam.",
  "Nee navvuthunna moham chusi naa roju ni start cheyadam naku ishtam.",
  "Neyyante naku entho garvam, entho prema ra.",
  "Nee caring nature chusi nenu eppudoo flat aypothanu.",
  "Nuvvu lekunda nenu oka complete manishi ga undalen.",
  "Nee chinnathanaalaki, nee caring ki nenu fidaa aypoyanu.",
  "Nee pakkana undi nee cheyi pattukoni nadavadam naku chaala ishtam.",
  "Nee gundello unde innocence naku entho mudduga untundi.",
  "Nuvvu naa heart beat, ninnu eppudoo baaga chusukuntanu.",
  "Nee thodu unte naku ee prapanchamlo inka denithonu pani ledu."
];

const closings = [
  "Love you so much ra, eppudoo ilage naa pakkana undu.",
  "Nenu ninnu chaala chaala premistunnanu, take care dear.",
  "Love you a lot, nuvvu naa life lo best gift ra.",
  "Always love you ra, missing you a lot right now.",
  "Nuvvu naa true happiness, love you to the core.",
  "Love you forever ra, eppudoo ilage navvuthoo undu.",
  "Nuvvu naku chaala praanam, I love you so much.",
  "Love you always, nuvve naa world.",
  "Always yours ra, love you so much.",
  "Love you endlessly dear, happy ga undu.",
  "I love you beyond words, eppudoo navvuthoo undu darling.",
  "Love you so much ra, Take good care of yourself.",
  "Love you to the moon and back, my dear wife.",
  "Nee prema tho naa life ni fill chesinanduku thanks ra, love you.",
  "Love you deeply ra, you are my everything.",
  "Love you unconditionally ra, stay happy always.",
  "Neyyante naku chaala pranam ra, love you a lot.",
  "Forever yours, love you so much my sweet wife.",
  "Love you endlessly ra, missing your sweet smile.",
  "Love you with all my heart and soul ra."
];

const getRandom = (arr) => arr[Math.floor(Math.random() * arr.length)];

export function generateLoveMessage() {
  const usedHashes = JSON.parse(localStorage.getItem("pwa_used_love_hashes") || "[]");

  let candidate = "";
  let attempts = 0;

  while (attempts < 500) {
    const p1 = getRandom(openings);
    const p2 = getRandom(values);
    const p3 = getRandom(reflections);
    const p4 = getRandom(closings);
    const text = `${p1} ${p2} ${p3} ${p4}`;

    // Simple hash
    const hash = text.split("").reduce((acc, char) => (acc * 31 + char.charCodeAt(0)) | 0, 0).toString();

    if (!usedHashes.includes(hash)) {
      candidate = text;
      usedHashes.push(hash);
      break;
    }
    attempts++;
  }

  if (!candidate) {
    candidate = `${getRandom(openings)} ${getRandom(values)} ${getRandom(reflections)} ${getRandom(closings)}`;
  }

  localStorage.setItem("pwa_used_love_hashes", JSON.stringify(usedHashes));
  localStorage.setItem("pwa_daily_love_message", candidate);

  return candidate;
}
