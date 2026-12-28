/* Symbole für Artikel: sucht zum Namen ein passendes Emoji.
   Jede Zeile: Symbol, dann Stichwörter (klein, ä/ö/ü als a/o/u, Mehrzahl wird erkannt).
   «=» davor heisst: nur als ganzes Wort. Mehrere Wörter werden zusammengeschrieben (gehackte Tomaten: gehacktetomaten).
   «karton» ist ein selbst gezeichneter Getränkekarton, weil es dafür kein Emoji gibt. */
(function(){
  'use strict';
  var LIST=[
    // Obst
    ['🍎','apfel apple apfelmus'],['🍐','birne'],['🍌','banane banana'],['🍊','orange mandarine clementine grapefruit blutorange pomelo =orangen'],
    ['🍋','zitrone citron limone zitronenmelisse'],['🍋‍🟩','limette lime'],['🍇','traube trauben rosine sultanine weinbeere'],['🍓','erdbeere konfiture konfi marmelade gomfi'],
    ['🫐','heidelbeere blaubeere brombeere himbeere johannisbeere cassis beere beeren tiefkuhlbeeren'],['🍒','kirsche'],['🍑','pfirsich aprikose nektarine pflaume zwetschge mirabelle'],
    ['🍈','melone papaya'],['🍉','wassermelone'],['🍍','ananas'],['🥭','mango'],['🥝','kiwi'],['🥑','avocado guacamole'],['🥥','kokosnuss kokosmilch kokosraspel kokosflocken kokosfett kokoswasser kokos'],
    // Gemüse
    ['🍅','tomate cherrytomate tomatenmark tomatenpuree'],['🥫','gehacktetomaten passiertetomaten passata pelati konserve dose tomatensauce sugo polpa'],
    ['🥒','gurke zucchetti zucchini essiggurke cornichon gewurzgurke'],['🥕','ruebli rubli karotte mohre'],['🥔','kartoffel hardopfel herdopfel kartoffelstock gschwellti'],['🍠','susskartoffel batate rande randen rote-bete rotebete'],
    ['🧅','zwiebel schalotte fruhlingszwiebel'],['🧄','knoblauch knobli'],['🫑','peperoni paprika peperoncini'],['🌶️','chili chilli jalapeno sambal sambaloelek sriracha tabasco paprikapulver currypaste harissa'],
    ['🍆','aubergine'],['🥦','broccoli brokkoli blumenkohl romanesco'],['🥬','lauch spinat mangold wirz rosenkohl weisskohl rotkohl rotkraut blaukraut kohl chabis kohlrabi federkohl grunkohl pakchoi pak-choi chinakohl sauerkraut fenchel sellerie stangensellerie krautstiel kimchi'],
    ['🍄','champignon pilz steinpilz shiitake morchel'],['🎃','kurbis'],['🌽','mais polenta maisstarke maiskolben'],['🫛','erbse kefe zuckerschote edamame'],
    ['🫘','bohne kidneybohne linse belugalinse kichererbse sojabohne sojaschnetzel hulsenfruchte'],['🌱','spargel sprosse kresse keimling tofu rauchertofu seidentofu tempeh seitan chiasamen leinsamen samen setzling'],['🫚','ingwer kurkuma'],['🥗','radieschen rettich =gemuse suppengemuse gemusemischung tiefkuhlgemuse'],
    // Salat und Kräuter
    ['🥗','salat rucola nusslisalat eisberg'],['🌿','petersilie peterli basilikum schnittlauch koriander minze dill thymian rosmarin salbei oregano majoran krauter krautermischung lorbeer estragon'],
    // Brot
    ['🍞','brot toast toastbrot ruchbrot zopf knackebrot'],['🥖','baguette parisette ciabatta'],['🫓','fladenbrot pita naan wrap tortilla piadina'],['🥐','gipfel gipfeli croissant'],['🥯','bagel brotchen burgerbrotchen weggli semmel mutschli bun'],['🥨','brezel salzbrezel salzstange'],
    ['🍕','pizza pizzateig'],['🥧','kuchenteig blatterteig wahe quiche'],['🍘','reiswaffel maiswaffel cracker darvida'],['🧇','waffel'],['🥞','pancake pfannkuchen omelette crepe'],
    // Milch, Joghurt, Käse, Ei
    ['karton','hafermilch haferdrink sojamilch sojadrink mandelmilch mandeldrink reismilch reisdrink cashewmilch erbsenmilch dinkeldrink kokosdrink pflanzenmilch oatmilch oatmilk oatdrink oatly barista haferbarista milchersatz sojasahne hafersahne haferrahm sojarahm haferkochcreme kochcreme pflanzlichesahne pflanzlichemilch veganemilch veganersahne veganerrahm veganesahne'],
    ['🥛','milch milk rahm sahne schlagrahm kefir ayran buttermilch molke'],['🥣','joghurt yogurt jogurt yoghurt quark skyr musli muesli cornflakes flocken haferflocken granola porridge cereal griess =kleie suppe bouillon gemusebouillon bruhe misopaste miso'],
    ['🧈','butter margarine'],['🧀','kase mozzarella parmesan feta frischkase gruyere emmentaler raclette fondue ricotta camembert mascarpone halloumi cheddar'],['🥚','=ei =eier ruhrei eiersatz'],
    // Fertiges, Fleisch, Fisch
    ['🍔','burger'],['🌭','wurst wurstchen hotdog cervelat bratwurst salami aufschnitt'],['🍗','nuggets poulet huhn huhnchen hahnchen chicken truten'],['🥩','fleisch hackfleisch hack gehacktes steak rind kalb schwein schnitzel geschnetzeltes'],['🥓','speck schinken bacon'],
    ['🐟','fisch lachs thunfisch forelle sardine sardelle'],['🍤','crevette garnele shrimp'],['🧆','falafel hummus humus'],['🍟','pommes pommesfrites frites'],['🥟','ravioli gyoza dumpling tortellini'],['🍣','sushi nori'],['🌮','taco'],['🥪','sandwich'],
    // Pasta, Reis, Getreide
    ['🍝','spaghetti pasta penne fusilli teigware nudel linguine tagliatelle farfalle rigatoni lasagne gnocchi hornli makkaroni pesto bolognese'],['🍜','ramen udon udonnudeln reisnudeln glasnudeln soba instantnudeln mienudeln'],
    ['🍚','=reis basmatireis basmati jasminreis vollkornreis risottoreis risotto milchreis parboiled wildreis sushireis naturreis langkornreis'],['🌾','couscous bulgur quinoa hirse mehl dinkel weizen buchweizen ebly gerste hafer amaranth paniermehl hefe trockenhefe hefeflocken starke'],
    // Aufstriche, Saucen, Öl, Gewürze
    ['🥜','erdnuss erdnussbutter erdnussmus mandelmus nussmus cashewmus tahini tahin'],['🌰','nuss haselnuss baumnuss walnuss mandel cashew pistazie pekannuss marroni marone kastanie studentenfutter kern pinienkern nussmischung'],['🌻','sonnenblumenkerne sonnenblume sonnenblumenol'],
    ['🍁','ahornsirup'],['🍯','honig agavendicksaft agavensirup dicksaft birnel melasse'],['🍅','ketchup'],['🌭','senf'],['🥣','sauce sosse dip mayonnaise mayo aioli dressing salatsauce'],['🍶','sojasauce sojasosse tamari teriyaki sake essig balsamico weinessig apfelessig'],
    ['🫒','olive olivenol'],['🫙','=ol rapsol kokosol sesamol bratol speiseol frittierol leinol'],['🧂','salz pfeffer gewurz kreuzkummel zimt curry currypulver aromat muskat streuwurze'],['🍬','zucker rohrzucker puderzucker vanillezucker bonbon kaugummi sussigkeit susses gummibarchen'],
    ['🧁','backpulver natron muffin cupcake'],
    // Süsses und Snacks
    ['🍫','schokolade schoggi schoko kakao kakaopulver nutella riegel praline'],['🍪','keks guetzli biscuit cookie platzchen'],['🎂','geburtstagstorte torte'],['🍰','kuchen'],['🍮','pudding creme-dessert flan'],['🍨','=eis glace eiscreme sorbet glacekugel'],
    ['🍿','popcorn'],['🥔','chips'],['🌮','tortillachips nachos'],['🌴','dattel'],['🍇','dorrfruchte trockenfruchte'],
    // Getränke
    ['💧','wasser mineral mineralwasser'],['🧃','saft apfelsaft orangensaft traubensaft smoothie jus multivitamin'],['🥤','limonade cola coca pepsi fanta sprite rivella eistee icetea sirup energydrink redbull sodastream tonic ginger-ale gingerale trinkhalm'],
    ['☕','kaffee kaffeebohnen espresso kaffeekapsel cappuccino nespresso kaffeefilter'],['🍵','tee gruntee krautertee matcha chai teebeutel'],['🍺','bier beer panache'],['🍷','wein rotwein weisswein gluhwein rose'],['🥂','prosecco champagner sekt cava'],['🍸','gin wodka vodka rum whisky likor aperol campari schnaps'],['🧊','eiswurfel'],
    // Haushalt
    ['🧻','wcpapier klopapier toilettenpapier kuchenpapier haushaltspapier haushaltpapier kuchenrolle taschentuch taschentucher kleenex serviette papier'],
    ['🧴','spulmittel abwaschmittel geschirrspulmittel waschmittel weichspuler shampoo duschgel dusch duschmittel conditioner spulung sonnencreme sonnenschutz bodylotion lotion handcreme korperlotion desinfektionsmittel deo gesichtscreme'],
    ['🧽','schwamm putzschwamm putzmittel reiniger abwaschschwamm entkalker putzlappen lappen'],['🧼','seife handseife'],['🧹','besen staubsaugerbeutel staubsauger'],['🗑️','abfallsack abfallsacke kehrichtsack mullsack mullbeutel zuri-sack gebuhrensack bebbisack abfall kompostbeutel'],
    ['📦','alufolie frischhaltefolie folie gefrierbeutel karton schachtel paket'],['🍽️','geschirr teller spulmaschinentabs geschirrspultabs abwaschtabs tabs'],['🧺','wasche waschtabs waschpulver fleckenentferner'],
    ['🪥','zahnburste zahnpasta zahnseide mundspulung zahn'],['🪒','rasierer rasierklinge rasierschaum'],['🧷','binde tampon slipeinlage damenbinde'],['👶','windel feuchttucher babybrei schoppen'],['💊','medikament tablette aspirin dafalgan ibuprofen vitamin algifor schmerzmittel'],['🩹','pflaster verband'],
    ['🔋','batterie akku'],['💡','gluhbirne lampe leuchtmittel'],['🕯️','kerze teelicht'],['🔥','streichholz feuerzeug holzkohle grillkohle anzundhilfe'],['💐','blume blumen strauss tulpe'],['🌹','=rosen'],['🪴','pflanze blumenerde blumentopf erde'],['🎁','geschenk geschenkpapier'],['✉️','briefmarke couvert briefumschlag'],
    ['🐱','katze katzenfutter katzensand'],['🐶','hund hundefutter'],['🧤','handschuh'],['🧦','socke'],['👕','tshirt'],['🖊️','kugelschreiber stift'],['📓','heft notizheft'],['🗞️','zeitung']
  ];
  /* Alles, was man von Hand wählen kann */
  var PICK=('🍎 🍐 🍌 🍊 🍋 🍋‍🟩 🍇 🍓 🫐 🍒 🍑 🍈 🍉 🍍 🥭 🥝 🥑 🥥 🌴 🍅 🥒 🥕 🥔 🍠 🧅 🧄 🫑 🌶️ 🍆 🥦 🥬 🍄 🎃 🌽 🫛 🫘 🌱 🫚 🥗 🌿 🫒 '+
    '🍞 🥖 🫓 🥐 🥯 🥨 🍕 🥧 🍘 🧇 🥞 karton 🥛 🥣 🧈 🧀 🥚 🍔 🌭 🧆 🍟 🥟 🍣 🌮 🌯 🥪 🍲 🍛 🥩 🍗 🥓 🐟 🍤 🍝 🍜 🍚 🌾 '+
    '🥜 🌰 🌻 🍁 🍯 🫙 🥫 🧂 🍶 🍬 🍭 🧁 🍫 🍪 🎂 🍰 🍮 🍨 🍿 💧 🧃 🥤 ☕ 🍵 🍺 🍷 🥂 🍸 🧊 '+
    '🧻 🧴 🧽 🧼 🧹 🧺 🗑️ 📦 🍽️ 🪥 🪒 🧷 👶 💊 🩹 🔋 💡 🕯️ 🔥 💐 🌹 🪴 🎁 🎈 ✉️ 🐱 🐶 🐾 🧤 🧦 👕 🖊️ 📓 🗞️ 🔧 ❤️ ⭐').split(' ');
  /* Neuere Emojis kennt nicht jedes Handy. Fehlt eines, kommt der Ersatz. */
  var NEW={'🫛':'🌱','🫚':'🌿','🫘':'🥫','🫙':'🥫','🍋‍🟩':'🍋','🫐':'🍇','🫑':'🌶️','🫓':'🌮','🫒':'🌿','🪥':'🧴','🪒':'🧴','🪴':'🌱'},seen={};
  /* Das Handy zeichnet Fehlendes als graues Kästchen oder als mehrere Zeichen. Farbe und Breite verraten es. */
  function drawn(e){
    if(has(seen,e))return seen[e];
    var ok=true;
    try{
      var c=document.createElement('canvas'),x=c.getContext('2d',{willReadFrequently:true}),d,i;c.width=c.height=24;
      x.font='16px system-ui,sans-serif';x.textBaseline='top';x.fillText(e,0,2);
      ok=x.measureText(e).width<=x.measureText('🍎').width*1.3;
      if(ok){d=x.getImageData(0,0,24,24).data;ok=false;for(i=0;i<d.length;i+=4)if(d[i+3]>99&&Math.max(d[i],d[i+1],d[i+2])-Math.min(d[i],d[i+1],d[i+2])>15){ok=true;break}}
    }catch(_){ok=true}
    return seen[e]=ok;
  }
  function has(o,k){return Object.prototype.hasOwnProperty.call(o,k)}
  function show(e){return has(NEW,e)&&!drawn(e)?NEW[e]:e}

  function fold(t){return String(t).toLowerCase().replace(/ß/g,'ss').normalize('NFD').replace(/[\u0300-\u036f]/g,'')}
  function stem(w){return w.length>4?w.replace(/(en|er|es|e|n|s)$/,''):w}
  var KEYS=[],EXACT={};
  LIST.forEach(function(l){l[1].split(' ').forEach(function(k){
    var only=k[0]==='=';if(only)k=k.slice(1);k=k.replace(/-/g,'');
    var s=stem(k);if(!has(EXACT,s))EXACT[s]=l[0];if(!has(EXACT,k))EXACT[k]=l[0];
    if(!only)KEYS.push({s:s,k:k,n:k.length,e:l[0]});
  })});
  function exact(w){return has(EXACT,w)?EXACT[w]:has(EXACT,stem(w))?EXACT[stem(w)]:''}
  /* Höchstens ein Tippfehler (falsch, fehlend, zu viel oder zwei vertauscht) */
  function near(a,b){
    if(a[0]!==b[0]||Math.abs(a.length-b.length)>1)return false;
    var i=0,x=a.length-1,y=b.length-1;
    while(i<=x&&i<=y&&a[i]===b[i])i++;
    while(x>=i&&y>=i&&a[x]===b[y]){x--;y--}
    return x-i<1&&y-i<1||(x-i===1&&y-i===1&&a[i]===b[y]&&a[x]===b[i]);
  }
  var memo={},size=0;
  function find(text){
    var w=fold(text).split(/[^a-z0-9]+/).filter(function(x){return x&&!/^\d/.test(x)}),i,e,best=null;
    /* zwei Wörter zusammen: «Oat Milch», «Gehackte Tomaten», «WC-Papier» */
    for(i=0;i+1<w.length;i++)if(e=exact(w[i]+w[i+1]))return e;
    for(i=0;i<w.length;i++)if(e=exact(w[i]))return e;
    /* Im Deutschen zählt das Ende: Apfelsaft ist ein Saft. Der Anfang hilft nur, wenn sonst nichts passt. */
    [1,0].forEach(function(end){
      if(best)return;
      w.forEach(function(x){
        var s=stem(x);
        KEYS.forEach(function(k){
          if(k.n<(end?3:5))return;
          if((end?s.endsWith(k.s)||x.endsWith(k.k):s.startsWith(k.s))&&(!best||k.n>best.n))best=k;
        });
      });
    });
    if(!best)w.forEach(function(x){var s=stem(x);if(!best&&s.length>=5)best=KEYS.filter(function(k){return k.s.length>=5&&near(s,k.s)})[0]||null});
    return best?best.e:'';
  }
  window.ZH_ICONS={
    pick:PICK,show:show,
    /* Passendes Symbol oder '' */
    guess:function(text){
      var k=String(text||'');
      if(!has(memo,k)){if(size++>2000){memo={};size=1}memo[k]=find(k)}
      return memo[k];
    }
  };
})();
