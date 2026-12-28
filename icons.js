/* Symbole für Artikel: sucht zum Namen eine passende Zeichnung aus einfachen Umrisslinien.
   Jede Zeile: Schlüssel der Zeichnung in DRAW (ein Emoji oder ein Name), dann Stichwörter (klein, ä/ö/ü als a/o/u, Mehrzahl wird erkannt).
   «=» davor heisst: nur als ganzes Wort. Mehrere Wörter werden zusammengeschrieben (gehackte Tomaten: gehacktetomaten).
   Die Zeichnungen stammen aus Lucide, Tabler Icons und Huge Icons (siehe icons/LIZENZEN.txt), der Rest ist selbst gezeichnet. */
(function(){
  'use strict';
  var LIST=[
    // Obst
    ['🍎','apfel apple apfelmus'],['🍐','birne'],['🍌','banane banana'],['🍊','orange mandarine clementine grapefruit blutorange pomelo =orangen'],
    ['🍋','zitrone citron limone zitronenmelisse'],['🍋‍🟩','limette lime'],['🍇','traube trauben rosine sultanine weinbeere'],['🍓','erdbeere'],
    ['🫐','heidelbeere blaubeere brombeere johannisbeere cassis beere beeren tiefkuhlbeeren'],['🍒','kirsche'],['🍑','pfirsich aprikose nektarine'],
    ['🍈','melone papaya'],['🍉','wassermelone'],['🍍','ananas'],['🥭','mango'],['🥝','kiwi'],['🥑','avocado guacamole'],['🥥','kokosnuss kokosmilch kokosraspel kokosflocken kokosfett kokoswasser kokos'],
    // Gemüse
    ['🍅','tomate cherrytomate tomatenmark tomatenpuree'],['🥫','gehacktetomaten passiertetomaten passata pelati konserve dose tomatensauce sugo polpa'],
    ['🥒','gurke zucchetti zucchini essiggurke cornichon gewurzgurke'],['🥕','ruebli rubli karotte mohre'],['🥔','kartoffel hardopfel herdopfel kartoffelstock gschwellti'],['🍠','susskartoffel batate'],
    ['🧅','zwiebel schalotte fruhlingszwiebel'],['🧄','knoblauch knobli'],['🫑','peperoni paprika peperoncini'],['🌶️','chili chilli jalapeno sambal sambaloelek paprikapulver currypaste harissa'],
    ['🍆','aubergine'],['🥦','broccoli brokkoli blumenkohl romanesco'],['🥬','lauch spinat mangold wirz rosenkohl weisskohl rotkohl rotkraut blaukraut kohl chabis kohlrabi federkohl grunkohl pakchoi pak-choi chinakohl sauerkraut fenchel sellerie stangensellerie krautstiel kimchi'],
    ['🍄','champignon pilz steinpilz shiitake morchel'],['🎃','kurbis'],['🌽','mais polenta maisstarke maiskolben'],['🫛','erbse kefe zuckerschote edamame'],
    ['🫘','bohne kidneybohne linse belugalinse kichererbse sojabohne sojaschnetzel hulsenfruchte'],['🌱','sprosse kresse keimling setzling'],['🫚','ingwer kurkuma'],['🥗','=gemuse suppengemuse gemusemischung tiefkuhlgemuse'],
    // Salat und Kräuter
    ['🥗','salat rucola nusslisalat eisberg'],['🌿','petersilie peterli basilikum schnittlauch koriander minze dill thymian rosmarin salbei oregano majoran krauter krautermischung lorbeer estragon'],
    // Brot
    ['🍞','brot toast toastbrot ruchbrot zopf knackebrot'],['🥖','baguette parisette ciabatta'],['🫓','fladenbrot pita naan wrap tortilla piadina'],['🥐','gipfel gipfeli croissant'],['🥯','bagel brotchen burgerbrotchen weggli semmel mutschli bun'],['🥨','brezel salzbrezel salzstange'],
    ['🍕','pizza pizzateig'],['🥧','kuchenteig blatterteig wahe quiche'],['🍘','reiswaffel maiswaffel cracker darvida'],['🧇','waffel'],['🥞','pancake pfannkuchen omelette crepe'],
    // Milch, Joghurt, Käse, Ei
    ['karton','hafermilch haferdrink sojamilch sojadrink mandelmilch mandeldrink reismilch reisdrink cashewmilch erbsenmilch dinkeldrink kokosdrink pflanzenmilch oatmilch oatmilk oatdrink oatly barista haferbarista milchersatz sojasahne hafersahne haferrahm sojarahm haferkochcreme kochcreme pflanzlichesahne pflanzlichemilch veganemilch veganersahne veganerrahm veganesahne'],
    ['🥛','milch milk rahm sahne schlagrahm kefir ayran buttermilch molke'],['🥣','musli muesli cornflakes flocken haferflocken granola porridge cereal griess =kleie'],
    ['🧈','butter margarine'],['🧀','kase mozzarella parmesan feta frischkase gruyere emmentaler raclette fondue ricotta camembert mascarpone halloumi cheddar'],['🥚','=ei =eier ruhrei eiersatz'],
    // Fertiges, Fleisch, Fisch
    ['🍔','burger'],['🌭','wurst wurstchen hotdog cervelat bratwurst salami aufschnitt'],['🍗','nuggets poulet huhn huhnchen hahnchen chicken truten'],['🥩','fleisch hackfleisch hack gehacktes steak rind kalb schwein schnitzel geschnetzeltes'],['🥓','speck schinken bacon'],
    ['🐟','fisch lachs thunfisch forelle sardine sardelle'],['🍤','crevette garnele shrimp'],['🧆','falafel'],['🍟','pommes pommesfrites frites'],['🥟','ravioli gyoza dumpling tortellini'],['🍣','sushi nori'],['🌮','taco'],['🥪','sandwich'],
    // Pasta, Reis, Getreide
    ['🍝','spaghetti pasta penne fusilli teigware nudel linguine tagliatelle farfalle rigatoni lasagne gnocchi hornli makkaroni pesto bolognese'],['🍜','ramen udon udonnudeln reisnudeln glasnudeln soba instantnudeln mienudeln'],
    ['🍚','=reis basmatireis basmati jasminreis vollkornreis risottoreis risotto milchreis parboiled wildreis sushireis naturreis langkornreis'],['🌾','couscous bulgur quinoa hirse mehl dinkel weizen buchweizen ebly gerste hafer amaranth paniermehl hefe trockenhefe hefeflocken starke'],
    // Aufstriche, Saucen, Öl, Gewürze
    ['🥜','erdnuss erdnussbutter erdnussmus mandelmus nussmus cashewmus tahini tahin'],['🌰','nuss haselnuss baumnuss walnuss mandel cashew pistazie pekannuss marroni marone kastanie studentenfutter kern pinienkern nussmischung'],['🌻','sonnenblume'],
    ['🍁','ahornsirup'],['🍯','honig agavendicksaft agavensirup dicksaft birnel melasse'],['🍶','tamari teriyaki sake essig balsamico weinessig apfelessig'],
    ['🫒','olive'],['🧂','salz pfeffer gewurz kreuzkummel zimt curry currypulver aromat muskat streuwurze'],['🍬','bonbon kaugummi sussigkeit susses gummibarchen'],
    ['🧁','backpulver natron muffin cupcake'],
    // Süsses und Snacks
    ['🍫','schokolade schoggi schoko kakao kakaopulver nutella riegel praline'],['🍪','keks guetzli biscuit cookie platzchen'],['🎂','geburtstagstorte torte'],['🍰','kuchen'],['🍮','pudding creme-dessert flan'],['🍨','=eis glace eiscreme sorbet glacekugel'],
    ['🍿','popcorn'],['🌴','dattel'],['🍇','dorrfruchte trockenfruchte'],
    // Getränke
    ['💧','wasser mineral mineralwasser'],['🧃','saft apfelsaft orangensaft traubensaft smoothie jus multivitamin'],['🥤','limonade cola coca pepsi fanta sprite rivella eistee icetea sirup energydrink redbull sodastream tonic ginger-ale gingerale trinkhalm'],
    ['☕','kaffee kaffeebohnen espresso kaffeekapsel cappuccino nespresso kaffeefilter'],['🍵','tee gruntee krautertee matcha chai teebeutel'],['🍺','bier beer panache'],['🍷','wein rotwein weisswein gluhwein rose'],['🥂','prosecco champagner sekt cava'],['🍸','gin wodka vodka rum whisky likor aperol campari schnaps'],['🧊','eiswurfel'],
    // Haushalt
    ['🧻','wcpapier klopapier toilettenpapier kuchenpapier haushaltspapier haushaltpapier kuchenrolle papier'],
    ['🧴','spulmittel abwaschmittel geschirrspulmittel shampoo duschgel dusch duschmittel conditioner spulung sonnencreme sonnenschutz bodylotion lotion handcreme korperlotion deo gesichtscreme'],
    ['🧽','schwamm putzschwamm abwaschschwamm putzlappen lappen'],['🧼','seife handseife'],['🧹','besen staubsaugerbeutel staubsauger'],['🗑️','abfallsack abfallsacke kehrichtsack mullsack mullbeutel zuri-sack gebuhrensack bebbisack abfall kompostbeutel'],
    ['📦','karton schachtel paket'],['🍽️','geschirr teller spulmaschinentabs geschirrspultabs abwaschtabs tabs'],['🧺','wasche waschtabs waschpulver'],
    ['🪥','zahnburste zahnpasta zahnseide mundspulung zahn'],['🪒','rasierer rasierklinge rasierschaum'],['🧷','binde tampon slipeinlage damenbinde'],['👶','windel babybrei schoppen'],['💊','medikament tablette aspirin dafalgan ibuprofen vitamin algifor schmerzmittel'],['🩹','pflaster verband'],
    ['🔋','batterie akku'],['💡','gluhbirne lampe leuchtmittel'],['🕯️','kerze teelicht'],['🔥','streichholz feuerzeug holzkohle grillkohle anzundhilfe'],['💐','blume blumen strauss tulpe'],['🌹','=rosen'],['🪴','pflanze blumenerde blumentopf erde'],['🎁','geschenk geschenkpapier'],['✉️','briefmarke couvert briefumschlag'],
    ['🐱','katze katzenfutter katzensand'],['🐶','hund hundefutter'],['🧤','handschuh'],['🧦','socke'],['👕','tshirt'],['🖊️','kugelschreiber stift'],['📓','heft notizheft'],['🗞️','zeitung'],
    ['himbeere','himbeere'],['feige','feige'],
    ['pflaume','pflaume zwetschge mirabelle'],
    ['🫙','konfiture konfi marmelade gomfi'],
    ['rande','rande randen rote-bete rotebete radieschen rettich'],
    ['spargel','spargel'],
    ['tofu','tofu rauchertofu seidentofu tempeh seitan'],
    ['samen','chiasamen leinsamen samen sonnenblumenkerne'],
    ['joghurt','joghurt yogurt jogurt yoghurt quark skyr'],
    ['🍲','suppe bouillon gemusebouillon bruhe misopaste miso'],
    ['🥣','hummus humus'],
    ['ol','=ol olivenol sonnenblumenol rapsol kokosol sesamol bratol speiseol frittierol leinol'],
    ['sauce','ketchup senf sauce sosse dip mayonnaise mayo aioli dressing salatsauce sriracha tabasco sojasauce sojasosse'],
    ['zucker','zucker rohrzucker puderzucker vanillezucker'],
    ['chips','chips'],
    ['chips','tortillachips nachos'],
    ['tuch','taschentuch taschentucher kleenex serviette feuchttucher'],
    ['spray','putzmittel reiniger entkalker desinfektionsmittel fleckenentferner'],
    ['waschmittel','waschmittel weichspuler'],
    ['folie','backpapier alufolie frischhaltefolie folie gefrierbeutel']
  ];
  /* Umrisse auf 24 x 24, in der Reihenfolge der Auswahl. Farbe und Strichstärke kommen aus dem CSS (.ico svg). */
  var DRAW={
    "🍎":'<path d="M12 6.528V3a1 1 0 0 1 1-1"/><path d="M18.237 21A15 15 0 0 0 22 11a6 6 0 0 0-10-4.472A6 6 0 0 0 2 11a15.1 15.1 0 0 0 3.763 10a3 3 0 0 0 3.648.648a5.5 5.5 0 0 1 5.178 0A3 3 0 0 0 18.237 21"/>',
    "🍐":'<path d="M22 7a4.95 4.95 0 0 0-8.6-3.4c-1.5 1.6-1.6 1.8-5 2.6a8 8 0 1 0 9.4 9.5c.7-3.4 1-3.6 2.6-5c1-1 1.6-2.3 1.6-3.7m-3-2l3-3"/>',
    "🍌":'<path d="M4 13c3.5-2 8-2 10 2a5.5 5.5 0 0 1 8 5"/><path d="M5.15 17.89c5.52-1.52 8.65-6.89 7-12C11.55 4 11.5 2 13 2c3.22 0 5 5.5 5 8c0 6.5-4.2 12-10.49 12C5.11 22 2 22 2 20c0-1.5 1.14-1.55 3.15-2.11"/>',
    "🍊":'<path d="M21.66 17.67a1.08 1.08 0 0 1-.04 1.6A12 12 0 0 1 4.73 2.38a1.1 1.1 0 0 1 1.61-.04z"/><path d="M19.65 15.66A8 8 0 0 1 8.35 4.34M14 10l-5.5 5.5"/><path d="M14 17.85V10H6.15"/>',
    "🍋":'<path d="M17.6 2.4c-.5.2-1.3.6-1.8.6H12a9 9 0 0 0-9 9v3.8c0 .6-.4 1.3-.6 1.8a2.95 2.95 0 0 0 4 4c.5-.2 1.3-.6 1.8-.6H12a9 9 0 0 0 9-9V8.2c0-.6.4-1.3.6-1.8a2.95 2.95 0 0 0-4-4"/><path d="M7 12c0-2.8 2.2-5 5-5"/>',
    "🍋‍🟩":'<path d="M17.536 3.393c3.905 3.906 3.905 10.237 0 14.143c-3.906 3.905-10.237 3.905-14.143 0z"/><path d="M5.868 15.06a6.5 6.5 0 0 0 9.193-9.192m-4.597 4.596l4.597 4.597m-4.597-4.597v6.364m0-6.364h6.364"/>',
    "🍇":'<path d="M22 5V2l-5.89 5.89"/><circle cx="16.6" cy="15.89" r="3"/><circle cx="8.11" cy="7.4" r="3"/><circle cx="12.35" cy="11.65" r="3"/><circle cx="13.91" cy="5.85" r="3"/><circle cx="18.15" cy="10.09" r="3"/><circle cx="6.56" cy="13.2" r="3"/><circle cx="10.8" cy="17.44" r="3"/><circle cx="5" cy="19" r="3"/>',
    "🍓":'<path d="m17 7l3.5-3.5M17 2v5h5M2.1 17.1a4 4 0 0 0 4.8 4.8l9-2.1a6.32 6.32 0 0 0 2.9-10.9L15 5.2A6.5 6.5 0 0 0 4.1 8.3Zm6.4-7.6h.01m3.99-1h.01m-5.01 5h.01m3.99-1h.01m3.99-1h.01m-9.01 6h.01m3.99-1h.01m3.99-1h.01"/>',
    "🫐":'<circle cx="12" cy="7.5" r="4.5"/><circle cx="7" cy="16.2" r="4.5"/><circle cx="17" cy="16.2" r="4.5"/><path d="M10.6 6.600l1.400 1.400 1.400-1.400M5.600 15.300l1.400 1.400 1.400-1.400M15.600 15.300l1.400 1.400 1.400-1.400"/>',
    "himbeere":'<circle cx="7.5" cy="10.5" r="2.3"/><circle cx="12" cy="10.5" r="2.3"/><circle cx="16.5" cy="10.5" r="2.3"/><circle cx="9.7" cy="14.6" r="2.3"/><circle cx="14.3" cy="14.6" r="2.3"/><circle cx="12" cy="18.7" r="2.3"/><path d="M12 8.200V3M12 6.500C10 6.500 8.500 5.500 8 4M12 6.500c2 0 3.500-1 4-2.500"/>',
    "🍒":'<path d="M2 17a5 5 0 0 0 10 0c0-2.76-2.5-5-5-3c-2.5-2-5 .24-5 3m10 0a5 5 0 0 0 10 0c0-2.76-2.5-5-5-3c-2.5-2-5 .24-5 3"/><path d="M7 14c3.22-2.91 4.29-8.75 5-12c1.66 2.38 4.94 9 5 12"/><path d="M22 9c-4.29 0-7.14-2.33-10-7c5.71 0 10 4.67 10 7"/>',
    "🍑":'<path d="M12 8c-2-2.500-8-2-8 4.500C4 17.500 8 21 12 21s8-3.500 8-8.500C20 6 14 5.500 12 8zM12 8c-1.500 3-1.500 6 0 8.500M12 8c0-3 2-5 5-5 0 2.500-2 5-5 5z"/>',
    "pflaume":'<path d="M12 7c5 0 7.500 3.500 7.500 7s-3 7.500-7.500 7.500S4.500 17.500 4.500 14 7 7 12 7zM12 7c-2.500 3-2.500 7.500 0 10.500M12 7c0-2 .7-3.500 2-4.500"/>',
    "feige":'<path d="M12 3c0 4.500 7 6.500 7 12 0 4-3 6-7 6s-7-2-7-6c0-5.500 7-7.500 7-12zM12 11v6M8.700 13.500l.5 3M15.300 13.500l-.5 3"/>',
    "🍈":'<path d="M20 10c0 5.523-4.477 10-10 10a9.97 9.97 0 0 1-6.984-2.842l4.343-4.153a4 4 0 0 0 5.76-5.51l4.342-4.153A9.96 9.96 0 0 1 20 10"/>',
    "🍉":'<path d="M21.7 17.7a1.08 1.08 0 0 1-.08 1.57A12 12 0 0 1 4.73 2.38a1.1 1.1 0 0 1 1.61-.04Z"/><path d="M19.7 15.7A8 8 0 0 1 8.35 4.34M10 11h.01M13 14h.01"/>',
    "🍍":'<path d="M12 9c4 0 6 3 6 6.500S15.500 22 12 22s-6-3-6-6.500S8 9 12 9zM12 9c0-3-2-5-4.500-6 1.800-.3 3.300.3 4.500 2 1.200-1.700 2.700-2.300 4.500-2C14 4 12 6 12 9M7.500 11.500l8.500 8.500M16.500 11.500L8 20"/>',
    "🥭":'<path d="M18.500 6c3.500 5.500-.5 15-9 15-5 0-7-4-6-8 1.500-6 9-10 15-7zM18.500 6l1.500-3M8 16.500c-1-2 0-4.500 2-6"/>',
    "🥝":'<circle cx="12" cy="12" r="10"/><path d="M12 6v1m3 2l1-1m1 4h1m-3 3l1 1m-4 1v1m-4-2l1-1m-3-3h1m1-4l1 1"/>',
    "🥑":'<path d="M13.465 3.464a5 5 0 0 1 7.07 0a5 5 0 0 1 0 7.072c-1.204 1.203-2.38 2.89-2.614 4.577A8 8 0 1 1 8.886 6.08c1.687-.235 3.375-1.41 4.579-2.615"/><circle cx="10" cy="14" r="3"/>',
    "🥥":'<ellipse cx="12" cy="9" rx="10" ry="7"/><path d="M2 9v3a10 10 0 0 0 20 0V9"/><ellipse cx="12" cy="9" rx="6" ry="3"/><path d="m14 8l6-6h2"/>',
    "🌴":'<path d="M13 8c0-2.76-2.46-5-5.5-5S2 5.24 2 8h2l1-1l1 1h4m3-.86A5.82 5.82 0 0 1 16.5 6c3.04 0 5.5 2.24 5.5 5h-3l-1-1l-1 1h-3"/><path d="M5.89 9.71c-2.15 2.15-2.3 5.47-.35 7.43l4.24-4.25l.7-.7l.71-.71l2.12-2.12c-1.95-1.96-5.27-1.8-7.42.35"/><path d="M11 15.5c.5 2.5-.17 4.5-1 6.5h4c2-5.5-.5-12-1-14"/>',
    "🍅":'<path d="M12 8c-5-2.500-9 1-9 5.500C3 18 7 21 12 21s9-3 9-7.500C21 9 17 5.500 12 8zM12 8V4M12 8L8.500 5.800M12 8l3.500-2.200M12 8l-2.500 2.700M12 8l2.500 2.700"/>',
    "🥒":'<g transform="rotate(45 12 12)"><rect x="8" y="1" width="8" height="22" rx="4"/><path d="M12 6v1.500M12 11.200v1.500M12 16.500V18"/></g>',
    "🥕":'<path d="M15 16a1 1 0 0 0-7-7q-4 4-5.987 12.385a.5.5 0 0 0 .602.602Q11 20 15 16l-3-3"/><path d="M15 9q4 4 7 0q-3-4-7 0q4-4 0-7q-4 3 0 7m-7 6l-2.58-2.58"/>',
    "🥔":'<path d="M6 8c3-5 10-5 13 0 3 5 1 12-5 12S3 15 6 8zM9.500 10h.01M14.500 9h.01M15.500 14h.01M10.500 15h.01"/>',
    "🍠":'<path d="M3 20C1.500 13 9 4.500 21 3c1 8-7 18.500-18 17zM9 12l1.500 1M13.500 8.500L15 10M12 15.500l1.200.8"/>',
    "rande":'<path d="M12 9c4 0 7 2 7 5.500S15 20 12 20s-7-2-7-5.500S8 9 12 9zM12 20v2.500M12 9V3M12 8C9 8 8 5.500 8 3.500M12 8c3 0 4-2.500 4-4.500"/>',
    "🧅":'<circle cx="12" cy="12" r="2"/><circle cx="12" cy="12" r="6"/><path d="M2.8 8.1a10 10 0 1 0 5.3-5.3C5 4 3 2 3 2L2 3s2 2 .8 5.1M18 20v2m3-1l-1.9-1.9M22 18h-2"/>',
    "🧄":'<path d="M15 4a2 2 0 0 0-2-2h-2a2 2 0 0 0-2 2v1c0 1-.5 2-1.4 2.5L5.1 9.1A7 7 0 0 0 9 22h6a7 7 0 0 0 3.8-12.8l-2.5-1.6A3.32 3.32 0 0 1 15 5Z"/><path d="M9 5c0 4-2 4-2 9c0 4.4 2.2 8 5 8s5-3.6 5-8c0-5-2-5-2-9"/>',
    "🫑":'<path d="M12 7c-2-2-8-1.500-8 4 0 5 2.500 10 5 10 1.500 0 1.500-1 3-1s1.500 1 3 1c2.500 0 5-5 5-10 0-5.500-6-6-8-4zM12 7c0-2 .5-3.500 2.500-4M9.500 10.500c-.7 2-.5 4 .3 6M14.500 10.500c.7 2 .5 4-.3 6"/>',
    "🌶️":'<path d="M18 7V4a2 2 0 0 0-4 0m0 6s2 0 4 2c2-2 4-2 4-2"/><path d="M22 10c0 6.6-5.4 12-12 12c-4.4 0-8-2.7-8-6v-.4C3.3 17.1 5 18 7 18c3.9 0 7-3.6 7-8c0-1.7 1.3-3 3-3h2c1.7 0 3 1.3 3 3"/>',
    "🍆":'<path d="M13.500 7c-3 .5-3.500 4-7.500 5.500-4.500 2-4 7.500 0 8.500 5 1 10.500-1 12-6 .7-2.500.3-4.500-.8-6M13 6.500c.5 3 3 4.500 6 4-.2-3-2.500-5-6-4zM17 7.500c.3-2 1.500-3.500 3.500-4.500"/>',
    "🥦":'<path d="M10 13a3 3 0 0 1-2.121-5.121"/><path d="M15.606 14.204c-3.5 1.5-5.899 4.503-8.899 7.503A1 1 0 0 1 6 22c-2 0-4-2-4-4a1 1 0 0 1 .293-.707c1.911-1.911 3.823-3.578 5.347-5.441"/><path d="M16.573 14.737A4 4 0 0 1 14 11"/><path d="M7.14 10.907a4 4 0 1 1 2.756-7.43A4 4 0 0 1 16.7 4.48a2 2 0 0 1 2.82 2.82a4 4 0 0 1 1.002 6.805a4 4 0 1 1-7.51 1.59"/>',
    "🥬":'<path d="M2 22c1.25-.987 2.27-1.975 3.9-2.2a5.56 5.56 0 0 1 3.8 1.5a4 4 0 0 0 6.187-2.353a3.5 3.5 0 0 0 3.69-5.116A3.5 3.5 0 0 0 20.95 8A3.5 3.5 0 1 0 16 3.05a3.5 3.5 0 0 0-5.831 1.373a3.5 3.5 0 0 0-5.116 3.69a4 4 0 0 0-2.348 6.155C3.499 15.42 4.409 16.712 4.2 18.1C3.926 19.743 3.014 20.732 2 22m0 0L17 7"/>',
    "🍄":'<path d="M20 11.1C20 6.626 16.418 3 12 3s-8 3.626-8 8.1a.9.9 0 0 0 .9.9h14.2a.9.9 0 0 0 .9-.9M10 12v7a2 2 0 1 0 4 0v-7"/>',
    "🎃":'<path d="M12 7c-5-2.500-9.500 1-9.500 6.500S7 22 12 20.500c5 1.500 9.500-1.500 9.500-7S17 4.500 12 7zM12 7c-3 2.500-3 11 0 13.500M12 7c3 2.500 3 11 0 13.500M12 7c0-2 .5-3.500 2.500-4.500"/>',
    "🌽":'<path d="M3.885 20.132c2.103 2.078 5.978 1.618 8.655-1.026c3.059-3.021 4.642-3.927 5.753-4.547c.224-.125.28-.436.098-.616c-3.609-3.565-9.633-.897-10.284 3.807m-4.222 2.382L2.5 21.5m1.385-1.368c-2.103-2.077-1.638-5.904 1.039-8.548c.847-.628 2.472-2.407 2.734-4.81c.026-.243.335-.366.51-.193a6.53 6.53 0 0 1 1.955 4.666"/><path d="M17.592 13c2.35-3.624 4.94-8.276 3.487-9.954c-1.73-2-7.07 1.892-11.079 5.29"/>',
    "🫛":'<path d="M2.500 7C2 15.500 10 21.500 21.500 19.500 21 10 12 4 2.500 7zM21.500 19.500"/><circle cx="7.7" cy="10.5" r="1.7"/><circle cx="12" cy="12.7" r="1.7"/><circle cx="16" cy="15.7" r="1.7"/>',
    "🫘":'<path d="M10.165 6.598C9.954 7.478 9.64 8.36 9 9s-1.521.954-2.402 1.165A6 6 0 0 0 8 22c7.732 0 14-6.268 14-14a6 6 0 0 0-11.835-1.402"/><path d="M5.341 10.62a4 4 0 1 0 5.279-5.28"/>',
    "spargel":'<path d="M9 22V8c0-3 1.500-5 3-6 1.500 1 3 3 3 6v14zM9 11.500L12 9l3 2.500M9 17l3-2.500 3 2.500"/>',
    "🌱":'<path d="M14 9.536V7a4 4 0 0 1 4-4h1.5a.5.5 0 0 1 .5.5V5a4 4 0 0 1-4 4a4 4 0 0 0-4 4c0 2 1 3 1 5a5 5 0 0 1-1 3M4 9a5 5 0 0 1 8 4a5 5 0 0 1-8-4m1 12h14"/>',
    "tofu":'<path d="M3 9l9-4 9 4-9 4zM3 9v6l9 4 9-4V9M12 13v6"/>',
    "samen":'<path d="M7 3c3 3 3 6 0 7.500C4 9 4 6 7 3zM17 3c3 3 3 6 0 7.500C14 9 14 6 17 3zM12 12c3 3 3 6.500 0 8.500-3-2-3-5.500 0-8.500z"/>',
    "🫚":'<path d="M3.500 14c0-3 3.500-2.500 4.500-5S7.500 3.500 10.500 3.500 14 6.500 14 8.500s5-1 6.500 1.500-2.500 3.500-4 4.500 1 5.500-2 6-2.500-3.500-4.500-3.500-6.500.5-6.500-3zM10 10.500c1 .7 2 .7 3 0M8 13.500l1.500.5"/>',
    "🥗":'<path d="M19.496 12a2.5 2.5 0 0 0 .399-2.214A2 2 0 0 0 20.32 6.5A2 2 0 0 0 19 3a2 2 0 0 0-1.5.68a2 2 0 0 0-3.287.424a2.5 2.5 0 0 0-3.189 2.06A3 3 0 0 0 12 12l4-4M4 12a1 1 0 0 0-.99 1.133A9 9 0 0 0 12 21a9 9 0 0 0 8.99-7.867A1 1 0 0 0 20 12zm3 9h10"/><path d="M9.85 6.907A3.5 3.5 0 0 0 5.05 12"/>',
    "🌿":'<path d="M11 20a10 10 0 0 0 10-10a25.9 25.9 0 0 0-1.04-7.281a1 1 0 0 0-1.755-.325C15.833 5.5 13 5.5 9.8 6.1A7 7 0 0 0 11 20"/><path d="M2 21a5 5 0 0 1 2.911-4.544C7.613 15.212 8.351 15.24 11 13"/>',
    "🫒":'<path d="m10 10l4-3m-4 0l4 3"/><ellipse cx="12" cy="12" rx="9" ry="10"/><path d="m2 22l5-5M18.69 5.31L22 2"/>',
    "🍞":'<path d="M18 4a3 3 0 0 1 2 5.235V18a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V9.236a3 3 0 0 1 1.824-5.231H18z"/>',
    "🥖":'<path d="m5.628 11.283l5.644-5.637c2.665-2.663 5.924-3.747 8.663-1.205l.188.181a2.987 2.987 0 0 1 0 4.228L8.836 20.124a3 3 0 0 1-4.089.135l-.143-.135C1.876 17.4 2.9 14.007 5.628 11.283M9.5 7.5L11 11m-4.5-.5L8 14m4.5-9.5L14 8"/>',
    "🫓":'<circle cx="12" cy="12" r="9"/><path d="M8.500 8.500h.01M14 7.500h.01M11 12.500h.01M16 12h.01M8 15.500h.01M14 16.500h.01"/>',
    "🥐":'<path d="M10.2 18H4.774a1.5 1.5 0 0 1-1.352-.97a11 11 0 0 1 .132-6.487M18 10.2V4.774a1.5 1.5 0 0 0-.97-1.352a11 11 0 0 0-6.486.132"/><path d="M18 5a4 3 0 0 1 4 3a2 2 0 0 1-2 2a10 10 0 0 0-5.139 1.42M5 18a3 4 0 0 0 3 4a2 2 0 0 0 2-2a10 10 0 0 1 1.42-5.14"/><path d="M8.709 2.554a10 10 0 0 0-6.155 6.155a1.5 1.5 0 0 0 .676 1.626l9.807 5.42a2 2 0 0 0 2.718-2.718l-5.42-9.807a1.5 1.5 0 0 0-1.626-.676"/>',
    "🥯":'<path d="M3 14c0-5 4-8 9-8s9 3 9 8c0 3-2 4-4 4H7c-2 0-4-1-4-4zM8 9.500l1.500 3M12 8.700v3.300M16 9.500l-1.500 3"/>',
    "🥨":'<path d="m20 19l-6.5-6.5A4.9 4.9 0 0 1 12 9a5 5 0 0 1 10 0A10 10 0 0 1 2 9a5 5 0 1 1 10 0c0 1.4-.6 2.6-1.5 3.5L4 19"/>',
    "🍕":'<path d="m12 14l-1 1m2.75 3.25l-1.25 1.42m5.275-14.016a15.68 15.68 0 0 0-12.121 12.12M18.8 9.3a1 1 0 0 0 2.1 7.7"/><path d="M21.964 20.732a1 1 0 0 1-1.232 1.232l-18-5a1 1 0 0 1-.695-1.232A19.68 19.68 0 0 1 15.732 2.037a1 1 0 0 1 1.232.695z"/>',
    "🥧":'<path d="M16.5 7c2.111 1.098 3.68 2.945 4.258 5.138c.742 0 1.242 1.027 1.242 1.873c0 2.331-3.434 2.73-4 .506c-.503 1.977-3.497 1.977-4 0c-.503 1.977-3.497 1.977-4 0c-.503 1.977-3.497 1.977-4 0c-.566 2.224-4 1.825-4-.506c0-.846.5-1.873 1.242-1.873C3.82 9.945 5.39 8.098 7.5 7"/><path d="M12 4a2 2 0 1 1 0 4a2 2 0 0 1 0-4m0 0c0-.5.4-1.6 2-2m.5 8.5l.5 1m-5.5-1l-.5 1M3.5 16l.632 1.897c.66 1.98.99 2.97 1.776 3.537S7.738 22 9.825 22h4.35c2.088 0 3.131 0 3.917-.566c.786-.567 1.116-1.557 1.776-3.537L20.5 16"/>',
    "🍘":'<circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="5.5"/><path d="M12 12h.01M9.800 10.500h.01M14.200 10.500h.01M10.500 14h.01M13.800 14h.01"/>',
    "🧇":'<rect x="3" y="3" width="18" height="18" rx="4"/><path d="M9 3v18M15 3v18M3 9h18M3 15h18"/>',
    "🥞":'<path d="M4 7c0-1.700 3.600-3 8-3s8 1.300 8 3-3.600 3-8 3-8-1.300-8-3zM4 7v5c0 1.700 3.600 3 8 3s8-1.300 8-3V7M4 12v5c0 1.700 3.600 3 8 3s8-1.300 8-3v-5"/>',
    "karton":'<path d="M9 2h6v3H9zM9 5l-3.500 5v11h13V10L15 5M5.500 10h13M12 12.500c1.500 1.800 2 2.600 2 3.500a2 2 0 0 1-4 0c0-.9.5-1.700 2-3.500z"/>',
    "🥛":'<path d="M14.727 5c.904 0 1.637-.672 1.637-1.5S15.63 2 14.727 2H9.273c-.904 0-1.637.672-1.637 1.5S8.37 5 9.273 5m5.973-.077C16.866 7.894 18 10.377 18 13.777V18c0 3.31-.753 4-4.364 4h-3.272C6.754 22 6 21.31 6 18v-4.223c0-3.4 1.107-5.891 2.727-8.862"/><path d="M6 12c.571.5 2.092.476 2.984.279c.622-.137 1.293.024 1.714.485l.825.902a2.12 2.12 0 0 0 1.902.651l1.043-.167c.574-.092 1.145.14 1.536.556C17.223 16 18 16 18 16"/>',
    "🥣":'<path d="M4 11h16a1 1 0 0 1 1 1v.5c0 1.5-2.517 5.573-4 6.5v1a1 1 0 0 1-1 1H8a1 1 0 0 1-1-1v-1c-1.687-1.054-4-5-4-6.5V12a1 1 0 0 1 1-1m4-4c1.657 0 3-.895 3-2S9.657 3 8 3s-3 .895-3 2s1.343 2 3 2m3-2h9"/>',
    "joghurt":'<path d="M15.591 5.752c1.587.603 2.638 2.85 1.33 4.52a3.1 3.1 0 0 1-1.848 1.123m1.848-1.122c1.933 0 4.19 2.525 2.465 4.727M9 10.925a3.16 3.16 0 0 0-2.5-.603C4.71 10.64 3.082 13.064 4.6 15m9.241-7.091c1.034-.661 1.586-1.414 1.75-2.157C16.015 3.84 13.867 2 10.761 2c.836.535 1.126 1.19 1.097 1.804c-.15 3.208-6.184 1.426-5.359 6.518"/><path d="m3 15l.828 2.737c.621 2.054.932 3.08 1.728 3.672c.797.591 1.87.591 4.015.591h4.858c2.146 0 3.218 0 4.015-.591s1.107-1.618 1.728-3.672L21 15M2 15h20"/>',
    "🧈":'<path d="M3 14l3.500-6H21l-3 6zM3 14v4h15v-4M21 8v4.500L18 18M10 14l3-6"/>',
    "🧀":'<path d="M14 11a3 3 0 0 1-6 0a5 5 0 0 1 6 0"/><path d="M14.292 2.436a1.55 1.55 0 0 1 1.463-.088l.278.13A10.33 10.33 0 0 1 22 11v8a2 2 0 0 1-2 2h-1.75a.28.28 0 0 1-.265-.25a2 2 0 0 0-3.97 0a.28.28 0 0 1-.265.25H4a2 2 0 0 1-2-2v-.75a.28.28 0 0 1 .25-.265a2 2 0 0 0-.046-3.975a.21.21 0 0 1-.204-.214v-2.678a2 2 0 0 1 .952-1.703l6.062-3.732a.3.3 0 0 1 .27-.002A2.5 2.5 0 0 0 13 3.5l-.002-.104a.3.3 0 0 1 .122-.24zM22 11h-8m-6 0H2"/>',
    "🥚":'<path d="M12 2C8 2 4 8 4 14a8 8 0 0 0 16 0c0-6-4-12-8-12"/>',
    "🍔":'<path d="M12 16H4a2 2 0 1 1 0-4h16a2 2 0 1 1 0 4h-4.25M5 12a2 2 0 0 1-2-2a9 7 0 0 1 18 0a2 2 0 0 1-2 2M5 16a2 2 0 0 0-2 2a3 3 0 0 0 3 3h12a3 3 0 0 0 3-3a2 2 0 0 0-2-2"/><path d="m6.67 12l6.13 4.6a2 2 0 0 0 2.8-.4l3.15-4.2"/>',
    "🌭":'<path d="M22 19a3 3 0 1 1-6 0A11 11 0 0 0 5 8a3 3 0 1 1 0-6a17 17 0 0 1 17 17m-9.2-7.8L2 22"/><path d="m9.2 8.8l-2.5 2.5a3.1 3.1 0 0 0 0 4.2l1.8 1.8a3.1 3.1 0 0 0 4.2 0l2.5-2.5"/>',
    "🍗":'<path d="M15.4 15.63a7.875 6 135 1 1 6.23-6.23a4.5 3.43 135 0 0-6.23 6.23"/><path d="m8.29 12.71l-2.6 2.6a2.5 2.5 0 1 0-1.65 4.65A2.5 2.5 0 1 0 8.7 18.3l2.59-2.59"/>',
    "🥩":'<path d="M16.4 13.7A6.5 6.5 0 1 0 6.28 6.6c-1.1 3.13-.78 3.9-3.18 6.08A3 3 0 0 0 5 18c4 0 8.4-1.8 11.4-4.3"/><path d="m18.5 6l1.754 3.5a6.48 6.48 0 0 1-1.854 8.2C15.4 20.2 11 22 7 22a3 3 0 0 1-2.68-1.66L2.4 16.5"/><circle cx="12.5" cy="8.5" r="2.5"/>',
    "🥓":'<path d="M2.795 16.804c-.789-.79-1.09-2.018-.442-2.928c1.933-2.713 4.414-1.05 6.145-5.378c1.868-4.67 4.608-2.366 6.592-6.107c.218-.412.78-.53 1.11-.2l5.005 5.005c.789.79 1.09 2.018.442 2.928c-1.933 2.713-4.414 1.05-6.145 5.378c-1.868 4.67-4.608 2.366-6.591 6.107c-.22.412-.78.53-1.11.2z"/><path d="M4.5 18.5c2-5 5-2 7-7s5-2 7-7"/>',
    "🐟":'<path d="M6.5 12c.94-3.46 4.94-6 8.5-6s6.06 2.54 7 6c-.94 3.47-3.44 6-7 6s-7.56-2.53-8.5-6M18 12v.5"/><path d="M16 17.93a9.77 9.77 0 0 1 0-11.86m-9 4.6C7 8 5.58 5.97 2.73 5.5c-1 1.5-1 5 .23 6.5c-1.24 1.5-1.24 5-.23 6.5C5.58 18.03 7 16 7 13.33"/><path d="M10.46 7.26C10.2 5.88 9.17 4.24 8 3h5.8a2 2 0 0 1 1.98 1.67l.23 1.4m0 11.86l-.23 1.4A2 2 0 0 1 13.8 21H9.5a5.96 5.96 0 0 0 1.49-3.98"/>',
    "🍤":'<path d="M10 2a3.28 3.28 0 0 0 3.227 1.798l6.17-.561A1 1 0 1 1 19.614 8H8.5a6.44 6.44 0 0 0-5.63 9.75A6.5 6.5 0 0 0 8.5 21c1.38 0 2-.5 2.5-1"/><path d="M10 8a8.5 8.5 0 0 0 0 8"/><path d="M11 22c-.5-.5-1.12-1-2.5-1a1 1 0 0 1 0-5H12a7 7 0 0 0 7-7V8m-6 4h.01"/><path d="M8 16c-2 0-4.5-4-4-6"/>',
    "🧆":'<path d="M3 12.500h18a9 8.500 0 0 1-18 0zM5 12.500a3.500 3.500 0 0 1 7-.5 3.500 3.500 0 0 1 7 .5M8.700 8.700a3.400 3.400 0 0 1 6.600 0"/>',
    "🍟":'<path d="M5.565 10.023c-.278-2.2.425-2.277.773-2.005c5.864 3.466 9.012 3.292 10.353 3.686c1.074.315.786 1.244.437 1.605l-5.47 6.48c-.906 1.074-2.1 2.796-3.277 2.029c-.504-.328-.788-1.032-.883-1.575c-.554-2.493-1.655-8.02-1.933-10.22"/><path d="m16.021 11.57l2.416-3.88c.272-.666-.332-1.727-2.416-1.09l-2.537 3.97m2.308-3.854V5.325c0-.36-.071-.73-.296-1.01c-.35-.436-.94-.7-2.238.461m-.17 5.545v-7.1c-.333-.548-1.199-1.54-1.998-1.123c-.8.417-.72 1.123-.72 1.444v1.26m0 0v2.19m0-2.19c-.417-.452-1.623-1.26-2.343-.63c-.611.533-.35 2.82-.35 4.153"/><path d="M7.467 18.03a2.527 2.527 0 0 0 2.522-2.531a2.527 2.527 0 0 0-2.522-2.532c-.433 0-.841.11-1.197.303"/>',
    "🥟":'<path d="M5.532 5.532a2.53 2.53 0 0 1 2.56-.623a2.532 2.532 0 0 1 4.604-.717q.146-.24.356-.45a2.532 2.532 0 0 1 4.318 1.637a2.53 2.53 0 0 1 2.844.511l.358.358c1.384 1.385-.7 5.713-4.655 9.669c-3.956 3.955-8.284 6.04-9.669 4.655l-.358-.358l-.114-.122a2.53 2.53 0 0 1-.398-2.724a2.532 2.532 0 0 1-1.186-4.675A2.532 2.532 0 0 1 4.91 8.09a2.53 2.53 0 0 1 .622-2.558"/>',
    "🍣":'<rect width="18" height="18" x="3" y="3" rx="7"/><rect width="8" height="8" x="8" y="8" rx="2"/><path d="M12 8v8m-4-4h4"/>',
    "🌮":'<path d="M12 9c-4.32 0-8.01 2.937-9.466 7.072c-.528 1.498-.791 2.246-.185 3.087C2.954 20 3.943 20 5.92 20h12.16c1.978 0 2.967 0 3.572-.841c.606-.841.343-1.59-.184-3.087C20.01 11.937 16.32 9 12 9Z"/><path d="M21.33 15a3.24 3.24 0 0 0-.24-4.222a3.3 3.3 0 0 1-.898-1.975c-.148-1.677-1.566-3.016-3.344-3.144l-.204-.015a4 4 0 0 1-2.153-.812c-1.445-1.11-3.537-1.11-4.981 0a4 4 0 0 1-2.154.812l-.204.015c-1.778.128-3.196 1.467-3.344 3.144a3.3 3.3 0 0 1-.898 1.975A3.24 3.24 0 0 0 2.67 15"/><path d="M16.125 14H16m.25 0a.25.25 0 1 1-.5 0a.25.25 0 0 1 .5 0Zm1.875 3H18m.25 0a.25.25 0 1 1-.5 0a.25.25 0 0 1 .5 0Zm-5.125-1H13m.25 0a.25.25 0 1 1-.5 0a.25.25 0 0 1 .5 0Z"/>',
    "🥪":'<path d="m2.37 11.223l8.372-6.777a2 2 0 0 1 2.516 0l8.371 6.777M21 15a1 1 0 0 1 1 1v2a1 1 0 0 1-1 1h-5.25M3 15a1 1 0 0 0-1 1v2a1 1 0 0 0 1 1h9"/><path d="m6.67 15l6.13 4.6a2 2 0 0 0 2.8-.4l3.15-4.2"/><rect width="20" height="4" x="2" y="11" rx="1"/>',
    "🍲":'<path d="M11.248 3c.273.1.808.53.747 1.36c-.05.83-.938 1.2-.989 2.02c-.06.78.333 1.24.727 1.62m4.519-5c.268.1.794.53.745 1.36c-.06.83-.923 1.2-.993 2.02c-.05.78.338 1.24.725 1.62m2.771 4L22 6M4 12a1 1 0 0 0-.99 1.133A9 9 0 0 0 12 21a9 9 0 0 0 8.99-7.867A1 1 0 0 0 20 12zm2.252-9c.268.1.794.53.745 1.36c-.06.83-.923 1.2-.993 2.02c-.05.78.338 1.24.735 1.62M7 21h10"/>',
    "🍝":'<path d="M21.292 13H2.708c-1.52 0-.224 2.238.461 2.581l2.361 1.181c.236.119.354.178.452.264c.878.776 1.038 2.143 2.148 2.737c.442.237.965.237 2.012.237h3.716c1.047 0 1.57 0 2.012-.237c1.11-.594 1.27-1.961 2.148-2.737c.098-.086.216-.145.452-.264l2.36-1.181c.686-.343 1.981-2.581.462-2.581"/><path d="M15 13a6 6 0 0 0-12 0"/><path d="M21 13c0-2.761-2.225-5-4.97-5c-.924 0-1.789.254-2.53.696M7 12.222C7 10.995 7.895 10 9 10s2 .995 2 2.222V14M9 6.556c.431-1.766 2.328-2.874 4.237-2.475c1.909.4 3.106 2.154 2.675 3.919"/>',
    "🍜":'<path d="m13 2l-3 11M22 2l-8 11"/><ellipse cx="12" cy="12" rx="10" ry="5"/><path d="M22 12a10 10 0 0 1-20 0"/>',
    "🍚":'<path d="M3.911 12H18.09c1.602 0 2.19.37 1.79 1.982c-.706 2.843-2.703 3.549-4.549 5.404c-.448.45.25 1.117.25 1.613c0 .934-.887 1.001-1.595 1.001h-5.97c-.708 0-1.596-.067-1.595-1c0-.486.677-1.184.25-1.614c-1.846-1.855-3.843-2.561-4.549-5.404c-.4-1.611.188-1.982 1.79-1.982Z"/><path d="M18.5 12c0-1.791-1.9-3.012-3.5-2.308m-5-2.727a2.5 2.5 0 0 0-1.461-.948C6.626 5.594 4.9 7.658 5.715 9.5A2.51 2.51 0 0 0 3.5 12m12.792-2.517c.781-1.8-.874-3.899-2.83-3.466c-.477-2.69-4.447-2.69-4.923 0M17 9l5-6m-6 3l2-4"/>',
    "🌾":'<path d="M2 22L16 8M3.47 12.53L5 11l1.53 1.53a3.5 3.5 0 0 1 0 4.94L5 19l-1.53-1.53a3.5 3.5 0 0 1 0-4.94m4-4L9 7l1.53 1.53a3.5 3.5 0 0 1 0 4.94L9 15l-1.53-1.53a3.5 3.5 0 0 1 0-4.94m4-4L13 3l1.53 1.53a3.5 3.5 0 0 1 0 4.94L13 11l-1.53-1.53a3.5 3.5 0 0 1 0-4.94M20 2h2v2a4 4 0 0 1-4 4h-2V6a4 4 0 0 1 4-4"/><path d="M11.47 17.47L13 19l-1.53 1.53a3.5 3.5 0 0 1-4.94 0L5 19l1.53-1.53a3.5 3.5 0 0 1 4.94 0m4-4L17 15l-1.53 1.53a3.5 3.5 0 0 1-4.94 0L9 15l1.53-1.53a3.5 3.5 0 0 1 4.94 0m4-4L21 11l-1.53 1.53a3.5 3.5 0 0 1-4.94 0L13 11l1.53-1.53a3.5 3.5 0 0 1 4.94 0"/>',
    "🥜":'<path d="M12 2C9 2 7 4 7 6.500c0 2 1 3 1 5S6 14.500 6 17c0 3 2.500 5 6 5s6-2 6-5c0-2.500-2-3.500-2-5.500s1-3 1-5C17 4 15 2 12 2zM11 6h.01M13.500 8.500h.01M10 15.500h.01M13.500 17.500h.01M14 14h.01"/>',
    "🌰":'<path d="M16.847 5.847L20 9a7.23 7.23 0 0 1 1.551 7.516C21.241 17.352 21 17.932 21 19v1a1 1 0 0 1-1 1h-1c-1.069 0-1.648.242-2.485.552A7.2 7.2 0 0 1 9.002 20l-3.155-3.153"/><path d="M18.21 5.43c-1.71.69-5.07 1.07-6.71 1.07c.46 1.38.91 2.74.61 4.88a.88.88 0 0 1-.73.74c-1.78.28-3.54-.17-4.88-.62c0 1.64-.38 5-1.07 6.71c-.21.52-.82.55-1.17.12A10 10 0 0 1 18.33 4.26c.43.35.4.97-.12 1.17"/><path d="M4.93 4.93L3 3a.7.7 0 0 1 0-1"/>',
    "🌻":'<circle cx="12" cy="12" r="3"/><path d="M12 16.5A4.5 4.5 0 1 1 7.5 12A4.5 4.5 0 1 1 12 7.5a4.5 4.5 0 1 1 4.5 4.5a4.5 4.5 0 1 1-4.5 4.5m0-9V9m-4.5 3H9m7.5 0H15m-3 4.5V15M8 8l1.88 1.88m4.24 0L16 8m-8 8l1.88-1.88m4.24 0L16 16"/>',
    "🍁":'<path d="M5 21c.5-4.5 2.5-8 7-10"/><path d="M13 19c-2.733 0-4.16-3.11-5-5c-1.892-.84-4-1.826-4-4.556C5.014 8.8 6.816 8.795 8 9c-.312-2.071-.37-4.414 1-6c2.364.369 3 4 3 4c1.463-1.368 4-2 6-2c0 2-.63 4.538-2 6q3.687.996 4 3c-1.586 1.36-3.933 1.311-6 1q.19 1.098-1 4"/>',
    "🍯":'<path d="M16.5 5h-9c-.466 0-.699 0-.883-.076a1 1 0 0 1-.54-.541C6 4.199 6 3.966 6 3.5s0-.699.076-.883a1 1 0 0 1 .541-.54C6.801 2 7.034 2 7.5 2h9c.466 0 .699 0 .883.076a1 1 0 0 1 .54.541c.077.184.077.417.077.883s0 .699-.076.883a1 1 0 0 1-.541.54C17.199 5 16.966 5 16.5 5Zm-9 0l-.182.219c-1.147 1.376-1.72 2.064-2.02 2.89C5 8.932 5 9.828 5 11.62V16c0 2.828 0 4.243.879 5.121C6.757 22 8.172 22 11 22h2c2.828 0 4.243 0 5.121-.879C19 20.243 19 18.828 19 16v-4.38c0-1.791 0-2.687-.299-3.512c-.298-.825-.872-1.513-2.019-2.89L16.5 5"/><path d="M10 13.294v-1.882L12 10l2 1.412v1.882m-4 0l2 1.412m-2-1.412l-2 1.412v1.882L10 18l2-1.412m2-3.294l-2 1.412m2-1.412l2 1.412v1.882L14 18l-2-1.412m0-1.882v1.882"/>',
    "🫙":'<path d="M4 3h16M5 3v1.6c0 .8-.2 1.6-.7 2.2l-.7 1C3.2 8.4 3 9.2 3 10v8c0 1.7 1.3 3 3 3h12c1.7 0 3-1.3 3-3v-8c0-.8-.2-1.6-.7-2.2l-.7-1c-.4-.7-.6-1.4-.6-2.2V3M3 13h4"/><rect width="10" height="7" x="7" y="10" rx="1"/><path d="M17 13h4"/>',
    "ol":'<path d="M10 2h4v4l2.500 4v10a2 2 0 0 1-2 2h-5a2 2 0 0 1-2-2V10L10 6zM12 12c1.500 2 2 2.800 2 3.800a2 2 0 0 1-4 0c0-1 .5-1.800 2-3.800z"/>',
    "sauce":'<path d="M11.300 2h1.400L14 7h-4zM8 10a3 3 0 0 1 3-3h2a3 3 0 0 1 3 3v10a2 2 0 0 1-2 2h-4a2 2 0 0 1-2-2zM8 12h8M8 18h8"/>',
    "🥫":'<rect x="5" y="3" width="14" height="18" rx="2"/><path d="M5 7h14M5 17h14"/><circle cx="12" cy="12" r="2.2"/>',
    "🧂":'<path d="M12 13v.01M10 16v.01m4-.01v.01M7.5 8h9l-.281-2.248A2 2 0 0 0 14.234 4H9.766A2 2 0 0 0 7.78 5.752z"/><path d="m7.5 8l-1.612 9.671A2 2 0 0 0 7.861 20h8.278a2 2 0 0 0 1.973-2.329L16.5 8"/>',
    "🍶":'<path d="M10 5h4V3a1 1 0 0 0-1-1h-2a1 1 0 0 0-1 1z"/><path d="M14 3.5c0 1.626.507 3.212 1.45 4.537l.05.07a8.1 8.1 0 0 1 1.5 4.694V19a2 2 0 0 1-2 2H9a2 2 0 0 1-2-2v-6.2c0-1.682.524-3.322 1.5-4.693l.05-.07A7.82 7.82 0 0 0 10 3.5"/><path d="M7 14.803A2.4 2.4 0 0 0 8 14a2.4 2.4 0 0 1 2-1a2.4 2.4 0 0 1 2 1a2.4 2.4 0 0 0 2 1a2.4 2.4 0 0 0 2-1a2.4 2.4 0 0 1 1-.805"/>',
    "zucker":'<path d="M7 3h10l-1.500 4h-7zM8.500 7C5 10 4 13 4 16c0 4 2 5 4 5h8c2 0 4-1 4-5 0-3-1-6-4.500-9"/>',
    "🍬":'<path d="M10 7v10.9m4-11.8V17m2-10V3a1 1 0 0 1 1.707-.707a2.5 2.5 0 0 0 2.152.717a1 1 0 0 1 1.131 1.131a2.5 2.5 0 0 0 .717 2.152A1 1 0 0 1 21 8h-4"/><path d="M16.536 7.465a5 5 0 0 0-7.072 0l-2 2a5 5 0 0 0 0 7.07a5 5 0 0 0 7.072 0l2-2a5 5 0 0 0 0-7.07"/><path d="M8 17v4a1 1 0 0 1-1.707.707a2.5 2.5 0 0 0-2.152-.717a1 1 0 0 1-1.131-1.131a2.5 2.5 0 0 0-.717-2.152A1 1 0 0 1 3 16h4"/>',
    "🍭":'<circle cx="11" cy="11" r="8"/><path d="m21 21l-4.3-4.3M11 11a2 2 0 0 0 4 0a4 4 0 0 0-8 0a6 6 0 0 0 12 0"/>',
    "🧁":'<path d="M12 22v-9m2-9h1a3 3 0 0 1 3 3l-.004.125A4 4 0 0 1 21 11v2m-5.5 9l1.5-9m4 0a1 1 0 0 1 .919 1.394l-2.74 6.394A2 2 0 0 1 17.34 22H6.659a2 2 0 0 1-1.838-1.212l-2.74-6.394A1 1 0 0 1 3 13zM3 13v-2a4 4 0 0 1 3.003-3.875L6 7a3 3 0 0 1 3-3h1M8.5 22L7 13"/><circle cx="12" cy="4" r="2"/>',
    "🍫":'<path d="M12 2v10m5 0V4.4a.4.4 0 0 0-.4-.4A1.6 1.6 0 0 1 15 2.4a.4.4 0 0 0-.4-.4H9a2 2 0 0 0-2 2v8m-2 2a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v2a1 1 0 0 1-1 1a2 2 0 0 1-.9-.203l-1.2-.594a2 2 0 0 0-1.8 0l-1.2.594a2 2 0 0 1-1.8 0l-1.2-.594a2 2 0 0 0-1.8 0l-1.2.594a2 2 0 0 1-.9.198A1 1 0 0 1 5 16z"/><path d="M7 16.748V20a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2v-3.252M7 7h10"/>',
    "🍪":'<path d="M11 17h.01m.486-15c.324-.016.558.292.529.615a4 4 0 0 0 4.235 4.368a.713.713 0 0 1 .758.757a4 4 0 0 0 4.366 4.237c.323-.03.63.204.614.527a10 10 0 0 1-2.915 6.566A1 1 0 1 1 4.93 4.918A10 10 0 0 1 11.496 2M12 12h.01M16 16h.01M16 3h.01M21 4h.01M21 8h.01M7 14h.01M9 8h.01"/>',
    "🎂":'<path d="M20 21v-8a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v8"/><path d="M4 16s.5-1 2-1s2.5 2 4 2s2.5-2 4-2s2.5 2 4 2s2-1 2-1M2 21h20M7 8v3m5-3v3m5-3v3M7 4h.01M12 4h.01M17 4h.01"/>',
    "🍰":'<path d="M16 13H3m13 4H3m4.2-9.1l-3.388 2.5A2 2 0 0 0 3 12.01V20a1 1 0 0 0 1 1h16a1 1 0 0 0 1-1v-8.654c0-2-2.44-6.026-6.44-8.026a1 1 0 0 0-1.082.057L10.4 5.6"/><circle cx="9" cy="7" r="2"/>',
    "🍮":'<path d="M10.162 3.167A10 10 0 0 0 2 13a2 2 0 0 0 4 0v-1a2 2 0 0 1 4 0v4a2 2 0 0 0 4 0v-4a2 2 0 0 1 4 0v1a2 2 0 0 0 4-.006a10 10 0 0 0-8.161-9.826"/><path d="M20.804 14.869a9 9 0 0 1-17.608 0"/><circle cx="12" cy="4" r="2"/>',
    "🍨":'<path d="m7 11l4.08 10.35a1 1 0 0 0 1.84 0L17 11m0-4A5 5 0 0 0 7 7m10 0a2 2 0 0 1 0 4H7a2 2 0 0 1 0-4"/>',
    "🍿":'<path d="M18 8a2 2 0 0 0 0-4a2 2 0 0 0-4 0a2 2 0 0 0-4 0a2 2 0 0 0-4 0a2 2 0 0 0 0 4m4 14L9 8m5 14l1-14"/><path d="M20 8c.5 0 .9.4.8 1l-2.6 12c-.1.5-.7 1-1.2 1H7c-.6 0-1.1-.4-1.2-1L3.2 9c-.1-.6.3-1 .8-1Z"/>',
    "chips":'<path d="M5 3h14l-1.500 4c.8 3 .8 7 0 10l1.500 4H5l1.500-4c-.8-3-.8-7 0-10zM6.500 7h11M6.500 17h11M9 13c1-3 4-3.500 6-2-1 3-4 3.500-6 2z"/>',
    "💧":'<path d="M5.116 4.104A1 1 0 0 1 6.11 3h11.78a1 1 0 0 1 .994 1.105L17.19 20.21A2 2 0 0 1 15.2 22H8.8a2 2 0 0 1-2-1.79z"/><path d="M6 12a5 5 0 0 1 6 0a5 5 0 0 0 6 0"/>',
    "🧃":'<path d="m6 8l1.75 12.28a2 2 0 0 0 2 1.72h4.54a2 2 0 0 0 2-1.72L18 8M5 8h14"/><path d="M7 15a6.47 6.47 0 0 1 5 0a6.47 6.47 0 0 0 5 0m-5-7l1-6h2"/>',
    "🥤":'<path d="M5.927 3.887L6.9 2.72c.295-.354.443-.531.644-.626C7.746 2 7.976 2 8.437 2h7.126c.46 0 .691 0 .893.094c.201.095.349.272.644.626l.973 1.167c.459.551.688.826.808 1.156c.119.33.119.689.119 1.405v11.104c0 .716 0 1.075-.12 1.405c-.119.33-.348.605-.807 1.156L16.8 21.64c-.148.177-.221.266-.322.313c-.1.047-.216.047-.446.047H7.968c-.23 0-.345 0-.446-.047c-.1-.047-.174-.136-.322-.313l-1.273-1.527c-.459-.551-.688-.826-.808-1.156C5 18.627 5 18.268 5 17.552V6.448c0-.716 0-1.075.12-1.405c.119-.33.348-.605.807-1.156Z"/><path d="M5 5h14M5 19h14"/><path d="M6 2h12"/><circle cx="12" cy="12" r="2.5"/>',
    "☕":'<path d="M10 2v2m4-2v2m2 4a1 1 0 0 1 1 1v8a4 4 0 0 1-4 4H7a4 4 0 0 1-4-4V9a1 1 0 0 1 1-1h14a4 4 0 1 1 0 8h-1M6 2v2"/>',
    "🍵":'<path d="M18.25 10.5h1.39c1.852 0 2.402.265 2.357 1.584c-.073 2.183-1.058 4.72-4.997 5.416"/><path d="M5.946 20.615C2.572 18.02 2.075 14.34 2.001 10.5c-.031-1.659.45-2 2.658-2h10.682c2.208 0 2.69.341 2.658 2c-.074 3.84-.57 7.52-3.945 10.115c-.96.738-1.77.885-3.135.885H9.081c-1.364 0-2.174-.147-3.135-.886Z"/><path d="M10 8.5v5m-1.496 2.797l.292-1.852c.086-.542.598-.945 1.203-.945c.604 0 1.117.403 1.202.945l.292 1.852c.158.997-3.127.876-2.989 0M11.309 2.5C10.762 2.839 10 4 10 5.5M7.54 4S7 4.5 7 5.5M14.001 4c-.273.17-.501 1-.501 1.5"/>',
    "🍺":'<path d="M17 11h1a3 3 0 0 1 0 6h-1m-8-5v6m4-6v6m1-10.5c-1 0-1.44.5-3 .5s-2-.5-3-.5s-1.72.5-2.5.5a2.5 2.5 0 0 1 0-5c.78 0 1.57.5 2.5.5S9.44 2 11 2s2 1.5 3 1.5s1.72-.5 2.5-.5a2.5 2.5 0 0 1 0 5c-.78 0-1.5-.5-2.5-.5"/><path d="M5 8v12a2 2 0 0 0 2 2h8a2 2 0 0 0 2-2V8"/>',
    "🍷":'<path d="M8 22h8M7 10h10m-5 5v7m0-7a5 5 0 0 0 5-5c0-2-.5-4-2-8H9c-1.5 4-2 6-2 8a5 5 0 0 0 5 5"/>',
    "🥂":'<path d="M9 21h6m-3-5v5M8 5a4 2 0 1 0 8 0a4 2 0 1 0-8 0"/><path d="M8 5c0 6.075 1.79 11 4 11s4-4.925 4-11"/>',
    "🍸":'<path d="M12 12L4.207 4.207A.707.707 0 0 1 4.707 3h14.586a.707.707 0 0 1 .5 1.207zm0 0v10m-5 0h10"/>',
    "🧊":'<path d="M3 17.5c0-1.405 0-2.107.337-2.612c.146-.218.333-.405.552-.551C4.393 14 5.096 14 6.5 14s2.107 0 2.611.337c.219.146.406.333.552.551c.337.505.337 1.207.337 2.612c0 1.404 0 2.106-.337 2.61a2 2 0 0 1-.552.553C8.607 21 7.904 21 6.5 21s-2.107 0-2.611-.337a2 2 0 0 1-.552-.552C3 19.606 3 18.904 3 17.5Zm11.203.979c-1.036-1.037-1.554-1.555-1.67-2.178a2 2 0 0 1 0-.739c.116-.623.634-1.141 1.67-2.177s1.554-1.555 2.177-1.67c.245-.045.495-.045.74 0c.623.115 1.14.633 2.177 1.67c1.036 1.036 1.554 1.554 1.67 2.177a2.1 2.1 0 0 1 0 .74c-.116.622-.634 1.14-1.67 2.177c-1.036 1.036-1.554 1.554-2.177 1.669a2 2 0 0 1-.74 0c-.623-.115-1.14-.633-2.177-1.67ZM7.634 5.775c.494-1.356.74-2.035 1.245-2.401a2 2 0 0 1 .706-.33c.605-.15 1.284.096 2.64.59s2.035.74 2.402 1.245c.154.212.266.452.329.706c.15.606-.096 1.284-.59 2.64c-.493 1.357-.74 2.035-1.245 2.402a2 2 0 0 1-.706.33c-.605.15-1.284-.097-2.64-.59c-1.357-.494-2.035-.741-2.402-1.246a2 2 0 0 1-.329-.706c-.15-.605.096-1.283.59-2.64Z"/>',
    "🧻":'<ellipse cx="10" cy="8" rx="3" ry="2"/><ellipse cx="10" cy="8" rx="7" ry="6"/><path d="M3 8v8c0 3.3 3.1 6 7 6s7-2.7 7-6V8c0 2.2 2.2 4 5 4v8c-2.8 0-5-1.8-5-4m-7-2v2m0 4v2"/>',
    "tuch":'<path d="M10 9.5c0 3.038-1.79 5.5-4 5.5s-4-2.462-4-5.5S3.79 4 6 4s4 2.462 4 5.5Z"/><path d="M21.813 10.694c.12-.529.187-1.1.187-1.694c0-2.761-1.424-5-3.182-5H6c3.155 0 4.57 3.955 4.023 6.567c-.567 2.7-2.844 5.802-2.634 8.564c.037.491.41.869.858.869H18.36c.492 0 .878-.462.837-1c-.204-2.692 2.015-5.687 2.616-8.306Z"/><path d="M6.125 9.5H6m.25 0a.25.25 0 1 1-.5 0a.25.25 0 0 1 .5 0"/>',
    "🧴":'<circle cx="18.5" cy="5.5" r=".5"/><path d="M20 10h.01M9 2h7m-5 0v4"/><rect width="4" height="4" x="9" y="6" rx="1"/><path d="M9 10c-1.7 0-3 1.3-3 3v7a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2v-7c0-1.7-1.3-3-3-3Z"/><path d="M6 14.5a6 6 0 0 1 5 0s2 1.25 5 0"/>',
    "spray":'<path d="M12 2v4m-6 4h4m0-2a2 2 0 0 1 2-2h3c.6 0 1-.4 1-1V3c0-.6-.4-1-1-1H5C3.3 2 2 3.3 2 5c0 .6.4 1 1 1h1a2 2 0 0 1 2 2v2l-2.3 2.3c-.4.4-.7 1.1-.7 1.7v6a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2v-6c0-.6-.3-1.3-.7-1.7L10 10Z"/><path d="M14 6c0 2 0 3 2 4M3 16.5a6 6 0 0 1 5 0s2 1.25 5 0M22 2h.01M20 5.5h.01M22 9h.01"/>',
    "waschmittel":'<path d="M12.5 4.5h-4V4c0-.943 0-1.414.293-1.707S9.557 2 10.5 2s1.414 0 1.707.293s.293.764.293 1.707zM18 18v-7.477A6.05 6.05 0 0 0 12.5 4.5h-4v.13a5 5 0 0 1-.726 2.531l-.069.111l-.341.546c-.448.717-.672 1.075-.842 1.455a6 6 0 0 0-.465 1.62C6 11.306 6 11.729 6 12.574V18c0 1.886 0 2.828.586 3.414S8.114 22 10 22h4c1.886 0 2.828 0 3.414-.586S18 19.886 18 18Z"/><path d="M15.011 8.514c.67 1.174.649 2.455-.048 2.862c-.696.406-1.804-.216-2.474-1.39s-.649-2.455.048-2.861c.696-.407 1.804.215 2.474 1.389Z"/>',
    "🧽":'<path d="M5 7h14a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V9a2 2 0 0 1 2-2zM3 13h18M7.500 10h.01M12 10h.01M16.500 10h.01M6 20.500h.01M18 3.500h.01M14.500 4h.01"/>',
    "🧼":'<path d="M11.3 2.7c.9-.9 2.5-.9 3.4 0l5.6 5.6c.9.9.9 2.5 0 3.4l-8.6 8.6c-.9.9-2.5.9-3.4 0l-5.6-5.6c-.9-.9-.9-2.5 0-3.4Z"/><path d="m13 7l-6 6l3 3l6-6Z"/><circle cx="20.5" cy="17.5" r=".5"/><circle cx="17.5" cy="21.5" r=".5"/><path d="M22 22h.01"/>',
    "🧹":'<path d="m13 11l9-9m-7.4 10.6c.8.8.9 2.1.2 3L10 22l-8-8l6.4-4.8c.9-.7 2.2-.6 3 .2Zm-7.8-2.2l6.8 6.8M5 17l1.4-1.4"/>',
    "🧺":'<path d="M3 6h3m11 0h.01"/><rect width="18" height="20" x="3" y="2" rx="2"/><circle cx="12" cy="13" r="5"/><path d="M12 18a2.5 2.5 0 0 0 0-5a2.5 2.5 0 0 1 0-5"/>',
    "🗑️":'<path d="M10 11v6m4-6v6m5-11v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6M3 6h18M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>',
    "folie":'<circle cx="6" cy="7" r="3"/><path d="M6 4h12a3 3 0 0 1 3 3v13H9V10M6 10h12M6 7h.01"/>',
    "📦":'<path d="M11 21.73a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73zm1 .27V12"/><path d="M3.29 7L12 12l8.71-5M7.5 4.27l9 5.15"/>',
    "🍽️":'<path d="M3 2v7c0 1.1.9 2 2 2h4a2 2 0 0 0 2-2V2M7 2v20m14-7V2a5 5 0 0 0-5 5v6c0 1.1.9 2 2 2zm0 0v7"/>',
    "🪥":'<g transform="rotate(-45 12 12)"><rect x="0" y="12" width="24" height="3.6" rx="1.8"/><path d="M15 12V8h7v4M18.500 8v4"/></g>',
    "🪒":'<path d="m22 11l-1.6 1.6c-.8.8-2 .8-2.8 0l-6.2-6.2c-.8-.8-.8-2 0-2.8L13 2m2.8 2.8l3.4 3.4"/><path d="M17 12c-1.4 1.4-3.6 1.4-4.9 0s-1.4-3.6-.1-5"/><path d="m11.1 10.1l-8.5 8.5a1.95 1.95 0 1 0 2.8 2.8l8.4-8.4"/>',
    "🧷":'<rect x="8" y="2" width="8" height="20" rx="4"/><path d="M8 9H5v6h3M16 9h3v6h-3M12 7v10"/>',
    "👶":'<path d="M2 9h4m16 0h-4M9 20a7 7 0 0 1-7-7V7a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2v6a7 7 0 0 1-7 7Z"/><path d="M2 13a7 7 0 0 1 7 7m6 0a7 7 0 0 1 7-7"/>',
    "💊":'<path d="m10.5 20.5l10-10a4.95 4.95 0 1 0-7-7l-10 10a4.95 4.95 0 1 0 7 7m-2-12l7 7"/>',
    "🩹":'<path d="M10 10.01h.01m-.01 4h.01m3.99-4h.01m-.01 4h.01M18 6v12M6 6v12"/><rect width="20" height="12" x="2" y="6" rx="2"/>',
    "🔋":'<path d="M22 14v-4"/><rect width="16" height="12" x="2" y="6" rx="2"/>',
    "💡":'<path d="M15 14c.2-1 .7-1.7 1.5-2.5c1-.9 1.5-2.2 1.5-3.5A6 6 0 0 0 6 8c0 1 .2 2.2 1.5 3.5c.7.7 1.3 1.5 1.5 2.5m0 4h6m-5 4h4"/>',
    "🕯️":'<path d="M9 21h6V11a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1zm3-19l1.465 1.638a2 2 0 1 1-3.015.099z"/>',
    "🔥":'<path d="M12 3q1 4 4 6.5t3 5.5a1 1 0 0 1-14 0a5 5 0 0 1 1-3a1 1 0 0 0 5 0c0-2-1.5-3-1.5-5q0-2 2.5-4"/>',
    "💐":'<path d="M12 7c-2-3.2-6-4-6-4v5c0 3.3 2.7 6 6 6v8"/><path d="M9.5 4.5C10 3 12 2 12 2s2 1 2.5 2.5"/><path d="M12 14c3.3 0 6-2.7 6-6V3c-6.2.9-10.8 11-6 11m0 8c-4.2 0-7-1.7-7-5c4.2 0 7 1.7 7 5m0 0c4.2 0 7-1.7 7-5c-4.2 0-7 1.7-7 5"/>',
    "🌹":'<path d="M17 10h-1a4 4 0 1 1 4-4v.534"/><path d="M17 6h1a4 4 0 0 1 1.42 7.74l-2.29.87a6 6 0 0 1-5.339-10.68l2.069-1.31M4.5 17c2.8-.5 4.4 0 5.5.8s1.8 2.2 2.3 3.7c-2 .4-3.5.4-4.8-.3c-1.2-.6-2.3-1.9-3-4.2"/><path d="M9.77 12C4 15 2 22 2 22"/><circle cx="17" cy="8" r="2"/>',
    "🪴":'<path d="M14 8.536V6a4 4 0 0 1 4-4h1.5a.5.5 0 0 1 .5.5V4a4 4 0 0 1-4 4a4 4 0 0 0-4 4a5 5 0 0 1-8-4a5 5 0 0 1 8 4c0 2 1 3 1 5m5 0l-1.085 3.58A2 2 0 0 1 15 22H9.002a2 2 0 0 1-1.913-1.418L6 17m-1 0h14"/>',
    "🎁":'<path d="M12 7v14m8-10v8a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2v-8m3.5-4a1 1 0 0 1 0-5A4.8 8 0 0 1 12 7a4.8 8 0 0 1 4.5-5a1 1 0 0 1 0 5"/><rect width="18" height="4" x="3" y="7" rx="1"/>',
    "🎈":'<path d="M12 16v1a2 2 0 0 0 2 2h1a2 2 0 0 1 2 2v1M12 6a2 2 0 0 1 2 2"/><path d="M18 8c0 4-3.5 8-6 8s-6-4-6-8a6 6 0 0 1 12 0"/>',
    "✉️":'<path d="m22 7l-8.991 5.727a2 2 0 0 1-2.009 0L2 7"/><rect width="20" height="16" x="2" y="4" rx="2"/>',
    "🐱":'<path d="M12 5c.67 0 1.35.09 2 .26c1.78-2 5.03-2.84 6.42-2.26c1.4.58-.42 7-.42 7c.57 1.07 1 2.24 1 3.44C21 17.9 16.97 21 12 21s-9-3-9-7.56c0-1.25.5-2.4 1-3.44c0 0-1.89-6.42-.5-7s4.72.23 6.5 2.23A9 9 0 0 1 12 5m-4 9v.5m8-.5v.5"/><path d="M11.25 16.25h1.5L12 17z"/>',
    "🐶":'<path d="M11.25 16.25h1.5L12 17zM16 14v.5"/><path d="M4.42 11.247A13.2 13.2 0 0 0 4 14.556C4 18.728 7.582 21 12 21s8-2.272 8-6.444a11.7 11.7 0 0 0-.493-3.309M8 14v.5"/><path d="M8.5 8.5c-.384 1.05-1.083 2.028-2.344 2.5c-1.931.722-3.576-.297-3.656-1c-.113-.994 1.177-6.53 4-7c1.923-.321 3.651.845 3.651 2.235A7.5 7.5 0 0 1 14 5.277c0-1.39 1.844-2.598 3.767-2.277c2.823.47 4.113 6.006 4 7c-.08.703-1.725 1.722-3.656 1c-1.261-.472-1.855-1.45-2.239-2.5"/>',
    "🐾":'<circle cx="11" cy="4" r="2"/><circle cx="18" cy="8" r="2"/><circle cx="20" cy="16" r="2"/><path d="M9 10a5 5 0 0 1 5 5v3.5a3.5 3.5 0 0 1-6.84 1.045q-.64-2.065-2.7-2.705A3.5 3.5 0 0 1 5.5 10Z"/>',
    "🧤":'<path d="M13.282 21h-1.08c-1.937 0-2.905 0-3.738-.422c-.833-.423-1.414-1.208-2.576-2.778l-2.474-3.343a2.12 2.12 0 0 1 .193-2.745a2.054 2.054 0 0 1 3.122.225L8.256 14V9.42c0-.39 0-.585.009-.75c.166-3.054 2.571-5.493 5.584-5.66c.163-.01.356-.01.741-.01c.447 0 .67 0 .85.011c3.364.208 5.878 3.216 5.527 6.614c-.018.181-.055.405-.129.851l-.772 4.7c-.388 2.357-.582 3.535-1.25 4.361a4 4 0 0 1-1.083.93c-.914.533-2.093.533-4.45.533M19 17h-7"/>',
    "🧦":'<path d="M13 3v6l4.798 5.142a4 4 0 0 1-5.441 5.86l-6.736-6.41A2 2 0 0 1 5 12.141V3z"/><path d="M7.895 15.768C8.603 15.047 9 14.091 9 13a4 4 0 0 0-4-4"/>',
    "👕":'<path d="M20.38 3.46L16 2a4 4 0 0 1-8 0L3.62 3.46a2 2 0 0 0-1.34 2.23l.58 3.47a1 1 0 0 0 .99.84H6v10c0 1.1.9 2 2 2h8a2 2 0 0 0 2-2V10h2.15a1 1 0 0 0 .99-.84l.58-3.47a2 2 0 0 0-1.34-2.23"/>',
    "🖊️":'<path d="M21.174 6.812a1 1 0 0 0-3.986-3.987L3.842 16.174a2 2 0 0 0-.5.83l-1.321 4.352a.5.5 0 0 0 .623.622l4.353-1.32a2 2 0 0 0 .83-.497z"/>',
    "📓":'<path d="M2 6h4m-4 4h4m-4 4h4m-4 4h4"/><rect width="16" height="20" x="4" y="2" rx="2"/><path d="M16 2v20"/>',
    "🗞️":'<path d="M15 18h-5m8-4h-8m-6 8h16a2 2 0 0 0 2-2V4a2 2 0 0 0-2-2H8a2 2 0 0 0-2 2v16a2 2 0 0 1-4 0v-9a2 2 0 0 1 2-2h2"/><rect width="8" height="4" x="10" y="6" rx="1"/>',
    "🔧":'<path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.106-3.105c.32-.322.863-.22.983.218a6 6 0 0 1-8.259 7.057l-7.91 7.91a1 1 0 0 1-2.999-3l7.91-7.91a6 6 0 0 1 7.057-8.259c.438.12.54.662.219.984z"/>',
    "❤️":'<path d="M2 9.5a5.5 5.5 0 0 1 9.591-3.676a.56.56 0 0 0 .818 0A5.49 5.49 0 0 1 22 9.5c0 2.29-1.5 4-3 5.5l-5.492 5.313a2 2 0 0 1-3 .019L5 15c-1.5-1.5-3-3.2-3-5.5"/>',
    "⭐":'<path d="M11.525 2.295a.53.53 0 0 1 .95 0l2.31 4.679a2.12 2.12 0 0 0 1.595 1.16l5.166.756a.53.53 0 0 1 .294.904l-3.736 3.638a2.12 2.12 0 0 0-.611 1.878l.882 5.14a.53.53 0 0 1-.771.56l-4.618-2.428a2.12 2.12 0 0 0-1.973 0L6.396 21.01a.53.53 0 0 1-.77-.56l.881-5.139a2.12 2.12 0 0 0-.611-1.879L2.16 9.795a.53.53 0 0 1 .294-.906l5.165-.755a2.12 2.12 0 0 0 1.597-1.16z"/>'
  };
  function has(o,k){return Object.prototype.hasOwnProperty.call(o,k)}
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
    pick:Object.keys(DRAW),
    /* Zeichnung zum Schlüssel oder '' */
    svg:function(k){return has(DRAW,k)?'<svg viewBox="0 0 24 24">'+DRAW[k]+'</svg>':''},
    /* Passendes Symbol oder '' */
    guess:function(text){
      var k=String(text||'');
      if(!has(memo,k)){if(size++>2000){memo={};size=1}memo[k]=find(k)}
      return memo[k];
    }
  };
})();
