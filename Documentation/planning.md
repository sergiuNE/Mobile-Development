# Planning

Planning op basis van de opgave. IDs verwijzen naar de vereisten in de opgave (A = account, K = klant, H = handelaar, G = algemeen). Werk dit document bij na elk wekelijks overleg en vink af wat klaar is.

## Taakverdeling

Voorstel, samen te bevestigen. Beide teamleden moeten alle code kunnen uitleggen, dus review elkaars werk grondig.

**Sergiu:** account en handelaar
- [x] Firebase-project, Authentication en security rules
- [x] Registreren, inloggen, uitloggen, rol en startscherm per rol (A1, A2, A3, A4)
- [x] Mijn winkel: pin op de kaart, reverse geocoding met adres (H1, H2)
- [x] Pakket aanbieden met foto als Base64 (H3, H4)
- [x] Mijn pakketten met reservaties, ophaalcode controleren, pakket aanpassen (H5, H6, H7)
- [x] Feedback lector: eigen markers op de kaart, slider voor de afstand in km
- [x] Robuustheid: foutmeldingen, laadindicatoren, rotatie (G1, G2, G3)
- [x] Performance testing
- [x] Demovideo
- [x] Extra: statistieken voor de handelaar (pakketten verkocht en opgehaald deze week, omzet), gelezen uit `reservations`
- [x] Extra: zoeken in Ontdekken op titel en winkelnaam
- [x] Extra: sorteren op afstand, prijs of ophaalvenster
- [x] Extra: profielscherm voor klant en handelaar: naam, e-mail en rol bekijken, naam aanpassen (`users/{uid}`), wachtwoord wijzigen via de reset-mail (A4), voorkeuren (thema systeem/licht/donker, standaard afstandsfilter) en uitloggen. Een profielknop vervangt de uitlogknop in de titelbalk; uitloggen gebeurt op het profielscherm

**Laurens:** klant
- [x] Locatiepermissie en gekozen locatie, "Bags near {city}" (Engelse versie van "Pakketten in de buurt van {gemeente}") (K1, K2)
- [x] Ontdekken-lijst, kaart met markers, realtime updates, filters (K3, K4, K5, K6)
- [x] Pakketdetail, reserveren, ophaalcode (K7, K8, K9)
- [x] Bestellingen offline via Room, annuleren (K10, K11)
- [x] Favorieten in Room (K12)
- [x] Extra: bespaard bedrag in Bestellingen (som van `originalValue - price` over de opgehaalde reservaties)
- [x] Extra: knop "Directions" op het pakketdetail die een `geo:`-intent opent in een kaartapp
- [x] Extra: lokale herinnering ± 30 min voor `pickupStart` van een actieve reservatie (permissie `POST_NOTIFICATIONS`)
- [x] Extra: UI-polish en de app mooier maken waar dat beter kan

**Samen:**
- [x] Projectopzet: Compose, Navigation, MVVM-structuur
- [x] Room-database: `AppDatabase` (singleton) met `CachedAddress`
- [x] Room-entities `FavoriteStore` (K12) en `CachedReservation` (K10) toevoegen aan `AppDatabase` (`CachedReservation` 23/11, `FavoriteStore` 24/11)
- [x] Retrofit voor Nominatim, met User-Agent, max. 1 aanvraag per seconde en cache in Room
- [x] Eigen naam, huisstijl, app-icoon en dark mode (G4), zonder paars
- [x] Extra: QR-code voor de ophaalcode (klant toont, handelaar scant); nieuwe dependencies samen goedgekeurd op 2/12: ZXing `core` om de QR-code te maken en Google Code Scanner (`play-services-code-scanner`) om te scannen, zonder camerapermissie

## Fasen

| Week | Doel | Vereisten | Wie | Status |
|---|---|---|---|---|
| 1 | Naam en huisstijl kiezen, Android-project opzetten, Firebase koppelen, navigatiestructuur met bottom navigation | Basis | Samen | Klaar (28/10), tab Kaart (5/11) |
| 2 | Auth met rollen, Firestore-datamodel, security rules | A1, A2, A3 | Sergiu | Klaar (28/10), ook A4 |
| 2 | Room-database met de drie entities, Nominatim via Retrofit met `CachedAddress` | Basis | Laurens | Deels (4/11, Sergiu): `AppDatabase` met `CachedAddress` en Nominatim via Retrofit. `CachedReservation` klaar (23/11, Laurens), `FavoriteStore` klaar (24/11, Laurens). |
| 3 | Mijn winkel met kaart en automatisch adres | H1, H2 | Sergiu | Klaar (4/11) |
| 3 | Locatiepermissie, gemeente bovenaan, Ontdekken-lijst | K1, K2, K3 | Laurens | Klaar (5/11) |
| 4 | Pakket aanbieden met foto, Mijn pakketten realtime | H3, H4, H5 | Sergiu | Klaar (18/11) |
| 4 | Kaartweergave met markers, realtime updates | K4, K5 | Laurens | Klaar (5/11, vervroegd) |
| 5 | Ophaalcode controleren, pakket aanpassen of offline halen, wachtwoord vergeten | H6, H7, A4 | Sergiu | Klaar: A4 (28/10), H6 en H7 (18/11, vervroegd) |
| 5 | Pakketdetail, reserveren, ophaalcode, Bestellingen via Room, Favorieten | K7, K8, K9, K10, K12 | Laurens | K7, K8, K9, K10 klaar (23/11), K12 klaar (24/11). |
| 6 | Annuleren, filters | K11, K6 | Laurens | K6 (5/11) en K11 (23/11) klaar. |
| 6 | Robuustheid: geen internet, geen locatie, lege lijsten, ongeldige invoer, rotatie, laadindicatoren | G1, G2, G3 | Sergiu | Klaar (25/11) |
| 7 | Huisstijl en dark mode afwerken, alle Must-vereisten testen, demovideo opnemen | G4 | Sergiu | Huisstijl, dark mode en tests klaar (25/11). Demovideo klaar (9/12). |
| 7 | Performance testing: opstarttijd, vloeiend scrollen, geheugen | Basis | Sergiu | Klaar (25/11) |

Must-vereisten gaan altijd voor Should-vereisten (A4, K6, K11, H6, H7, G4).

## Wekelijks overleg

Noteer na elk overleg met de docent wat af is en wat gepland is.

| Datum | Wie aanwezig | Af | Gepland volgende week |
|---|---|---|---|
| 28/10 | | Sergiu: structuur en documentatie, Firebase-project, Authentication, security rules, login en registratie (A1–A4). Laurens: UI en naam, Android-project, bottom navigation, thema. Samen: planning. | |
| 4/11 | | Sergiu: Mijn winkel met pin op de OSMDroid-kaart (tikken of verslepen) en automatisch adres via Nominatim (H1, H2), Room-database met adrescache, strengere security rules voor `stores`. | Sergiu: pakket aanbieden met foto (H3, H4). |
| 18/11 | Sergiu en Laurens (samen besproken wie wat doet) | Feedback lector: team 3; standaardmarkers op de kaart vervangen; slider voor de afstand in km. Sergiu: pakket aanbieden met foto als Base64 (H3, H4), Mijn pakketten met reservaties realtime (H5), ophaalcode controleren en als opgehaald markeren (H6), pakket aanpassen en offline halen (H7), feedback lector verwerkt, security rules voor `bags` en `reservations`. Laurens: testdata uitgebreid naar 10 winkels en een demo-klant. | Sergiu: nieuwe security rules publiceren en testen met een klant- en handelaarsaccount; Laurens helpen met reserveren (K8: `quantityLeft` verlagen en reservatie aanmaken in één transactie, sluit aan op H5 en H6); robuustheid nalopen op alle handelaarsschermen: geen internet, lege lijsten, ongeldige invoer, rotatie (G1, G2, G3); dark mode nakijken (G4). |

## Voortgang

**Sergiu**
- [x] Documentatie: werkafspraken, planning, voorwaarden om te slagen, README
- [x] Branding: naam NoWaste, logo en app-icoon (`UI/`)
- [x] Firebase-project `nowaste-d37be` met Authentication (e-mail/wachtwoord) en Cloud Firestore
- [x] Firestore security rules (`firestore.rules`): enkel ingelogde gebruikers, een gebruiker wijzigt enkel zijn eigen profiel
- [x] Registreren met naam, e-mail, wachtwoord en rol klant of handelaar (A1)
- [x] Inloggen, uitloggen en startscherm per rol (A2)
- [x] Foutmeldingen: verkeerd wachtwoord, e-mail al in gebruik, geen internet (A3)
- [x] Wachtwoord vergeten met reset-mail (A4)
- [x] Formulieren overleven rotatie en tonen een laadindicator (deel van G2, G3)

*4/11*
- [x] Mijn winkel: naam, categorie en locatie, opgeslagen in `stores/{uid}` (één winkel per handelaar) (H1)
- [x] Pin plaatsen met een tik op de OSMDroid-kaart of door hem te verslepen, met de levenscyclus van de `MapView` (H1)
- [x] Adres (straat + huisnummer, postcode, gemeente) automatisch ingevuld via Nominatim, nadien aanpasbaar (H2)
- [x] Nominatim: eigen User-Agent, max. 1 aanvraag per seconde, enkel na loslaten van de pin, cache in Room (`CachedAddress`)
- [x] Room: `AppDatabase` als singleton met `CachedAddress` en DAO
- [x] Security rules: enkel een handelaar kan zijn eigen winkel aanmaken of wijzigen
- [x] Geen internet, geen adres gevonden en ongeldige invoer geven een duidelijke melding; formulier overleeft rotatie (deel van G1, G2, G3)
- [x] Unit tests voor adres, cache en winkel (14 tests) en getest op de emulator

*18/11*
- [x] Handelaar heeft twee tabs: "My bags" en "My store"
- [x] Pakket aanbieden: titel, beschrijving, prijs, originele waarde, aantal en ophaalvenster van vandaag, met validatie per veld (H3)
- [x] Foto met de camera (`TakePicturePreview`) of uit de galerij (`PickVisualMedia`), verkleind tot max. 800 px, JPEG ± 70, als Base64-tekst in `photoBase64`; alles op `Dispatchers.Default` (H4)
- [x] Mijn pakketten: eigen pakketten met aantal over en aantal gereserveerd, realtime via `snapshots()` (H5)
- [x] Ophaalcode controleren (hoofdletters en spaties maken niet uit) en reservatie als opgehaald markeren; een gebruikte code werkt niet meer (H6)
- [x] Pakket aanpassen in een transactie: gereserveerde pakketten blijven gereserveerd, lager dan gereserveerd kan niet (H7)
- [x] Pakket offline halen en terug online zetten (H7)
- [x] `Reservation`-model en `ReservationRepository` (ook bruikbaar voor K8–K11)
- [x] Security rules: een handelaar beheert enkel de pakketten van zijn eigen winkel, een klant mag enkel `quantityLeft` wijzigen; een reservatie is enkel zichtbaar voor de klant en de winkel
- [x] Feedback lector: eigen pin in de huisstijl in plaats van de standaardmarker van OSMDroid (kaart van de klant en "My store")
- [x] Feedback lector: afstandsfilter is een slider van 1 tot 20 km, met "Any distance" helemaal rechts; de slider vangt het terug-gebaar van Android niet meer op
- [x] Geen internet, ongeldige invoer en een onleesbare foto geven een duidelijke melding; formulier en foto overleven rotatie (deel van G1, G2, G3)
- [x] Unit tests voor prijs, ophaalvenster, foto verkleinen, aantal na aanpassen en ophaalcodes (12 nieuwe tests, 33 in totaal) en getest op de emulator

*25/11*
- [x] Robuustheid nagelopen op de emulator (Pixel 7, Android 13), in portret en landscape, light en dark mode (G1, G2, G3):
  - geen internet (vliegtuigmodus): melding op Ontdekken en Bestellingen, reserveren geeft "No internet connection" in plaats van te laden of te crashen
  - geen locatie: na 15 seconden zonder GPS-fix valt Ontdekken terug op een pin op de kaart
  - lege lijsten: Bestellingen en Favorieten tonen een uitleg
  - ongeldige invoer: registreren zonder gegevens toont een melding per veld
  - laadindicatoren bij locatie, gemeente, pakketten, reserveren en opslaan
- [x] Landscape: de tabs staan opzij in een `NavigationRail` in plaats van onderaan (`NavigationScaffold`, voor klant en handelaar). De balk onderaan nam in landscape een derde van de hoogte in (G2)
- [x] Ontdekken: titel en filters scrollen mee met de lijst. In landscape bleef er anders bijna geen plaats over voor de pakketten (G2)
- [x] Locatie kiezen op de kaart: in landscape staat de uitleg links en de kaart rechts; de kaart was een dunne strook (G2)
- [x] Kaarten tekenen niet meer over de tabs en de systeembalk: de OSMDroid-`MapView` tekent buiten zijn eigen vlak, het scherm wordt nu afgeknipt (`clipToBounds`)
- [x] Huisstijl en dark mode nagekeken op alle klant- en handelaarsschermen: NoWaste-palet, geen paars, tekst overal leesbaar (G4)
- [x] Toetsenbord: de app gebruikt nu `adjustResize`. Zonder die instelling schoof Android het hele scherm omhoog bovenop de `imePadding()` van de formulieren, waardoor de titelbalk verdween en de velden onder het toetsenbord niet meer bereikbaar waren (pakket aanbieden, Mijn winkel, inloggen)
- [x] Alle Must-vereisten getest op de emulator met een testklant en een testhandelaar:
  - account: registreren als klant en als handelaar, inloggen, uitloggen, startscherm per rol (A1, A2, A3)
  - handelaar: winkel met pin en automatisch adres (H1, H2), pakket aanbieden met foto uit de galerij (H3, H4), Mijn pakketten realtime (H5), foute code, code in kleine letters en een al gebruikte code (H6), aantal aanpassen en offline/online zetten (H7)
  - klant: locatie kiezen op de kaart (K1), "Bags near Antwerpen" (K2), lijst, kaart en filters (K3, K4, K6), een nieuw pakket verschijnt meteen (K5), detail, reserveren en ophaalcode (K7, K8, K9), Bestellingen (K10), annuleren met het pakket meteen terug beschikbaar (K11), favoriet toevoegen, openen en verwijderen (K12)
- [x] Performance getest op de emulator (debug-build, dus trager dan een release-build):
  - koude start: 972–1136 ms over 5 metingen, gemiddeld ± 1,0 s
  - scrollen in Ontdekken: 836 frames, 3,2 % janky, 50e percentiel 17 ms, 90e percentiel 21 ms
  - kaart verslepen: 282 frames, 6,7 % janky, 90e percentiel 20 ms
  - geheugen: ± 141 MB PSS met lijst en kaart geladen
  - unit test `BagPerformanceTest`: 10 000 pakketten filteren en sorteren op afstand blijft onder 200 ms (1 nieuwe test, 43 in totaal)

*2/12*
- [x] Extra: statistieken bovenaan "My bags": pakketten verkocht en opgehaald deze week en de omzet, realtime uit de reservaties van de winkel (zelfde `snapshots()` als H5, geen extra query). Deze week = vanaf maandag 00:00; verkocht = niet geannuleerd, omzet = `price × quantity` van de opgehaalde reservaties
- [x] `Reservation` leest ook `price`; oudere reservaties zonder prijs tellen als 0
- [x] Extra: zoekveld in Ontdekken en op de kaart: zoekt op titel en winkelnaam, hoofdletters en spaties rond de zoekterm maken niet uit; werkt samen met de afstands- en categoriefilter en heeft een eigen melding als er niets gevonden wordt
- [x] Extra: sorteren in Ontdekken op afstand (standaard), prijs of ophaaluur. Bij gelijke prijs of ophaaluur blijft de volgorde op afstand. Favorieten blijft ongewijzigd
- [x] Zoekterm en sortering zitten in de ViewModel en overleven rotatie (G2)
- [x] Extra: QR-code voor de ophaalcode. De klant ziet de QR-code onder de code na het reserveren en bij actieve bestellingen; altijd zwart op wit, ook in dark mode, en gemaakt op `Dispatchers.Default`. De handelaar tikt op "Scan QR code" in "Check pickup code": de code wordt ingevuld en meteen gecontroleerd (H6). Zonder scanner (geen Google Play services) volgt een melding en blijft typen mogelijk
- [x] Nieuwe dependencies (samen goedgekeurd op 2/12): ZXing `core` 3.5.4 om de QR-code te maken, Google Code Scanner (`play-services-code-scanner` 16.1.0) om te scannen. Geen camerapermissie nodig: de scanner toont zijn eigen camerascherm
- [x] Unit tests voor statistieken, begin van de week, zoeken, sorteren en de QR-code (9 nieuwe tests, 56 in totaal); `./gradlew test lint assembleDebug` slaagt

*9/12*
- [x] Extra: profielscherm voor klant en handelaar via de profielknop in de titelbalk (vervangt de uitlogknop): e-mail en rol bekijken, naam aanpassen in `users/{uid}` (de security rules laten de rol niet wijzigen), wachtwoord wijzigen via de reset-mail (A4) en uitloggen (rode knop)
- [x] Voorkeuren op het profiel, bewaard op het toestel met `SharedPreferences` (geen nieuwe dependency): thema systeem, licht of donker (ook de iconen van de statusbalk volgen het gekozen thema) en, voor de klant, de standaard afstand in Ontdekken. Ontdekken neemt een gewijzigde standaard meteen over
- [x] Laadindicator bij laden, naam opslaan en reset-mail; foutmelding zonder internet; ingevulde naam overleeft rotatie (G1, G2, G3)
- [x] Unit test voor de afstand van de slider (1 nieuwe test, 57 in totaal); `./gradlew test lint assembleDebug` slaagt
- [x] Getest op de emulator (Pixel 7) met een nieuwe testhandelaar en testklant: registreren, winkel, pakket met foto, zoeken, kaart, favoriet, reserveren met QR-code, code controleren, statistieken, bespaard bedrag, profiel (naam, thema, standaard afstand), rotatie en uitloggen
- [x] Demovideo (± 1 min) van de hele app, klant en handelaar, met echte schermen van de emulator. Staat in [`Demo/NoWaste-demo.mp4`](../Demo/NoWaste-demo.mp4)

**Laurens**
- [x] Android-project opgezet: Kotlin, Jetpack Compose, type-safe Navigation Compose, package `be.ap.nowaste`
- [x] Bottom navigation voor de klant met de tabs Discover, Orders en Favorites (placeholderschermen)
- [x] Thema met het NoWaste-palet, light en dark mode, app-icoon

*5/11*
- [x] Register en login stoppen na 15 seconden met "geen internet" in plaats van eindeloos te laden (deel van A3, G1)
- [x] Locatiepermissie FINE + COARSE pas na uitleg en een tik op de knop; alle gevallen afgehandeld: precies, enkel benadering, geweigerd, definitief geweigerd (knop naar de app-instellingen) (K1)
- [x] Geweigerd, locatie uit of geen fix: de klant kiest een locatie met een pin op de kaart (`PinPickerMap`) (K1)
- [x] "Bags near {city}" bovenaan Ontdekken, via Nominatim met zoom 10 en cache in Room; locatie later wijzigen met "Change" (K2)
- [x] Huidige locatie via de ingebouwde `LocationManager` (`LocationRepository`), zonder extra dependency
- [x] Toestand overleeft rotatie, laadindicator tijdens zoeken van locatie en gemeente, melding en "Try again" zonder internet (deel van G1, G2, G3)
- [x] Getest op een toestel (OnePlus, Android 16)
- [x] Ontdekken-lijst: alle beschikbare pakketten (actief, minstens 1 over, ophaalvenster niet voorbij), gesorteerd op afstand, met foto, winkel, titel, prijs met doorstreepte originele waarde, ophaalvenster, aantal over en afstand in km (K3)
- [x] Tab Kaart: eigen locatie en een marker per winkel met beschikbare pakketten; tik op een marker voor winkelnaam en knop "View" met de pakketten van die winkel (K4)
- [x] Lijst en kaart realtime via `snapshots()`; verlopen pakketten verdwijnen ook zonder wijziging in Firestore (elke minuut opnieuw gefilterd) (K5)
- [x] Filters op maximale afstand (1, 5, 10 km) en categorie, voor lijst en kaart samen (K6)
- [x] `Bag`-model en `BagRepository` volgens het datamodel van de opgave; foto's gedecodeerd op `Dispatchers.Default` en onthouden per pakket
- [x] Testdata: `tools/seed-firestore.ps1` met 5 testwinkels en pakketten (zie README)
- [x] Unit tests voor beschikbaarheid, sortering, afstand en afstandsfilter (7 tests)

*18/11*
- [x] Testdata uitgebreid: 10 testwinkels rond AP Hogeschool, een demo-klantaccount en langere ophaalvensters (`tools/seed-firestore.ps1`)

*23/11*
- [x] Pakketdetail: foto, winkel, adres (uit `stores`), beschrijving, prijs met doorstreepte originele waarde, ophaalvenster, aantal over en een kleine kaart met de winkel; te openen vanuit de lijst en vanuit de kaart. Aantal over wordt realtime bijgewerkt (K7)
- [x] Reserveren: aantal kiezen van 1 tot wat er over is; `quantityLeft` verlagen en de reservatie aanmaken in één transactie, zodat twee klanten nooit hetzelfde laatste pakket krijgen (K8)
- [x] Ophaalcode van 6 tekens zonder 0/O/1/I, getoond na het reserveren; werkt met de controle van de handelaar (H6) (K9)
- [x] Een reservatie bewaart ook `bagTitle`, `storeName`, `pickupStart` en `pickupEnd`, zodat Bestellingen (K10) ze in Room kan zetten zonder het pakket op te vragen
- [x] Geen internet, trage verbinding en "iemand anders was sneller" geven een duidelijke melding; laadindicator tijdens reserveren (deel van G1, G3)
- [x] Unit tests voor reserveren en ophaalcodes (4 nieuwe tests, 37 in totaal)
- [x] Bestellingen: actieve en vroegere reservaties met status (reserved, collected, cancelled), pakket, winkel, ophaalvenster, aantal en de ophaalcode bij actieve reservaties. Actief = gereserveerd en ophaalvenster nog niet voorbij, de rest staat onder "Past" (K10)
- [x] Bestellingen leest enkel uit Room (`CachedReservation`); de reservaties van de klant worden realtime via `snapshots()` naar Room geschreven. Werkt ook offline, met een melding. `CachedReservation` heeft extra `customerId`, `bagId`, `quantity` en `createdAt`, zodat elke gebruiker op hetzelfde toestel enkel zijn eigen bestellingen ziet (K10)
- [x] Room: `AppDatabase` versie 2 met `CachedReservation`; bij een nieuwe versie wordt de cache opnieuw opgebouwd
- [x] Annuleren zolang het ophaalvenster niet begonnen is: rode knop met bevestiging; status naar `cancelled` en `quantityLeft` terug omhoog in één transactie, zodat het pakket meteen terug beschikbaar is (K11)
- [x] Geen internet en "kan niet meer geannuleerd worden" geven een duidelijke melding; laadindicator tijdens annuleren; kaarten schuiven elke minuut mee met de tijd (deel van G1, G2, G3)
- [x] Unit tests voor annuleren en actief/vroeger (4 nieuwe tests, 41 in totaal) en getest op een toestel (reserveren, annuleren, offline, rotatie)

*24/11*
- [x] Favorieten: hartje naast de winkelnaam op het pakketdetail; de winkel wordt bewaard in Room (`FavoriteStore`: `storeId`, `name`, `address`, `addedAt`), enkel op dit toestel (K12)
- [x] Tab Favorieten leest enkel uit Room: lijst met winkelnaam en adres, hartje om te verwijderen, melding bij een lege lijst (K12)
- [x] Tik op een favoriete winkel: alle beschikbare pakketten van die winkel in een onderblad (zoals "View" op de kaart), los van de filters van Ontdekken; tik op een pakket opent het detail
- [x] Hartje werkt ook offline of zonder adres; het adres wordt later aangevuld zodra het geladen is
- [x] Room: `AppDatabase` versie 3 met `FavoriteStore`
- [x] Dark mode: tekst op schermen zonder `Scaffold` (zoals "Welcome back" bij inloggen) was zwart op een donkere achtergrond; de app staat nu in een `Surface`, zodat de tekstkleur uit het thema komt (G4)
- [x] Afstands- en categoriefilter als aparte functie met unit tests (`BagFiltersTest`)
- [x] Getest op een toestel: favoriet maken, tab Favorieten, pakketten van een favoriete winkel, verwijderen, lege lijst, rotatie, offline, login in dark mode

*30/11*
- [x] Robuustheid klantkant nagekeken: elke netwerkactie in een ViewModel vangt fouten op met een melding, alle schermen tonen een laadindicator, geen toestand die bij rotatie verloren gaat; Ontdekken, Bestellingen en Favorieten getest in landscape op een toestel (G1, G2, G3)
- [x] Handelaarsschermen getest op een toestel: Mijn pakketten, Pakket aanpassen en Mijn winkel scrollen in landscape, het formulier houdt de ingevulde gegevens bij rotatie; zonder internet opent Pakket aanpassen zonder crash (G1, G2, G3)

*2/12*
- [x] Extra: bespaard bedrag bovenaan Bestellingen ("You saved €X so far"): som van `(originalValue - price) × quantity` over de opgehaalde reservaties, enkel zichtbaar als het bedrag groter is dan 0
- [x] Een reservatie bewaart nu ook `price` en `originalValue` uit het pakket; oudere reservaties zonder die velden tellen als 0
- [x] Room: `AppDatabase` versie 4 (`CachedReservation` met `price` en `originalValue`); de cache wordt opnieuw opgebouwd uit Firestore
- [x] Unit tests voor het bespaard bedrag (4 nieuwe tests)

*22/12*
- [x] Extra: knop "Directions" op het pakketdetail: opent de winkel met een `geo:`-intent in de kaartapp van het toestel. Zonder kaartapp volgt een melding
- [x] Extra: herinnering ± 30 minuten voor `pickupStart` van een actieve reservatie (`data/reminder`). Een niet-exact alarm (`AlarmManager.setWindow`, 35 tot 25 minuten vooraf) volstaat, zonder extra permissie voor exacte alarmen. In diepe slaapstand kan Android de melding later tonen. De alarmen volgen de reservaties in Room: annuleren of ophalen verwijdert de herinnering, en na een herstart van het toestel worden ze opnieuw gepland. Een tik op de melding opent Bestellingen met de ophaalcode
- [x] `POST_NOTIFICATIONS` wordt pas gevraagd na uitleg en een tik op "Remind me", op het scherm na het reserveren. Definitief geweigerd: knop naar de instellingen. Begint het ophalen binnen 35 minuten, dan is er geen herinnering
- [x] De reservaties synchroniseren nu op elk tabblad van de klant (`OrdersViewModel` in `CustomerHome`), zodat de herinneringen ook kloppen als Bestellingen niet geopend wordt
- [x] Extra: UI-polish: witte kaarten met schaduw en rondere hoeken, vettere titels, kortingspercentage op de foto van een pakket, status als gekleurd label, ophaalcode en QR-code naast elkaar in Bestellingen, lege lijsten met icoon en uitleg, snellere schermovergangen (200 ms in plaats van 700 ms), geanimeerde lijsten en een leesbaar logo in dark mode. Ook toegepast op Mijn pakketten van de handelaar
- [x] Light mode: knoppen, titels, prijzen en iconen zijn groen (`#1D7457`) in plaats van blauw, zoals in dark mode (zie `UI/UI.md`)
- [x] Unit tests voor het moment van de herinnering en het kortingspercentage (3 nieuwe tests, 60 in totaal); `./gradlew assembleDebug testDebugUnitTest lintDebug` slaagt
- [x] Klantkant getest op een toestel (OnePlus, Android 16): route in Google Maps, reserveren met herinnering, annuleren verwijdert het alarm, Bestellingen, favorieten, zoeken zonder resultaat, rotatie, light en dark mode. Koude start ± 0,6 s; scrollen in Ontdekken: 401 frames, 2,5 % janky, 90e percentiel 12 ms (debug-build)

*22/12, nazicht van de hele app* (branch `fix-25-audit-fixes`, ook in de code van Sergiu)
- [x] Security rules: een klant wijzigt `quantityLeft` enkel nog samen met zijn eigen reservatie, in dezelfde transactie (nieuw veld `lastReservationId` in `bags`). Annuleren na het begin van het ophaalvenster kan ook niet meer buiten de app om, en een gebruiker leest enkel zijn eigen profiel. **Publiceren in de Firebase-console samen met de nieuwe app: een oude versie van de app kan daarna niet meer reserveren of annuleren**
- [x] Twee klanten die tegelijk reserveren: weigeren de security rules de traagste, dan probeert de app het één keer opnieuw met de nieuwe voorraad (K8)
- [x] Navigatie: dubbel tikken op "terug" in het profiel gaf een leeg scherm
- [x] Ophaalvenster van een pakket met reservaties ligt vast tot het voorbij is, en een pakket van gisteren opnieuw aanbieden begint zonder de oude reservaties (H7); een verplaatste of hernoemde winkel past ook zijn pakketten aan (H1)
- [x] Kaart: in landscape staan de filters naast de kaart, positie en zoom blijven bewaard na rotatie of terugkeren, en de bronvermelding van OpenStreetMap staat op elke kaart (K4, G2)
- [x] Duidelijkere meldingen: ongeldig formulier, annuleren zonder internet, te veel foute wachtwoorden, trage verbinding bij het opslaan van een pakket, offline op Mijn pakketten (A3, G1)
- [x] Een half afgewerkte registratie blokkeert het e-mailadres niet meer (A1)
- [x] Pakketdetail en Mijn pakketten volgen de klok; favorieten volgen een hernoemde of verplaatste winkel; een herinnering die tijdens een herstart werd gemist, verschijnt alsnog
- [x] Code: één functie voor foutmeldingen, één klok en gedeelde componenten in plaats van kopieën; de datalaag hangt niet meer af van de UI
- [x] Unit tests voor annuleren, vergrendeld ophaalvenster, prijs, limiet van Nominatim en gemiste herinnering (9 nieuwe tests, 69 in totaal)
