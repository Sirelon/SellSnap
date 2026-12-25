# SellSnap — Store listing text (App Store + Google Play)

Copy-paste text for every listing field. The app ships 8 in-app languages, but this doc
only has 7 sections — russian shares Ukrainian's in-app UI and has no separate store
listing (see the "No russian store listing" note below). Written for SellSnap 4.6 (build 28).

The per-language **What's New** blocks below match what's pushed to the stores automatically from `.claude/tmp/release-metadata/` (gitignored, regenerated fresh each release): Android reads `android/<locale>/changelogs/<version_code>.txt`, iOS reads `ios/<locale>/release_notes.txt` (App Store) and the same file feeds TestFlight's localized build info. The `sellsnap-release` skill regenerates both those files and this section on every release.

## Field limits cheat-sheet

| Field | App Store | Google Play |
| --- | --- | --- |
| App name / Title | 30 chars | 30 chars |
| Subtitle | 30 chars | — |
| Promotional text | 170 chars | — |
| Short description | — | 80 chars |
| Keywords | 100 chars (comma-separated, no spaces) | — (Play indexes the description) |
| Description | 4000 chars | 4000 chars |
| What's New / Release notes | 4000 chars | 500 chars |

The **Description** and **What's New** blocks below are shared — paste the same text into both stores.

Notes before you paste:

- **No emoji anywhere** — App Store Connect rejects emoji in metadata fields ("This field contains one or more invalid characters"). All blocks below are emoji-free. If a subtitle is rejected for the same reason, the `→` arrow is the culprit — replace it with a comma or "=".
- **App Store Connect has no Bulgarian or Kazakh localization.** Use the bg/kk sections for Google Play only; on the App Store those users see your primary (English) listing.
- **"OLX" in the name/subtitle is a trademark risk.** The name below avoids it; the subtitle and keywords use it, which is common practice but could be challenged in review. If Apple/Google object, drop it from the subtitle first.
- **Kazakh is machine-of-mine quality** — I'd have a native speaker skim it before shipping. Kazakhstan (OLX.kz) is a live market in the app.
- **No russian *store listing*.** By product decision, neither store gets russian marketing copy or release notes — don't add a russian section back to this doc. This doesn't apply to the in-app UI: `values-ru/strings.xml` still exists as a byte-identical copy of `values-uk`, so russian-locale devices see Ukrainian rather than falling back to English (see `.claude/agents/localize.md`).

---

## 1. English (primary / fallback)

**App name / Play title** (26): `SellSnap: AI Listing Maker`
**Subtitle** (25): `Photo in, OLX listing out`
**Promotional text** (134): Snap a photo and SellSnap writes the title, description, and price — then publishes straight to OLX. Selling has never been this fast.
**Play short description** (70): Snap a photo — AI writes your OLX listing and publishes it in one tap.
**Keywords** (87): `olx,sell,listing,ad,secondhand,resale,ai,camera,price,marketplace,declutter,classifieds`

**Description:**

```
Got stuff to sell? Snap it. We'll list it.

SellSnap turns a photo into a ready-to-publish OLX listing. Point your camera at anything — the AI writes the title and description and suggests a fair price. Review, tweak what you like, and publish to OLX in one tap.

HOW IT WORKS
1. Snap it — add 1–8 photos of the thing you're selling.
2. AI does the writing — title, description, and a fair price, ready before your coffee cools.
3. Publish in a tap — your listing goes straight to OLX. Buyers, meet your stuff.

WHY SELLSNAP
• No blank-page struggle — the AI writes the whole listing
• Smart price suggestions with a realistic range
• Post straight to OLX — no copy-paste
• Automatic category suggestions and detail fields
• All your OLX ads in one tidy spot
• Read and answer buyer messages in the app, with AI reply suggestions and scam warnings
• Add an optional hint (brand, size, condition) for even sharper results
• Light and dark themes

WORKS WHERE YOU SELL
SellSnap supports OLX in Ukraine, Poland, Romania, Bulgaria, Portugal, and Kazakhstan. Pick your country and listings come out in the right language and currency.

TRY IT WITHOUT AN ACCOUNT
No OLX account? Use guest mode: build the ad, then copy the title, description, and price and paste them into OLX yourself. Connect OLX later to publish in one tap.

YOUR DATA, YOUR CALL
Analytics are off by default and never include your photos or listing content. You can delete your local data anytime — straight from Settings.

From snap to live on OLX in about a minute. Download SellSnap and turn your clutter into cash.

SellSnap is an independent app and is not affiliated with or endorsed by OLX. Publishing requires an OLX account.
```

**What's New (v4.6):**

```
SellSnap 4.6 — Easier to check, easier to share

• When AI isn't sure about a detail, SellSnap points it out, so you can check it before you publish
• After you publish, SellSnap makes a picture with your photo and price, ready for your stories
• Connecting your OLX account is now more reliable. If it didn't work for you before, give it another try. Sorry for the trouble!
```

---

## 2. Ukrainian (uk / uk-UA)

**App name / Play title** (23): `SellSnap: AI-оголошення`
**Subtitle** (28): `Фото → готове оголошення OLX`
**Promotional text** (~128): Зробіть фото — SellSnap напише назву, опис і ціну, а потім опублікує оголошення на OLX. Продавати ще ніколи не було так швидко.
**Play short description** (~72): Зробіть фото — AI напише оголошення для OLX і опублікує його в один тап.
**Keywords** (~77): `olx,продати,оголошення,ai,фото,ціна,продаж,барахолка,вживані,речі,маркетплейс`

**Description:**

```
Є що продати? Сфотографуйте — ми створимо оголошення.

SellSnap перетворює фото на готове оголошення для OLX. Наведіть камеру на будь-яку річ — AI напише назву й опис і запропонує чесну ціну. Перегляньте, підправте за бажанням і опублікуйте на OLX одним тапом.

ЯК ЦЕ ПРАЦЮЄ
1. Сфотографуйте — додайте від 1 до 8 фото речі, яку продаєте.
2. AI пише текст — назва, опис і чесна ціна будуть готові, поки холоне ваша кава.
3. Опублікуйте одним тапом — оголошення одразу з'являється на OLX.

ЧОМУ SELLSNAP
• Жодних мук із чистим аркушем — AI пише все оголошення за вас
• Розумні підказки ціни з реалістичним діапазоном
• Публікація прямо на OLX — без копіювання
• Автоматичний підбір категорії та полів з деталями
• Усі ваші оголошення OLX в одному місці
• Читайте й відповідайте на повідомлення покупців просто в застосунку — з підказками відповідей від AI та попередженнями про шахрайство
• Додайте підказку для AI (бренд, розмір, стан) — і результат буде ще точнішим
• Світла та темна теми

ПРАЦЮЄ ТАМ, ДЕ ВИ ПРОДАЄТЕ
SellSnap підтримує OLX в Україні, Польщі, Румунії, Болгарії, Португалії та Казахстані. Оберіть країну — і оголошення створюватимуться потрібною мовою та у місцевій валюті.

СПРОБУЙТЕ БЕЗ АКАУНТА
Немає акаунта OLX? Скористайтеся гостьовим режимом: створіть оголошення, скопіюйте назву, опис і ціну та вставте їх на OLX самостійно. Підключіть OLX пізніше, щоб публікувати одним тапом.

ВАШІ ДАНІ — ВАШЕ РІШЕННЯ
Аналітика вимкнена за замовчуванням і ніколи не включає ваші фото чи текст оголошень. Локальні дані можна видалити будь-коли — просто в налаштуваннях.

Від фото до опублікованого оголошення на OLX — близько хвилини. Завантажуйте SellSnap і перетворюйте зайві речі на гроші.

SellSnap — незалежний застосунок: він не пов'язаний з OLX і не схвалений ним. Для публікації потрібен акаунт OLX.
```

**What's New (v4.6):**

```
SellSnap 4.6 — легше перевірити, легше поділитися

• Коли AI не впевнений у якійсь деталі, SellSnap позначає її, щоб ви перевірили перед публікацією
• Після публікації SellSnap робить картинку з вашим фото та ціною, готову для сторіс
• Тепер акаунт OLX підключається надійніше. Якщо раніше не виходило, спробуйте ще раз. Вибачте за незручності!
```

---

## 3. Polish (pl / pl-PL)

**App name / Play title** (25): `SellSnap: ogłoszenia z AI`
**Subtitle** (27): `Zdjęcie → gotowe ogłoszenie`
**Promotional text** (~138): Zrób zdjęcie — SellSnap napisze tytuł, opis i cenę, a potem opublikuje ogłoszenie na OLX. Sprzedawanie jeszcze nigdy nie było tak szybkie.
**Play short description** (79): Zrób zdjęcie — AI napisze ogłoszenie na OLX i opublikuje je jednym dotknięciem.
**Keywords** (~75): `olx,sprzedaj,ogłoszenie,ai,zdjęcie,cena,sprzedaż,używane,rzeczy,ogłoszenia`

**Description:**

```
Masz coś do sprzedania? Zrób zdjęcie — my przygotujemy ogłoszenie.

SellSnap zamienia zdjęcie w gotowe ogłoszenie na OLX. Wyceluj aparat w dowolną rzecz — AI napisze tytuł i opis oraz zaproponuje uczciwą cenę. Przejrzyj, popraw, co chcesz, i opublikuj na OLX jednym dotknięciem.

JAK TO DZIAŁA
1. Zrób zdjęcie — dodaj od 1 do 8 zdjęć rzeczy, którą sprzedajesz.
2. AI pisze tekst — tytuł, opis i uczciwa cena będą gotowe, zanim wystygnie Twoja kawa.
3. Opublikuj jednym dotknięciem — ogłoszenie trafia prosto na OLX.

DLACZEGO SELLSNAP
• Koniec walki z pustą kartką — AI pisze całe ogłoszenie za Ciebie
• Inteligentne podpowiedzi cen z realistycznym przedziałem
• Publikacja prosto na OLX — bez kopiowania
• Automatyczne podpowiedzi kategorii i pól ze szczegółami
• Wszystkie Twoje ogłoszenia OLX w jednym miejscu
• Czytaj wiadomości od kupujących i odpowiadaj na nie w aplikacji — z podpowiedziami odpowiedzi od AI i ostrzeżeniami przed oszustwami
• Dodaj wskazówkę dla AI (marka, rozmiar, stan) — wynik będzie jeszcze trafniejszy
• Jasny i ciemny motyw

DZIAŁA TAM, GDZIE SPRZEDAJESZ
SellSnap obsługuje OLX w Polsce, Ukrainie, Rumunii, Bułgarii, Portugalii i Kazachstanie. Wybierz kraj, a ogłoszenia powstaną we właściwym języku i lokalnej walucie.

WYPRÓBUJ BEZ KONTA
Nie masz konta OLX? Skorzystaj z trybu gościa: przygotuj ogłoszenie, skopiuj tytuł, opis i cenę i wklej je na OLX samodzielnie. Połącz konto OLX później, aby publikować jednym dotknięciem.

TWOJE DANE — TWOJA DECYZJA
Analityka jest domyślnie wyłączona i nigdy nie obejmuje Twoich zdjęć ani treści ogłoszeń. Dane lokalne możesz usunąć w każdej chwili — prosto z ustawień.

Od zdjęcia do ogłoszenia na OLX w około minutę. Pobierz SellSnap i zamień nieużywane rzeczy w gotówkę.

SellSnap to niezależna aplikacja. Nie jest powiązana z OLX ani przez OLX wspierana. Do publikacji wymagane jest konto OLX.
```

**What's New (v4.6):**

```
SellSnap 4.6 — łatwiej sprawdzić, łatwiej udostępnić

• Gdy AI nie ma pewności co do jakiegoś szczegółu, SellSnap go zaznacza. Zerknij na niego przed publikacją
• Po publikacji SellSnap tworzy grafikę z Twoim zdjęciem i ceną, gotową do wrzucenia w relację
• Łączenie konta OLX działa teraz pewniej. Jeśli wcześniej się nie udało, spróbuj jeszcze raz. Przepraszamy za utrudnienia!
```

---

## 4. Romanian (ro / ro-RO)

**App name / Play title** (24): `SellSnap: anunțuri cu AI`
**Subtitle** (29): `Poză → anunț gata de publicat`
**Promotional text** (~136): Fă o poză — SellSnap scrie titlul, descrierea și prețul, apoi publică anunțul direct pe OLX. Vânzarea n-a fost niciodată atât de rapidă.
**Play short description** (~71): Fă o poză — AI scrie anunțul pentru OLX și îl publică dintr-o atingere.
**Keywords** (~65): `olx,vinde,anunț,ai,poză,preț,vânzare,second hand,lucruri,anunțuri`

**Description:**

```
Ai ceva de vândut? Fă o poză — noi pregătim anunțul.

SellSnap transformă o poză într-un anunț gata de publicat pe OLX. Îndreaptă camera spre orice lucru — AI scrie titlul și descrierea și propune un preț corect. Verifică, ajustează ce vrei și publică pe OLX dintr-o atingere.

CUM FUNCȚIONEAZĂ
1. Fă o poză — adaugă 1–8 poze cu lucrul pe care îl vinzi.
2. AI scrie textul — titlul, descrierea și un preț corect sunt gata înainte să ți se răcească cafeaua.
3. Publică dintr-o atingere — anunțul ajunge direct pe OLX.

DE CE SELLSNAP
• Fără chinul paginii goale — AI scrie tot anunțul pentru tine
• Sugestii inteligente de preț, cu un interval realist
• Publicare direct pe OLX — fără copy-paste
• Sugestii automate de categorie și câmpuri cu detalii
• Toate anunțurile tale OLX într-un singur loc
• Citește și răspunde la mesajele cumpărătorilor direct în aplicație, cu sugestii de răspuns de la AI și avertismente despre înșelătorii
• Adaugă un indiciu pentru AI (marcă, mărime, stare) — rezultatul va fi și mai precis
• Temă luminoasă și întunecată

FUNCȚIONEAZĂ ACOLO UNDE VINZI
SellSnap funcționează cu OLX în România, Ucraina, Polonia, Bulgaria, Portugalia și Kazahstan. Alege țara, iar anunțurile sunt generate în limba potrivită și în moneda locală.

ÎNCEARCĂ FĂRĂ CONT
Nu ai cont OLX? Folosește modul de oaspete: creează anunțul, copiază titlul, descrierea și prețul și lipește-le chiar tu pe OLX. Conectează OLX mai târziu ca să publici dintr-o atingere.

DATELE TALE, DECIZIA TA
Trimiterea datelor de utilizare este dezactivată implicit și nu include niciodată pozele sau textul anunțurilor tale. Poți șterge datele locale oricând — direct din setări.

De la poză la anunț publicat pe OLX în aproximativ un minut. Descarcă SellSnap și transformă lucrurile nefolosite în bani.

SellSnap este o aplicație independentă, neafiliată cu OLX. Publicarea necesită un cont OLX.
```

**What's New (v4.6):**

```
SellSnap 4.6 — mai ușor de verificat, mai ușor de distribuit

• Când AI nu e sigur de un detaliu, SellSnap ți-l arată, ca să-l verifici înainte să publici
• După publicare, SellSnap face o imagine cu fotografia ta și prețul, gata de pus în story
• Conectarea contului OLX e acum mai fiabilă. Dacă înainte nu a mers, mai încearcă o dată. Ne pare rău pentru neplăcere!
```

---

## 5. Bulgarian (bg-BG — **Google Play only**, App Store has no Bulgarian localization)

**Play title** (20): `SellSnap: обяви с AI`
**Play short description** (~73): Направи снимка — AI пише обявата за OLX и я публикува с едно докосване.
**(App Store fallback subtitle, if ever available)** (28): `Снимка → готова обява за OLX`
**(App Store fallback promo)** (~131): Направи снимка — SellSnap пише заглавието, описанието и цената, после публикува обявата в OLX. Продаването никога не е било толкова бързо.
**(App Store fallback keywords)** (~66): `olx,продай,обява,ai,снимка,цена,продажба,втора употреба,вещи,обяви`

**Description:**

```
Имаш какво да продадеш? Снимай — ние ще създадем обявата.

SellSnap превръща снимката в готова обява за OLX. Насочи камерата към каквото и да е — AI пише заглавието и описанието и предлага честна цена. Прегледай, редактирай каквото искаш и публикувай в OLX с едно докосване.

КАК РАБОТИ
1. Снимай — добави от 1 до 8 снимки на вещта, която продаваш.
2. AI пише текста — заглавие, описание и честна цена, готови преди кафето ти да изстине.
3. Публикувай с едно докосване — обявата отива направо в OLX.

ЗАЩО SELLSNAP
• Без мъки пред празния лист — AI пише цялата обява вместо теб
• Умни ценови предложения с реалистичен диапазон
• Публикуване директно в OLX — без копиране
• Автоматични предложения за категория и полета с детайли
• Всичките ти обяви в OLX на едно място
• Чети и отговаряй на съобщенията от купувачи в приложението — с предложения за отговор от AI и предупреждения за измами
• Добави подсказка за AI (марка, размер, състояние) — резултатът ще е още по-точен
• Светла и тъмна тема

РАБОТИ ТАМ, КЪДЕТО ПРОДАВАШ
SellSnap поддържа OLX в България, Украйна, Полша, Румъния, Португалия и Казахстан. Избери държава и обявите се създават на правилния език и в местната валута.

ПРОБВАЙ БЕЗ АКАУНТ
Нямаш акаунт в OLX? Продължи като гост: създай обявата, копирай заглавието, описанието и цената и ги постави ръчно в OLX. Свържи OLX по-късно, за да публикуваш с едно докосване.

ТВОИТЕ ДАННИ — ТВОЕТО РЕШЕНИЕ
Аналитиката е изключена по подразбиране и никога не включва снимките или текста на обявите ти. Можеш да изтриеш локалните данни по всяко време — направо от настройките.

От снимка до публикувана обява в OLX за около минута. Изтегли SellSnap и превърни ненужните вещи в пари.

SellSnap е независимо приложение и не е свързано с OLX. За публикуване е необходим акаунт в OLX.
```

**What's New (v4.6):**

```
SellSnap 4.6 — по-лесна проверка, по-лесно споделяне

• Когато AI не е сигурен за някоя подробност, SellSnap я отбелязва, за да я провериш преди публикуване
• След публикуване SellSnap прави картинка с твоята снимка и цената, готова за сторис
• Свързването на твоя OLX акаунт вече е по-надеждно. Ако преди не се е получило, опитай отново. Извинявай за неудобството!
```

---

## 6. Portuguese — Portugal (pt-PT)

**App name / Play title** (25): `SellSnap: anúncios com IA`
**Subtitle** (25): `Da foto ao anúncio no OLX`
**Promotional text** (~137): Tire uma foto — o SellSnap escreve o título, a descrição e o preço, e publica o anúncio diretamente no OLX. Vender nunca foi tão rápido.
**Play short description** (~72): Tire uma foto — a IA escreve o anúncio e publica-o no OLX com um toque.
**Keywords** (~71): `olx,vender,anúncio,ia,foto,preço,venda,usado,segunda mão,classificados`

**Description:**

```
Tem coisas para vender? Tire uma foto — nós tratamos do anúncio.

O SellSnap transforma uma foto num anúncio pronto a publicar no OLX. Aponte a câmara para qualquer coisa — a IA escreve o título e a descrição e sugere um preço justo. Reveja, ajuste o que quiser e publique no OLX com um toque.

COMO FUNCIONA
1. Tire uma foto — adicione 1 a 8 fotos do que está a vender.
2. A IA escreve o texto — título, descrição e um preço justo, prontos antes de o seu café arrefecer.
3. Publique com um toque — o anúncio vai direto para o OLX.

PORQUÊ O SELLSNAP
• Sem sofrer com a página em branco — a IA escreve o anúncio todo por si
• Sugestões de preço inteligentes, com um intervalo realista
• Publicação direta no OLX — sem copiar e colar
• Sugestões automáticas de categoria e campos de detalhes
• Todos os seus anúncios do OLX num só lugar
• Leia e responda às mensagens dos compradores na app, com sugestões de resposta da IA e avisos de burla
• Adicione uma dica para a IA (marca, tamanho, estado) — o resultado fica ainda melhor
• Tema claro e escuro

FUNCIONA ONDE VENDE
O SellSnap funciona com o OLX em Portugal, na Ucrânia, na Polónia, na Roménia, na Bulgária e no Cazaquistão. Escolha o país e os anúncios são criados no idioma certo e na moeda local.

EXPERIMENTE SEM CONTA
Não tem conta OLX? Use o modo convidado: crie o anúncio, copie o título, a descrição e o preço e cole-os no OLX. Ligue a conta OLX mais tarde para publicar com um toque.

OS SEUS DADOS, A SUA DECISÃO
As estatísticas de utilização estão desativadas por predefinição e nunca incluem as suas fotos nem o texto dos anúncios. Pode apagar os dados locais a qualquer momento — diretamente nas definições.

Da foto ao anúncio publicado no OLX em cerca de um minuto. Descarregue o SellSnap e transforme o que não usa em dinheiro.

O SellSnap é uma aplicação independente, sem qualquer afiliação ao OLX nem aprovação por parte deste. Para publicar é necessária uma conta OLX.
```

**What's New (v4.6):**

```
SellSnap 4.6 — Mais fácil de verificar, mais fácil de partilhar

• Quando a IA não tem a certeza de um detalhe, o SellSnap assinala-o, para que o possa verificar antes de publicar
• Depois de publicar, o SellSnap cria uma imagem com a sua foto e o preço, pronta para as suas histórias
• Ligar a sua conta OLX é agora mais fiável. Se antes não funcionou, tente outra vez. Pedimos desculpa pelo incómodo!
```

---

## 7. Kazakh (kk-KZ — **Google Play only**, App Store has no Kazakh localization)

**Play title** (25): `SellSnap: AI хабарландыру`
**Play short description** (~70): Фото түсір — AI OLX хабарландыруын жазып, бір түртумен жариялайды.
**(Keywords, if ever needed)** (~58): `olx,сату,хабарландыру,ai,фото,баға,сатылым,заттар,жарнама`

**Description:**

```
Сатқың келетін зат бар ма? Суретке түсір — хабарландыруды біз дайындаймыз.

SellSnap фотоны OLX-ке жариялауға дайын хабарландыруға айналдырады. Камераны кез келген затқа бағытта — AI атауы мен сипаттамасын жазып, әділ баға ұсынады. Қарап шық, қалағаныңды өзгерт және OLX-ке бір түртумен жарияла.

ҚАЛАЙ ЖҰМЫС ІСТЕЙДІ
1. Суретке түсір — сатып жатқан затыңның 1–8 фотосын қос.
2. Мәтінді AI жазады — атауы, сипаттамасы және әділ баға кофең суығанша дайын болады.
3. Бір түртумен жарияла — хабарландыру бірден OLX-ке шығады.

НЕГЕ SELLSNAP
• Бос парақпен әуре болмайсың — бүкіл хабарландыруды AI жазады
• Шынайы диапазонмен ақылды баға ұсыныстары
• Тікелей OLX-ке жариялау — көшірудің қажеті жоқ
• Санат пен толық мәліметтер өрістерін автоматты ұсыну
• Барлық OLX хабарландыруларың бір жерде
• Сатып алушылардың хабарламаларын қолданбада оқып, жауап бер — AI жауап ұсынады және алаяқтық туралы ескертеді
• AI-ға қосымша дерек бер (бренд, өлшем, күйі) — нәтиже одан да дәл болады
• Ашық және қараңғы тақырып

СЕН САТАТЫН ЖЕРДЕ ЖҰМЫС ІСТЕЙДІ
SellSnap Қазақстан, Украина, Польша, Румыния, Болгария және Португалиядағы OLX-ті қолдайды. Еліңді таңда — хабарландырулар тиісті тілде және жергілікті валютада жасалады.

АККАУНТСЫЗ ҚОЛДАНЫП КӨР
OLX аккаунтың жоқ па? Қонақ режимін пайдалан: хабарландыруды жасап, атауын, сипаттамасын және бағасын көшіріп, OLX-ке өзің қой. Бір түртумен жариялау үшін OLX-ті кейін қос.

ДЕРЕКТЕРІҢ — ӨЗ ШЕШІМІҢ
Аналитика әдепкі бойынша өшірулі және ешқашан фотоларың мен хабарландыру мәтінін қамтымайды. Жергілікті деректерді кез келген уақытта параметрлерден жоя аласың.

Фотодан OLX-те жарияланған хабарландыруға дейін — шамамен бір минут. SellSnap-ты жүктеп алып, керек емес заттарды ақшаға айналдыр.

SellSnap — OLX-пен байланысы жоқ тәуелсіз қолданба. Жариялау үшін OLX аккаунты қажет.
```

**What's New (v4.6):**

```
SellSnap 4.6 — тексеру де, бөлісу де оңайырақ

• AI қандай да бір мәліметке сенімді болмаса, SellSnap оны белгілейді, сонда жарияламас бұрын тексере аласың
• Жариялаған соң SellSnap фотоң мен бағасы көрсетілген, сториске дайын сурет жасайды
• OLX аккаунтыңды қосу енді сенімдірек. Бұрын қосылмаған болса, тағы бір рет байқап көр. Қолайсыздық үшін кешірім сұраймыз!
```
