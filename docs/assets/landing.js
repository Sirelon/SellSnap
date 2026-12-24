(function () {
  const LANG_KEY = "sellsnap-lang";
  const THEME_KEY = "sellsnap-theme";
  const SUPPORTED_LANGS = ["uk", "en", "bg", "kk", "pl", "pt", "ro"];
  // The SellSnap agent service; it counts visits and store taps per post code.
  const CLICK_URL = "https://sellsnap-agent-186709313778.europe-west1.run.app/click";
  const POST_CODE = /^[a-z0-9]{1,30}$/;

  const I18N = {
    uk: {
      page_title: "SellSnap — Сфотографуйте. ШІ напише. Публікуйте на OLX.",
      page_description: "З вас фото — з нас оголошення. ШІ напише назву, опис і ціну, а ви публікуєте на OLX в один тап.",
      theme_system_label: "Системна",
      theme_light_label: "Світла",
      theme_dark_label: "Темна",

      hero_h1: "Сфотографуйте. ШІ напише. Публікуйте на OLX.",
      hero_sub: "З вас фото — з нас оголошення. ШІ напише за вас.",
      hero_markets: "Почніть безкоштовно · працює з OLX в Україні, Польщі, Румунії, Казахстані, Болгарії та Португалії",

      store_apple_eyebrow: "Завантажуйте в",
      store_apple_name: "App Store",
      store_google_eyebrow: "Завантажуйте в",
      store_google_name: "Google Play",

      mock_step_1_title: "Сфотографуйте",
      mock_step_2_title: "Готуємо ваше оголошення…",
      mock_step_2_sub: "ШІ робить свою справу…",
      mock_step_3_title: "Опубліковано! 🎉",
      mock_step_3_sub: "Ваше оголошення на OLX.",

      how_it_works: "Як це працює",
      onboarding_step1_title: "Сфотографуйте 📸",
      onboarding_step1_subtitle: "Наведіть, клацніть — готово. Усе, що хочете продати, ми оформимо.",
      onboarding_step2_title: "ШІ напише замість вас ✍️",
      onboarding_step2_subtitle: "Назва, опис і чесна ціна — встигнуть з'явитися, поки кава охолоне.",
      onboarding_step3_title: "Публікація в один тап 🚀",
      onboarding_step3_subtitle: "Один тап — і ви на OLX. Покупці, знайомтеся з вашими речами.",

      why_sellsnap: "Чому SellSnap",
      feature_publish_title: "Публікуйте прямо на OLX — без копіювання",
      feature_publish_desc: "Підключіть акаунт OLX — і ваше оголошення летить туди в один тап.",
      feature_manage_title: "Повний контроль після публікації",
      feature_manage_desc: "Редагуйте, продовжуйте термін, знімайте з публікації чи видаляйте — а ще дивіться перегляди оголошення й номера телефону просто в застосунку.",
      feature_price_title: "Чесна ціна від ШІ",
      feature_price_desc: "ШІ підкаже діапазон, у якому ваша річ дійсно продається — без здогадок.",
      feature_accounts_title: "Керуйте кількома акаунтами OLX",
      feature_accounts_desc: "Підключіть до 3 акаунтів і перемикайте активний в один тап — зручно для особистого й бізнес-акаунта.",
      feature_messages_title: "Відповідайте покупцям у застосунку",
      feature_messages_desc: "Читайте й відповідайте на повідомлення OLX — з підказками відповідей від ШІ та попередженнями про шахрайство.",
      feature_guest_title: "Спробуйте без акаунта",
      feature_guest_desc: "Створіть оголошення й скопіюйте текст — публікація на OLX вручну теж працює.",

      tips_for_better_photos: "Поради для фото 📷",
      tip_lighting: "Гарне світло = кращий результат",
      tip_angles: "Знімайте з кількох кутів",
      tip_defects: "Не ховайте подряпини — покупці люблять чесність",

      pro_tip_label: "Лайфгак",
      pro_tip_body: "Підключіть OLX — і наступне оголошення вийде у 5 разів швидше.",

      final_cta_h2: "Готові продати швидше?",
      final_cta_sub: "Готово швидше, ніж охолоне кава.",

      footer_tagline: "З вас фото — з нас оголошення.",
      footer_privacy: "Політика конфіденційності",
      footer_terms: "Умови обслуговування",
      footer_support: "Підтримка",
      footer_copyright: "© 2026 SellSnap. Усі права захищені.",
    },
    en: {
      page_title: "SellSnap — Snap it. AI writes it. OLX gets it.",
      page_description: "Photo in, listing out. AI writes the title, description and price — you publish to OLX in one tap.",
      theme_system_label: "System",
      theme_light_label: "Light",
      theme_dark_label: "Dark",

      hero_h1: "Snap it. AI writes it. OLX gets it.",
      hero_sub: "Photo in, listing out — AI does the typing.",
      hero_markets: "Free to start · works with OLX in Ukraine, Poland, Romania, Kazakhstan, Bulgaria and Portugal",

      store_apple_eyebrow: "Download on the",
      store_apple_name: "App Store",
      store_google_eyebrow: "Get it on",
      store_google_name: "Google Play",

      mock_step_1_title: "Snap it",
      mock_step_2_title: "Cooking up your ad…",
      mock_step_2_sub: "AI is doing its thing…",
      mock_step_3_title: "Published! 🎉",
      mock_step_3_sub: "Your ad is live on OLX.",

      how_it_works: "How it works",
      onboarding_step1_title: "Snap it 📸",
      onboarding_step1_subtitle: "Point, shoot, done. Anything you want to sell — we'll take it from there.",
      onboarding_step2_title: "AI does the writing ✍️",
      onboarding_step2_subtitle: "A title, a description, and a fair price — ready before your coffee cools.",
      onboarding_step3_title: "Publish in a tap 🚀",
      onboarding_step3_subtitle: "One tap and you're live on OLX. Buyers, meet your stuff.",

      why_sellsnap: "Why SellSnap",
      feature_publish_title: "Post straight to OLX — no copy-paste",
      feature_publish_desc: "Hook up your OLX account and your ad flies straight there in one tap.",
      feature_manage_title: "Full control after it's live",
      feature_manage_desc: "Edit it, extend it, take it down or delete it — plus views and phone reveals, right in the app.",
      feature_price_title: "A fair price from AI",
      feature_price_desc: "AI suggests the range your item actually sells for — no guessing.",
      feature_accounts_title: "Run more than one OLX account",
      feature_accounts_desc: "Connect up to 3 accounts and switch the active one in a tap — handy for a personal and a business account.",
      feature_messages_title: "Answer buyers in the app",
      feature_messages_desc: "Read and reply to OLX messages, with AI reply suggestions and scam warnings.",
      feature_guest_title: "Try it without an account",
      feature_guest_desc: "Build the ad and copy the text — pasting into OLX yourself works too.",

      tips_for_better_photos: "Photo tips 📷",
      tip_lighting: "Good light = better results",
      tip_angles: "Shoot from a few angles",
      tip_defects: "Don't hide the scratches — buyers love honesty",

      pro_tip_label: "Pro tip",
      pro_tip_body: "Connect OLX and your next listing flies out 5× faster.",

      final_cta_h2: "Ready to sell faster?",
      final_cta_sub: "Done before your coffee cools.",

      footer_tagline: "Photo in, listing out.",
      footer_privacy: "Privacy Policy",
      footer_terms: "Terms of Service",
      footer_support: "Support",
      footer_copyright: "© 2026 SellSnap. All rights reserved.",
    },
    bg: {
      page_title: "SellSnap — Снимай. AI пише. Публикувай в OLX.",
      page_description: "От снимка до готова обява. AI пише заглавието, описанието и цената — ти публикуваш в OLX с едно докосване.",
      theme_system_label: "Системна",
      theme_light_label: "Светла",
      theme_dark_label: "Тъмна",
      hero_h1: "Снимай. AI пише. Публикувай в OLX.",
      hero_sub: "От снимка до готова обява — AI пише вместо теб.",
      hero_markets: "Започни безплатно · работи с OLX в Украйна, Полша, Румъния, Казахстан, България и Португалия",
      store_apple_eyebrow: "Изтегли от",
      store_apple_name: "App Store",
      store_google_eyebrow: "Изтегли от",
      store_google_name: "Google Play",
      mock_step_1_title: "Снимай",
      mock_step_2_title: "Готвим обявата ти…",
      mock_step_2_sub: "AI си върши работата…",
      mock_step_3_title: "Публикувано! 🎉",
      mock_step_3_sub: "Обявата ти е в OLX.",
      how_it_works: "Как работи",
      onboarding_step1_title: "Снимай 📸",
      onboarding_step1_subtitle: "Насочи, снимай, готово. Каквото искаш да продадеш — ние поемаме оттук.",
      onboarding_step2_title: "AI пише вместо теб ✍️",
      onboarding_step2_subtitle: "Заглавие, описание и честна цена — готови преди кафето да изстине.",
      onboarding_step3_title: "Публикувай с едно докосване 🚀",
      onboarding_step3_subtitle: "Едно докосване и обявата ти е в OLX. Купувачите вече виждат нещата ти.",
      why_sellsnap: "Защо SellSnap",
      feature_publish_title: "Публикувай директно в OLX — без копиране",
      feature_publish_desc: "Свържи OLX акаунта си и обявата ти литва право там с едно докосване.",
      feature_manage_title: "Пълен контрол след публикуване",
      feature_manage_desc: "Редактирай, удължи, деактивирай или изтрий — и виж колко пъти са гледани обявата и телефонът ти, направо в приложението.",
      feature_price_title: "Честна цена от AI",
      feature_price_desc: "AI предлага диапазона, в който вещта ти наистина се продава — без гадаене.",
      feature_accounts_title: "Управлявай няколко OLX акаунта",
      feature_accounts_desc: "Свържи до 3 акаунта и превключвай активния с едно докосване — удобно за личен и бизнес акаунт.",
      feature_messages_title: "Отговаряй на купувачите в приложението",
      feature_messages_desc: "Чети и отговаряй на съобщенията от OLX — с предложения за отговор от AI и предупреждения за измами.",
      feature_guest_title: "Пробвай без акаунт",
      feature_guest_desc: "Направи обявата и копирай текста — можеш и ръчно да го поставиш в OLX.",
      tips_for_better_photos: "Съвети за снимки 📷",
      tip_lighting: "Добра светлина = по-добри резултати",
      tip_angles: "Снимай от няколко ъгъла",
      tip_defects: "Не крий драскотините — купувачите ценят честността",
      pro_tip_label: "Полезен съвет",
      pro_tip_body: "Свържи OLX и следващата ти обява литва 5 пъти по-бързо.",
      final_cta_h2: "Искаш ли да продаваш по-бързо?",
      final_cta_sub: "Готово преди кафето да изстине.",
      footer_tagline: "От снимка до готова обява.",
      footer_privacy: "Политика за поверителност",
      footer_terms: "Условия за ползване",
      footer_support: "Поддръжка",
      footer_copyright: "© 2026 SellSnap. Всички права запазени.",
    },
    kk: {
      page_title: "SellSnap — Түсір. AI жазады. OLX-ке шығады.",
      page_description: "Суретті сал, хабарландыруды ал. AI тақырыпты, сипаттаманы және бағаны жазады — OLX-ке бір түртіп жариялайсың.",
      theme_system_label: "Жүйелік",
      theme_light_label: "Ашық",
      theme_dark_label: "Қараңғы",
      hero_h1: "Түсір. AI жазады. OLX-ке шығады.",
      hero_sub: "Фото салдың — хабарландыру дайын. Мәтінін AI өзі жазады.",
      hero_markets: "Бастау тегін · OLX-пен Украинада, Польшада, Румынияда, Қазақстанда, Болгарияда және Португалияда жұмыс істейді",
      store_apple_eyebrow: "Жүктеп ал",
      store_apple_name: "App Store",
      store_google_eyebrow: "Жүктеп ал",
      store_google_name: "Google Play",
      mock_step_1_title: "Түсіріп ал",
      mock_step_2_title: "Хабарландыруың дайындалуда…",
      mock_step_2_sub: "AI өз ісін істеп жатыр…",
      mock_step_3_title: "Жарияланды! 🎉",
      mock_step_3_sub: "Хабарландыруың OLX-те жарияланды.",
      how_it_works: "Қалай жұмыс істейді",
      onboarding_step1_title: "Түсіріп ал 📸",
      onboarding_step1_subtitle: "Бағытта, түсір, болды. Не сатқың келсе де — қалғанын біз жасаймыз.",
      onboarding_step2_title: "Мәтінді AI жазады ✍️",
      onboarding_step2_subtitle: "Тақырып, сипаттама және әділ баға — кофең суымай дайын болады.",
      onboarding_step3_title: "Бір түртіп жариялау 🚀",
      onboarding_step3_subtitle: "Бір түртсең — хабарландыруың OLX-те. Енді оны сатып алушылар көреді.",
      why_sellsnap: "Неге SellSnap",
      feature_publish_title: "OLX-ке тікелей жариялау — көшіріп қоюдың қажеті жоқ",
      feature_publish_desc: "OLX аккаунтыңды қос — бір түртсең, хабарландыруың бірден сонда жарияланады.",
      feature_manage_title: "Жарияланғаннан кейін толық бақылау",
      feature_manage_desc: "Өңде, ұзарт, тоқтата тұр немесе жой. Қаралым мен нөміріңді көргендер саны да қолданбаның өзінде көрінеді.",
      feature_price_title: "AI ұсынған әділ баға",
      feature_price_desc: "AI затыңның нақты сатылатын баға ауқымын ұсынады — болжаудың қажеті жоқ.",
      feature_accounts_title: "Бірнеше OLX аккаунтын басқар",
      feature_accounts_desc: "3-ке дейін аккаунт қос және белсендісін бір түртумен ауыстыр — жеке және бизнес аккаунтқа ыңғайлы.",
      feature_messages_title: "Сатып алушыларға қолданбада жауап бер",
      feature_messages_desc: "OLX хабарламаларын оқып, жауап бер — AI жауап ұсынады және алаяқтық туралы ескертеді.",
      feature_guest_title: "Аккаунтсыз қолданып көр",
      feature_guest_desc: "Хабарландыруды жаса да, мәтінді көшір — OLX-ке өзің қойсаң да болады.",
      tips_for_better_photos: "Фото кеңестері 📷",
      tip_lighting: "Жақсы жарық = жақсы нәтиже",
      tip_angles: "Бірнеше бұрыштан түсір",
      tip_defects: "Сызаттарды жасырма — сатып алушылар адалдықты бағалайды",
      pro_tip_label: "Пайдалы кеңес",
      pro_tip_body: "OLX-ті қос — келесі хабарландыруың 5 есе жылдам жарияланады.",
      final_cta_h2: "Жылдам сатуға дайынсың ба?",
      final_cta_sub: "Кофең суымай дайын болады.",
      footer_tagline: "Суретті сал, хабарландыруды ал.",
      footer_privacy: "Құпиялылық саясаты",
      footer_terms: "Пайдалану шарттары",
      footer_support: "Қолдау",
      footer_copyright: "© 2026 SellSnap. Барлық құқықтар қорғалған.",
    },
    pl: {
      page_title: "SellSnap — Zrób zdjęcie. AI pisze. OLX publikuje.",
      page_description: "Wrzucasz zdjęcie, dostajesz ogłoszenie. AI pisze tytuł, opis i cenę — Ty publikujesz na OLX jednym dotknięciem.",
      theme_system_label: "System",
      theme_light_label: "Jasny",
      theme_dark_label: "Ciemny",
      hero_h1: "Zrób zdjęcie. AI pisze. OLX publikuje.",
      hero_sub: "Wrzuć zdjęcie, dostań ogłoszenie — AI robi resztę.",
      hero_markets: "Na start za darmo · działa z OLX w Ukrainie, Polsce, Rumunii, Kazachstanie, Bułgarii i Portugalii",
      store_apple_eyebrow: "Pobierz w",
      store_apple_name: "App Store",
      store_google_eyebrow: "Pobierz z",
      store_google_name: "Google Play",
      mock_step_1_title: "Zrób zdjęcie",
      mock_step_2_title: "Przygotowujemy Twoje ogłoszenie…",
      mock_step_2_sub: "AI robi swoje…",
      mock_step_3_title: "Opublikowano! 🎉",
      mock_step_3_sub: "Twoje ogłoszenie jest już na OLX.",
      how_it_works: "Jak to działa",
      onboarding_step1_title: "Zrób zdjęcie 📸",
      onboarding_step1_subtitle: "Wyceluj, zrób zdjęcie, gotowe. Cokolwiek chcesz sprzedać — zajmiemy się resztą.",
      onboarding_step2_title: "AI pisze za Ciebie ✍️",
      onboarding_step2_subtitle: "Tytuł, opis i uczciwa cena — gotowe, zanim kawa ostygnie.",
      onboarding_step3_title: "Opublikuj jednym dotknięciem 🚀",
      onboarding_step3_subtitle: "Jedno dotknięcie i jesteś na OLX. Niech kupujący poznają Twoje skarby.",
      why_sellsnap: "Dlaczego SellSnap",
      feature_publish_title: "Publikuj prosto na OLX — bez kopiowania",
      feature_publish_desc: "Połącz konto OLX, a Twoje ogłoszenie poleci tam jednym dotknięciem.",
      feature_manage_title: "Pełna kontrola po publikacji",
      feature_manage_desc: "Edytuj, przedłuż, wstrzymaj albo usuń — do tego wyświetlenia ogłoszenia i numeru telefonu, prosto w aplikacji.",
      feature_price_title: "Uczciwa cena od AI",
      feature_price_desc: "AI podpowiada widełki cenowe, w których Twoja rzecz naprawdę się sprzeda — bez zgadywania.",
      feature_accounts_title: "Prowadź więcej niż jedno konto OLX",
      feature_accounts_desc: "Połącz do 3 kont i przełączaj aktywne jednym dotknięciem — przydatne, gdy masz konto prywatne i firmowe.",
      feature_messages_title: "Odpowiadaj kupującym w aplikacji",
      feature_messages_desc: "Czytaj wiadomości z OLX i odpowiadaj na nie — z podpowiedziami odpowiedzi od AI i ostrzeżeniami przed oszustwami.",
      feature_guest_title: "Wypróbuj bez konta",
      feature_guest_desc: "Stwórz ogłoszenie i skopiuj tekst — możesz też wkleić go na OLX samodzielnie.",
      tips_for_better_photos: "Wskazówki foto 📷",
      tip_lighting: "Dobre światło = lepsze wyniki",
      tip_angles: "Fotografuj z kilku kątów",
      tip_defects: "Nie ukrywaj zarysowań — kupujący cenią szczerość",
      pro_tip_label: "Wskazówka",
      pro_tip_body: "Połącz OLX, a Twoje następne ogłoszenie poleci 5 razy szybciej.",
      final_cta_h2: "Czas sprzedawać szybciej?",
      final_cta_sub: "Gotowe, zanim kawa ostygnie.",
      footer_tagline: "Wrzucasz zdjęcie, dostajesz ogłoszenie.",
      footer_privacy: "Polityka prywatności",
      footer_terms: "Regulamin",
      footer_support: "Pomoc",
      footer_copyright: "© 2026 SellSnap. Wszelkie prawa zastrzeżone.",
    },
    pt: {
      page_title: "SellSnap — Fotografe. A IA escreve. O OLX recebe.",
      page_description: "Uma foto e pronto. A IA escreve o título, a descrição e o preço — publique no OLX num só toque.",
      theme_system_label: "Sistema",
      theme_light_label: "Claro",
      theme_dark_label: "Escuro",
      hero_h1: "Fotografe. A IA escreve. O OLX recebe.",
      hero_sub: "Uma foto e pronto — a IA trata da escrita.",
      hero_markets: "Comece grátis · funciona com o OLX na Ucrânia, na Polónia, na Roménia, no Cazaquistão, na Bulgária e em Portugal",
      store_apple_eyebrow: "Disponível na",
      store_apple_name: "App Store",
      store_google_eyebrow: "Disponível no",
      store_google_name: "Google Play",
      mock_step_1_title: "Fotografe",
      mock_step_2_title: "A preparar o seu anúncio…",
      mock_step_2_sub: "A IA está a tratar disso…",
      mock_step_3_title: "Publicado! 🎉",
      mock_step_3_sub: "O seu anúncio já está no OLX.",
      how_it_works: "Como funciona",
      onboarding_step1_title: "Fotografe 📸",
      onboarding_step1_subtitle: "Aponte, fotografe, pronto. Seja o que for que queira vender — nós tratamos do resto.",
      onboarding_step2_title: "A IA escreve por si ✍️",
      onboarding_step2_subtitle: "Um título, uma descrição e um preço justo — prontos antes de o café arrefecer.",
      onboarding_step3_title: "Publique num toque 🚀",
      onboarding_step3_subtitle: "Um toque e está no OLX. Compradores, conheçam os seus artigos.",
      why_sellsnap: "Porquê o SellSnap",
      feature_publish_title: "Publique diretamente no OLX — sem copiar e colar",
      feature_publish_desc: "Ligue a sua conta OLX e o seu anúncio segue diretamente para lá num só toque.",
      feature_manage_title: "Controlo total depois de publicar",
      feature_manage_desc: "Edite, prolongue, retire ou elimine — e veja as visualizações do anúncio e do telefone, tudo na app.",
      feature_price_title: "Um preço justo, sugerido pela IA",
      feature_price_desc: "A IA sugere o intervalo de preços a que o seu artigo realmente se vende — sem adivinhar.",
      feature_accounts_title: "Faça a gestão de mais do que uma conta OLX",
      feature_accounts_desc: "Ligue até 3 contas e mude a conta ativa num toque — ideal para uma conta pessoal e uma profissional.",
      feature_messages_title: "Responda aos compradores na app",
      feature_messages_desc: "Leia e responda às mensagens do OLX, com sugestões de resposta da IA e avisos de burla.",
      feature_guest_title: "Experimente sem criar conta",
      feature_guest_desc: "Crie o anúncio e copie o texto — também pode colá-lo no OLX manualmente.",
      tips_for_better_photos: "Dicas de fotografia 📷",
      tip_lighting: "Boa luz = melhores resultados",
      tip_angles: "Fotografe de vários ângulos",
      tip_defects: "Não esconda os arranhões — os compradores adoram honestidade",
      pro_tip_label: "Dica",
      pro_tip_body: "Ligue a conta OLX e o seu próximo anúncio sai 5× mais rápido.",
      final_cta_h2: "Pronto para vender mais rápido?",
      final_cta_sub: "Feito antes de o café arrefecer.",
      footer_tagline: "Uma foto e pronto.",
      footer_privacy: "Política de Privacidade",
      footer_terms: "Termos de Serviço",
      footer_support: "Suporte",
      footer_copyright: "© 2026 SellSnap. Todos os direitos reservados.",
    },
    ro: {
      page_title: "SellSnap — Fotografiază. AI scrie. OLX publică.",
      page_description: "Faci o poză, primești un anunț. AI scrie titlul, descrierea și prețul — tu publici pe OLX dintr-o atingere.",
      theme_system_label: "Sistem",
      theme_light_label: "Luminoasă",
      theme_dark_label: "Întunecată",
      hero_h1: "Fotografiază. AI scrie. OLX publică.",
      hero_sub: "Faci o poză, primești un anunț — AI scrie tot.",
      hero_markets: "Începi gratuit · funcționează cu OLX în Ucraina, Polonia, România, Kazahstan, Bulgaria și Portugalia",
      store_apple_eyebrow: "Descarcă din",
      store_apple_name: "App Store",
      store_google_eyebrow: "Descarcă din",
      store_google_name: "Google Play",
      mock_step_1_title: "Fotografiază",
      mock_step_2_title: "Îți pregătim anunțul…",
      mock_step_2_sub: "AI își face treaba…",
      mock_step_3_title: "Publicat! 🎉",
      mock_step_3_sub: "Anunțul tău e pe OLX.",
      how_it_works: "Cum funcționează",
      onboarding_step1_title: "Fotografiază 📸",
      onboarding_step1_subtitle: "Îndreaptă camera, fotografiază, gata. Orice vrei să vinzi — ne ocupăm noi de restul.",
      onboarding_step2_title: "AI scrie pentru tine ✍️",
      onboarding_step2_subtitle: "Un titlu, o descriere și un preț corect — gata înainte să se răcească cafeaua.",
      onboarding_step3_title: "Publică dintr-o atingere 🚀",
      onboarding_step3_subtitle: "O atingere și anunțul tău e pe OLX, în fața cumpărătorilor.",
      why_sellsnap: "De ce SellSnap",
      feature_publish_title: "Publică direct pe OLX — fără copy-paste",
      feature_publish_desc: "Conectează-ți contul OLX și anunțul zboară direct acolo dintr-o atingere.",
      feature_manage_title: "Control total după publicare",
      feature_manage_desc: "Editează, prelungește, retrage sau șterge — și vezi vizualizările și afișările numărului de telefon, direct din aplicație.",
      feature_price_title: "Preț corect, sugerat de AI",
      feature_price_desc: "AI îți sugerează intervalul de preț la care chiar se vinde produsul tău — fără presupuneri.",
      feature_accounts_title: "Administrează mai multe conturi OLX",
      feature_accounts_desc: "Conectează până la 3 conturi și schimbă-l pe cel activ dintr-o atingere — util pentru un cont personal și unul de firmă.",
      feature_messages_title: "Răspunde cumpărătorilor din aplicație",
      feature_messages_desc: "Citește și răspunde la mesajele de pe OLX, cu sugestii de răspuns de la AI și avertismente despre înșelătorii.",
      feature_guest_title: "Încearcă fără cont",
      feature_guest_desc: "Creează anunțul și copiază textul — merge și să-l lipești chiar tu pe OLX.",
      tips_for_better_photos: "Sfaturi foto 📷",
      tip_lighting: "Lumină bună = rezultate mai bune",
      tip_angles: "Fotografiază din mai multe unghiuri",
      tip_defects: "Nu ascunde zgârieturile — cumpărătorii apreciază sinceritatea",
      pro_tip_label: "Sfat pro",
      pro_tip_body: "Conectează OLX și următorul tău anunț zboară de 5 ori mai repede.",
      final_cta_h2: "Gata să vinzi mai repede?",
      final_cta_sub: "Gata înainte să se răcească cafeaua.",
      footer_tagline: "Faci o poză, primești un anunț.",
      footer_privacy: "Politica de confidențialitate",
      footer_terms: "Termeni și condiții",
      footer_support: "Suport",
      footer_copyright: "© 2026 SellSnap. Toate drepturile rezervate.",
    },
  };

  function detectInitialLang() {
    const fromQuery = new URLSearchParams(window.location.search).get("lang");
    if (fromQuery && SUPPORTED_LANGS.includes(fromQuery)) return fromQuery;
    const stored = localStorage.getItem(LANG_KEY);
    if (stored && SUPPORTED_LANGS.includes(stored)) return stored;
    const nav = (navigator.language || "en").toLowerCase().slice(0, 2);
    return SUPPORTED_LANGS.includes(nav) ? nav : "en";
  }

  function applyLang(lang) {
    if (!SUPPORTED_LANGS.includes(lang)) lang = "en";
    document.documentElement.lang = lang;
    document.documentElement.dataset.lang = lang;
    const dict = I18N[lang];
    document.querySelectorAll("[data-i18n]").forEach((el) => {
      const key = el.dataset.i18n;
      if (dict[key] == null) return;
      let text = dict[key];
      if (el.hasAttribute("data-strip-emoji")) text = text.replace(EMOJI_TAIL, "");
      if (el.hasAttribute("data-split-sentences")) renderSentences(el, text);
      else el.textContent = text;
    });
    document.querySelectorAll("[data-i18n-attr]").forEach((el) => {
      // Format: "attrName:key;attrName:key"
      el.dataset.i18nAttr.split(";").forEach((pair) => {
        const [attr, key] = pair.split(":").map((s) => s.trim());
        if (attr && key && dict[key] != null) el.setAttribute(attr, dict[key]);
      });
    });
    document.querySelectorAll('a[href^="https://apps.apple.com/"]').forEach((link) => {
      // Keeps any ?ct= post code; Apple's redirect to the full product URL keeps it too.
      link.href = link.getAttribute("href").replace(APP_STORE_PATH, "https://apps.apple.com/" + APP_STORE_COUNTRY[lang] + "/app/id6776001373");
    });
    document.querySelectorAll("[data-mock-price]").forEach((el) => { el.textContent = MOCK_PRICE[lang]; });
    document.title = dict.page_title;
    const meta = document.querySelector('meta[name="description"]');
    if (meta) meta.setAttribute("content", dict.page_description);
    const langSelect = document.querySelector("[data-lang-select]");
    if (langSelect) langSelect.value = lang;
    localStorage.setItem(LANG_KEY, lang);
  }

  // The mock listing's price, in the currency of each language's OLX market.
  const MOCK_PRICE = { uk: "3 500 ₴", en: "€90", bg: "90 €", kk: "45 000 ₸", pl: "350 zł", pt: "90 €", ro: "450 lei" };

  // App Store country per language. The app is not on the US storefront, so en uses the Ukrainian
  // one. On iOS the App Store app shows the visitor's own storefront anyway; this matters for the
  // web page a desktop browser opens.
  const APP_STORE_COUNTRY = { uk: "ua", en: "ua", bg: "bg", kk: "kz", pl: "pl", pt: "pt", ro: "ro" };
  const APP_STORE_PATH = /^https:\/\/apps\.apple\.com\/[a-z]{2}\/app\/[^?]*/;

  // Display headings drop the trailing emoji; the copy itself stays as in the app.
  const EMOJI_TAIL = /\s*[\p{Extended_Pictographic}\uFE0F\u200D]+$/u;

  // The hero headline is three short sentences: one line each, the middle one accented.
  function renderSentences(el, text) {
    const parts = text.split(/(?<=\.)\s+/);
    el.textContent = "";
    parts.forEach((part, i) => {
      const line = document.createElement("span");
      line.className = parts.length === 3 && i === 1 ? "line accent" : "line";
      line.textContent = part;
      el.appendChild(line);
    });
  }

  function applyTheme(theme) {
    const valid = ["system", "light", "dark"];
    if (!valid.includes(theme)) theme = "system";
    if (theme === "system") {
      delete document.documentElement.dataset.theme;
    } else {
      document.documentElement.dataset.theme = theme;
    }
    document.querySelectorAll("[data-set-theme]").forEach((btn) => {
      btn.setAttribute("aria-pressed", btn.dataset.setTheme === theme ? "true" : "false");
    });
    localStorage.setItem(THEME_KEY, theme);
  }

  function report(p, e) {
    const body = JSON.stringify({ p: p, e: e });
    try {
      // A string body goes out as text/plain, so the browser sends no CORS preflight.
      if (navigator.sendBeacon && navigator.sendBeacon(CLICK_URL, body)) return;
      fetch(CLICK_URL, { method: "POST", body: body, keepalive: true }).catch(() => {});
    } catch (err) {
      // Counting a visit must never break the page.
    }
  }

  function withQuery(url, param) {
    return url + (url.indexOf("?") === -1 ? "?" : "&") + param;
  }

  // A post's link carries its code as ?p=. With a valid code, the store links pass it on to
  // Google Play (install referrer) and the App Store (campaign token), and the visit and each
  // store tap are reported. Without one, the page is unchanged. No cookie or storage is used.
  function setupAttribution() {
    const p = new URLSearchParams(window.location.search).get("p");
    if (!p || !POST_CODE.test(p)) return;

    const referrer = "utm_source=threads&utm_medium=social&utm_campaign=" + p.slice(0, 2) + "&utm_content=" + p;
    const stores = [
      { selector: 'a[href^="https://play.google.com/"]', event: "play", param: "referrer=" + encodeURIComponent(referrer) },
      { selector: 'a[href^="https://apps.apple.com/"]', event: "appstore", param: "ct=" + p },
    ];
    stores.forEach((store) => {
      document.querySelectorAll(store.selector).forEach((link) => {
        link.setAttribute("href", withQuery(link.getAttribute("href"), store.param));
        // The beacon is queued before navigation and survives it, so the click is not prevented.
        link.addEventListener("click", () => report(p, store.event));
        link.addEventListener("auxclick", (ev) => { if (ev.button === 1) report(p, store.event); });
      });
    });
    report(p, "view");
  }

  // The "How it works" section is pinned while it scrolls; its progress picks the step.
  function setupStory() {
    const story = document.querySelector("[data-story]");
    if (!story) return;
    const segs = story.querySelectorAll("[data-seg]");
    const steps = segs.length;
    let ticking = false;

    function update() {
      ticking = false;
      const rect = story.getBoundingClientRect();
      const range = story.offsetHeight - window.innerHeight;
      const progress = range > 0 ? Math.min(1, Math.max(0, -rect.top / range)) : 0;
      const step = Math.min(steps - 1, Math.floor(progress * steps));
      if (story.dataset.step !== String(step)) story.dataset.step = String(step);
      segs.forEach((seg, i) => {
        const fill = Math.min(1, Math.max(0, progress * steps - i));
        seg.style.setProperty("--fill", fill.toFixed(3));
        seg.classList.toggle("active", i === step);
      });
    }

    function onScroll() {
      if (!ticking) {
        ticking = true;
        requestAnimationFrame(update);
      }
    }

    const device = story.querySelector(".story-device");
    const phone = story.querySelector(".phone");
    function fitPhone() {
      const scale = Math.min(1, 0.96 * device.clientHeight / phone.offsetHeight, device.clientWidth / phone.offsetWidth);
      phone.style.setProperty("--phone-scale", scale.toFixed(3));
    }

    window.addEventListener("scroll", onScroll, { passive: true });
    window.addEventListener("resize", () => { fitPhone(); onScroll(); });
    fitPhone();
    update();
  }

  function setupMotion() {
    const topbar = document.querySelector("[data-topbar]");
    const parallax = document.querySelector("[data-parallax]");
    const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

    function onScroll() {
      const y = window.scrollY;
      if (topbar) topbar.classList.toggle("scrolled", y > 12);
      if (parallax && !reduceMotion && y < window.innerHeight) {
        parallax.style.setProperty("--parallax", (y * 0.25).toFixed(1) + "px");
      }
    }
    window.addEventListener("scroll", onScroll, { passive: true });
    onScroll();

    const reveals = document.querySelectorAll(".reveal");
    if ("IntersectionObserver" in window) {
      const io = new IntersectionObserver((entries) => {
        entries.forEach((entry) => {
          if (!entry.isIntersecting) return;
          entry.target.classList.add("in");
          io.unobserve(entry.target);
        });
      }, { rootMargin: "0px 0px -8% 0px" });
      reveals.forEach((el) => {
        const siblings = Array.from(el.parentElement.children).filter((c) => c.classList.contains("reveal"));
        el.style.setProperty("--delay", (siblings.indexOf(el) * 0.08).toFixed(2) + "s");
        io.observe(el);
      });
    } else {
      reveals.forEach((el) => el.classList.add("in"));
    }

    document.querySelectorAll(".feature-card").forEach((card) => {
      card.addEventListener("pointermove", (ev) => {
        const r = card.getBoundingClientRect();
        card.style.setProperty("--mx", (ev.clientX - r.left) + "px");
        card.style.setProperty("--my", (ev.clientY - r.top) + "px");
      });
    });
  }

  function init() {
    setupAttribution();
    setupStory();
    setupMotion();
    applyLang(detectInitialLang());
    applyTheme(localStorage.getItem(THEME_KEY) || "system");
    const langSelect = document.querySelector("[data-lang-select]");
    if (langSelect) {
      langSelect.addEventListener("change", () => applyLang(langSelect.value));
    }
    document.querySelectorAll("[data-set-theme]").forEach((btn) => {
      btn.addEventListener("click", () => applyTheme(btn.dataset.setTheme));
    });
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", init);
  } else {
    init();
  }
})();
