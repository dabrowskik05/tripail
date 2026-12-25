# PLAN.md — plan realizacji (dla Claude, nie dla użytkownika)

Pliki: `docs/STAN.md` = przegląd dla użytkownika (co zostało, kto, który model) · ten plik = szczegóły techniczne · `docs/POMYSLY.md` = poczekalnia nowych pomysłów (tylko to, czego nie ma w planie) · `docs/TRIPAIL_VISION.md` = zasady produktu — **część z nich ten plan świadomie zmienia** (lista w §0.3). Po każdym etapie zaktualizuj VISION, żeby nie kłamała.

Status etapów prowadź w tym pliku (`[ ]` → `[x]`). **Po każdej sesji zaktualizuj też `docs/STAN.md`** (prostym językiem, bez nazw plików): odhacz zrobione, dopisz nowe testy i poprawki, zmień „Teraz”. To, co zostało do sprawdzenia lub poprawy, wpisuj do §2b — nie pod etapem.

---

## 0. Kontekst, którego nie da się wyczytać z kodu

### 0.1 Użytkownik
- **Apka ma być dla zwykłych, nietechnicznych ludzi.** Każda funkcja: zrozumiała bez instrukcji, max 1–2 kliknięcia, zero żargonu, duże przyciski. Jeśli coś wymaga tłumaczenia — uprość albo wyrzuć.
- **I dla ludzi łatwo się przebodźcowujących — „ADHD" w cudzysłowie:** nie chodzi dosłownie o osoby z diagnozą, tylko o to, że dziś większość ludzi ma problem z koncentracją i szybko się męczy nadmiarem bodźców. Mało elementów naraz, spokojne kolory i animacje, żadnych wyskakujących komunikatów bez potrzeby, jedna rzecz na ekranie na raz. Spokój to nie osobny tryb, tylko kierunek dla całej apki (zmiana 7 w §0.4).
- Pisze po polsku, luźno. Odpowiadaj po polsku, **krótko, punktami** (ADHD — zero ścian tekstu).
- Nie jest programistą Androida na co dzień. Tłumacz decyzje „po ludzku", bez żargonu.
- **Zero kosztów.** Żadnych płatnych API, żadnych kart. Google Maps/Places odpada.
- **Pytaj o decyzje** wyglądu/nazw/kolorów zamiast zgadywać (AskUserQuestion, max 1–2 pytania naraz).
- Nie lubi przebodźcowania: mało elementów naraz, spokojne animacje.
- Nie chce „znajdziek"/grindu (wyrzucił: pierwszy odkrywca, rzadkość miejsc, porównania „3 Luksemburgi").
- Słowa „powiat", „gmina", „heks", „H3", „komórka" **nie mogą** pojawić się w UI.
- `docs/POMYSLY.md`, `docs/PLAN.md` i `prototype/` są w repo na gałęzi `v2` (żeby były dostępne na każdym komputerze).

### 0.2 Środowisko (Windows + Android Studio, stan od 2026-11-14)
- Windows + Android Studio. SDK: `%LOCALAPPDATA%\Android\Sdk`, AVD: `Medium_Phone_API_37.0` (1080×2400, Play Store). `java` nie ma w PATH: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"`.
- Build: `& .\gradlew.bat assembleDebug test --console=plain -q *> build\pN-build.log` — **zawsze w tle** (`runInBackground`) + `wait`; wywołanie na pierwszym planie kończy się timeoutem narzędzia (~2 min). Potem `Select-String` po logu (`^e: |FAILED|What went wrong`).
- adb: `$adb="$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"`. Pakiet: `com.tripex.pose`, start: `am start -n com.tripex.pose/.MainActivity`. Uprawnienia bez klikania: `pm grant com.tripex.pose android.permission.ACCESS_FINE_LOCATION` (+ `POST_NOTIFICATIONS`).
- GPS: `adb emu geo fix <lng> <lat>` (**najpierw długość!**). Fused daje fix co 10–15 s, filtr odrzuca ruch < 20 m → wysyłaj 1 fix co ~5–10 s; prędkość liczona z realnego czasu (≥ 25 km/h = pojazd), więc „auto” = skoki ~300–500 m co 10 s, „pieszo” = ~60 m co 10 s. Trasy testowe krótkie (15–25 fixów).
- Zrzuty: `build\dev\shot.ps1 <nazwa> <sekundy> [skala]` (poza gitem; po `clean` trzeba odtworzyć: screencap → pull → zmniejszenie 50%). Ekran 1080×2400, zrzut 540×1200 → współrzędne tapów ×2.
- Kasowanie plików: `git rm <pliki>` działa (sprawdzone 2026-12-03). Wcześniej `Remove-Item`/`del` potrafiły wisieć na zgodzie IDE — wtedy wypisz użytkownikowi listę „do ręcznego usunięcia”.
- Commit: tylko jawne ścieżki (`git add <pliki>`), nigdy `git add .` — `.claude/settings.local.json` nie idzie do repo. Po każdym etapie commit + push na `v2` (nigdy na `main`). Nazwy commitów krótkie i „ludzkie” (jedna linia po angielsku, np. „Switch to OpenFreeMap and Photon”). **Zero wzmianek o Claude/AI** — bez `Co-Authored-By`, bez „Generated with Claude Code” (także w PR-ach).
- Prototypy wizualne: HTML + MapLibre GL JS, pokazywane w przeglądarce (`prototype/`).
- **Paczki:** użytkownik może dać jednej sesji kilka etapów naraz (np. E8+E9+E10) — wtedy cały kod paczki → jeden build+testy → poprawki → emulator → zrzuty tylko kluczowych ekranów → commit+push. Gdy prompt mówi „TYLKO etap X”, rób tylko ten. Problem nie do rozwiązania w 2–3 próbach → wpis w §2b i dalej.

### 0.4 Zmiany planu zaakceptowane przez użytkownika 2026-11-14 (wiążące, ważniejsze niż stare opisy etapów)
1. **Start apki** tam, gdzie jesteś / byłeś ostatnio (piętro Kraj), nie na piętrze Świat.
2. **Zoom nigdy nie jest „martwy”**: zsunięcie palców = piętro wyżej, rozsunięcie = piętro niżej.
3. **Ekran mapy** = mapa + jedna liczba + lupka + jeden przycisk „Odkrywaj” (arkusz: „Tylko tu” / „Cała podróż”). „Ostatnie” schowane pod lupką.
4. **„Uzupełnij ze zdjęć”** jako stała funkcja (siatka bezpieczeństwa na zapomniany tryb podróży), nie tylko przy pierwszym uruchomieniu.
5. **Auto-wyłączenie podróży**: domyślnie 7 dni, zmiana w ustawieniach; bez pytania przy włączaniu.
6. **Miasta bez mianownika** („12 miast”); mianownik tylko gdy osiągalny (regiony 5/16).
7. **Spokój jest domyślny** — nie ma przełącznika „tryb spokojny”; są dwa zwykłe: dźwięk, wibracja.
8. **Kolejka nagród**: jedna celebracja naraz (kraj > miasto); wibracja tylko przy mieście i kraju.
9. **Transport z prędkości GPS**, bez `ACTIVITY_RECOGNITION`.
10. **Import**: zdjęcia = opcja główna, Google = druga, z instrukcją.
11. **Do E13**: społeczność (E11), globus, wieżyczki, shader AGSL.
12. **E10**: „Co w okolicy” + „co tu zobaczyć” = jeden panel (max 3); „Moja historia” = sam ▶, bez suwaka.
- Do dodania przy okazji: pierwsza minuta (zdanie o prywatności + natychmiastowa nagroda, zgody dopiero przy użyciu), kopia zapasowa Androida, „Cofnij” dla błędnie odkrytego miasta, spokojny komunikat offline, budżet wierzchołków dla postrzępionego brzegu (zrobione w `FogComposer`).

### 0.3 Zmiany względem TRIPAIL_VISION.md
| Stara zasada | Nowa |
|---|---|
| Ślad = komórki H3 | Ślad = okruszki (punkty) + bufor JTS; H3 tylko do statystyk |
| Mgła 2-stanowa | 3 stany: gęsta / lekka / czysto |
| Menu kontynentów = osobny Compose Canvas | Jedna mapa MapLibre, „winda" pięter (+ opcjonalny globus) |
| MapTiler (styl + geokoder) | OpenFreeMap (styl) + Photon (geokoder) |
| Śledzenie w tle zawsze | Tryb podróży (włączany ręcznie) + jednorazowe „odkryj, gdzie jestem" |
| % = powierzchnia | % = odwiedzone „okolice" (niewidoczne jednostki), + liczniki miast/regionów/krajów |
| Po wejściu w kontynent cała mapa (ląd, woda, granice) w odcieniach koloru kontynentu | Kolor kontynentu = **podpis, nie farba**: pełne kolory tylko na piętrze Świat; dalej tylko akcenty (lekki odcień mgły nad kontynentem, pieczątki w paszporcie, przyciski/akcenty UI). Odkryty teren zawsze w żywych, naturalnych kolorach mapy |
| Mgła = jasny pergamin | Mgła **ciemniejsza i bardziej wyblakła** niż odkryty teren (w dzień i w nocy) — odkryte musi wyglądać jaśniej/żywiej |
| Auto-odkrycie miasta po dwell w promieniu 1.2 km | Tylko gdy dwell **wewnątrz** miasta (wewnętrzne ~50% promienia), obwodnica nie liczy się |

---

## 1. Mapa kodu (stan po E7, 2026-12-03)

- Moduły: `:app` (usługa śledzenia, DI), `:ui` (Compose, MapLibre), `:domain` (czysty Kotlin + JTS), `:data` (Room, H3, Retrofit, PMTiles), `:core`.
- **Ślad:** `TrackingService.onFix` → `TravelModeClassifier` (prędkość) → `UnlockAreaUseCase` → tabela `trail_point` (punkty ~150 m, `mode`, `segmentId`). Stara tabela `unlocked_hex` zostaje tylko do migracji (usunięcie: E13).
- **Mgła:** `ObserveFogGeoJsonUseCase` → `domain/geo/FogComposer` (bufory JTS, 3 stany `dense`/`light`/`clear`, postrzępiony brzeg, łatanie dziur) → `MapHostViewModel.fogGeoJson` → `TripailMapSurface.addFogLayers` + `applyFogPalette` (dzień/noc).
- **Miasta:** `unlocked_place`; auto-odkrycie: `DwellDetector` (400 m / 3 min) → `AutoUnlockCityUseCase` (≤ 0.5·R od środka). Zdarzenia: `domain/discovery/DiscoveryEvents` → `ui/celebration/` (`CelebrationQueue`, `DiscoveryCelebration`, dźwięk).
- **Podróż:** `ui/travel/` (`DiscoverButton`, `DiscoverSheet`, `TravelViewModel`, `TripHintCard`), `DiscoverHereUseCase` („Tylko tu”), `TravelWindow` (auto-wyłączenie), `FlightDetector` + `flight_arc`.
- **Piętra:** `ui/world/WorldRoute` (Świat na MapLibre) → `ui/explore/{Continent,Country,Region}Screen` na wspólnym `TripailMapSurface` (~1180 linii — największy plik, ostrożnie). Start: `ResolveStartLevelUseCase`; gesty: `FloorGesture`; „ostatnie”: `RecentPlacesStore`.
- **Regiony i granice:** `unlocked_region` + `BoundaryGeometrySource` z `assets/tiles/boundaries.pmtiles` (ADM0/ADM1, Natural Earth, `name_pl`).
- **Statystyki:** `ObserveAreaCoverageUseCase` (H3) — przebudowa w E8.
- **Mapa i wyszukiwarka:** `data/map/OpenFreeMapStyleProvider`, `data/network/PhotonGeocodingApi` + cache Room.
- **Ekran startowy (E12):** `ui/loading/TripLoadingScreen` (papier i tusz, okno rośnie z `AppShellContract.State.progress`, samo wychodzi przy `canLeave`), `WelcomeScreen` (pierwsze uruchomienie, po języku), wspólne `loading/components/StartWindow.kt` (papier, ziarno, okno) — te same kształty co ikona `app/res/drawable/ic_launcher_foreground.xml`.
- **Offline / kopia (E12):** `ui/map/host/NetworkStatus.kt` + `MapHostState.loadFailed` (pasek w `TripailApp`, ponowne wczytanie stylu po powrocie sieci); `app/res/xml/{data_extraction_rules,backup_rules}.xml`.
- minSdk 26, targetSdk 36, baza Room v8. MapLibre Android 13.6.1, H3 4.4.0, JTS 1.20.0.

---

## 2. Etapy

Pytania z planu (nazwy, kolory, styl) — nie czekać, wybrać rozsądnie wg §0 i zapisać decyzję w §4. Każdy etap: build + testy + emulator (zrzuty), commit + push na `v2`. Na koniec sesji: podsumowanie po polsku w punktach (zrobione / decyzje / co nie działa) + aktualizacja §2b i `docs/STAN.md`.

### [x] E1. Prototyp HTML (wygląd mgły) — **zatwierdzony 2026-11-13**
Prototyp `prototype/fog.html` (MapLibre GL JS + Turf.js) ustalił wygląd mgły przed pracą w Kotlinie. Parametry w §3.

### [x] E2. Darmowa mapa — **zrobione 2026-11-14**
**Wynik:** MapTiler → OpenFreeMap (styl, bez klucza) + Photon (wyszukiwarka i reverse geocode); etykiety PL/EN; atrybucja OSM + OpenFreeMap; `gradlew.bat` (commit 3da7d86). Wyszukiwarka i „Odkryj” sprawdzone w E4.
Decyzja użytkownika: **Photon zostaje mimo braku polskich egzonimów** („Rzym" ≠ Rome; szukamy po nazwach lokalnych/angielskich). PL UI → `lang=default`, EN → `lang=en`. Mgła wstawiana po **ostatniej** nie-symbolowej warstwie (`labelsStartId`) — Liberty ma symbole przemieszane z drogami.
Znane skutki: id miast zmieniły się z MapTiler na `osm:R123` → miasta odkryte wcześniej automatycznie mogą zostać odkryte drugi raz (duplikat kółka, wizualnie bez znaczenia).

### [x] E3. Kółka zamiast sześciokątów — **zrobione 2026-11-16** (paczka 1)
**Wynik:** build + wszystkie testy OK. Kod skompilował się bez poprawek. Brakujące testy napisane od nowa (pliki z opisu niżej nie istniały na dysku): `TravelModeClassifierTest` (6), `UnlockAreaUseCaseTest` (10, atrapy w `FakeTrail.kt`), `ObserveFogGeoJsonUseCaseTest` (2), `UnlockedAreaRepositoryImplTest` (3), `Migration6To7Test` (2, Robolectric, bez `room-testing`). Test wydajności `FogComposer`: **50 000 punktów = 2,5 s** na JVM. Migracja 6→7 przeszła na emulatorze na prawdziwej bazie v6. Ślad pieszy (Warszawa) zapisany i narysowany jako gładki, okrągły korytarz; auto-odkrycie miasta po 5 min działa.
**Do sprawdzenia na telefonie:** §2b T1.
**Notatka:** martwy kod usunięty 2026-12-03. Zostają do usunięcia razem z tabelą `unlocked_hex` (E13, „Usunięcie starej tabeli”): `H3Converter.outline/revealAround/revealDisk/bridge`, `UnlockedHexMapper` (+test), `UnlockedHexDao.insertAll` — używają ich testy tej tabeli.

**Model: Opus** — geometria JTS i migracja bazy, gdzie błąd = utrata danych użytkownika.
**Decyzje:**
- Ślad = tabela `trail_point` (punkty zaokrąglone do komórki H3 res 9, `mode`, `segmentId`); `unlocked_hex` zostaje nietknięta do kolejnej wersji bazy.
- `UnlockAreaUseCase` trzyma stan w pamięci; po ubiciu procesu pierwszy fix startuje nowy segment od `bridgeFrom` (pozycja z `TrackingSession`) — nie usuwać tego argumentu.
- `observePoints()` emituje całą tabelę przy każdym fixie — do ~50 tys. wierszy OK (kompozytor cache’uje segmenty), nie optymalizowane.
- Punkty LEGACY (stare heksy) rysowane promieniem 230 m — celowo, stare dane już pokrywają pas 1 km.

### [x] E4. Nowa mgła w apce — **zrobione 2026-11-16** (paczka 1)
**Wynik:** mgła 3-stanowa działa na emulatorze w dzień i w nocy; tapnięcia w kraj/region/miasto działają przy `AREA_FILL_OPACITY 0.04`; zaznaczony region czytelny (gruba biała granica); przejście czysto ↔ lekka mgła bez linii; brzeg postrzępiony, nie „zębaty”; wyszukiwarka Photon + „Odkryj” (Florencja) działa — to zamyka niesprawdzony punkt z E2. Zrzuty: `build/shots/{a-brzeg-z-bliska,c-kraj-z-daleka,d-noc,e-wyszukiwarka-miasto}.png` (poza gitem).
**Decyzje:**
- **Ziarno papieru usunięte.** `fill-pattern` na warstwach mgły powodował, że MapLibre Android **w ogóle nie rysował wypełnienia** (cała mapa odkryta). Mgła jest teraz jednolitym kolorem; prawdziwa tekstura = shader (E13). Przenikanie far/near po zoomie (5.6–7) zostało, działa.
**Otwarte sprawy:** przeniesione do §2b (P1–P4, P7; zrzut „pas z auta” → T1).


**Model: Opus** — ocena wyglądu na zrzutach i strojenie warstw MapLibre wymaga osądu.
**Decyzje (c.d.):**
- „Miękkie z daleka” = drugi, szeroki kształt (`lod=far`, 25 km) przenikający z prawdziwym między zoomem 5.6 a 7 — zamiast `HeatmapLayer` (heatmapa umie tylko dokładać kolor, nie zdejmować mgły).
- Odcień kontynentu = domieszka 10% do koloru papieru na piętrach danego kontynentu, nie osobny kształt nad lądem.
- Łatanie dziur tylko < 8 km² (stały próg) — objechanie dużego obszaru dookoła go nie odkrywa.
- Shader AGSL → E13.

### [x] E5. Miasta — **zrobione 2026-12-02** (paczka 2)
**Wynik:** build + wszystkie testy OK za pierwszym razem. Reguła „w środku” (≤ 0.5·R) w `AutoUnlockCityUseCase`; postój 400 m / 3 min (+ `debug.tripail.dwell_s`); `DiscoveryEvents` (zdarzenie przed zapisem + 120 ms); pokrywka `reveal-cover` (1.8 s, ease-out cubic) w `TripailMapSurface`; `CelebrationQueue` + `DiscoveryCelebration` (nazwa Serif 40 sp, 40 kropli) + `DiscoverySound` (AudioTrack, cisza przy wyciszonym telefonie); kropki `discovered-dots` (kolor kontynentu z `featureAt`); „To pomyłka — zakryj” (`UnlockedPlaceRepository.forget`, DAO `deleteAnySource`). „Gmina” → „Miejscowość” w UI.
**Notatka:** `DiscoveryEvent.CountryEntered` jest zdefiniowane, ale nikt go jeszcze nie wysyła — wysyła je E8 (pieczątki). **Do sprawdzenia na telefonie:** §2b T2.

**Model: Opus** — wyścig zdarzenie↔zapis do bazy, animacja na warstwach mapy i reguła „w środku” łatwo się psują po cichu.
**Decyzje:**
- **Warunek „w środku”:** `place = reverseGeocode(fix)`; `R = RevealRadiusPolicy` (ten sam promień, którym miasto zostanie odkryte); odkrywamy tylko gdy `distance(fix, place.center) ≤ 0.5·R`. Inaczej `Result.NothingHere` **bez** oznaczania postoju jako zużytego na stałe — kolejny postój bliżej centrum ma zadziałać.
- **Postój:** `DWELL_RADIUS_M` 1200 → 400, `DWELL_MILLIS` 5 min → 3 min. Do testów: w `TrackingService`, tylko gdy `BuildConfig.DEBUG`, czytaj `debug.tripail.dwell_s` (`adb shell setprop debug.tripail.dwell_s 20`) i przekaż do `DwellDetector.update(..., dwellMillis)` (nowy parametr z wartością domyślną).
- **Animacja bez przeliczania mgły co klatkę:** baza odkrywa miasto od razu, a UI na 1.8 s nakłada „pokrywkę”: źródło `reveal-cover` = pierścień (zewn. okrąg R·1.03, dziura = rosnący okrąg `r = R·(1-(1-t)³)`), `FillLayer` w kolorze i ziarnie mgły, krycie 0.95, **tuż nad warstwami mgły, pod etykietami**. `setGeoJson` co klatkę (`withFrameNanos`) — geometria ma ~100 punktów, to tanie. Na końcu puste źródło. Rośnie od środka miasta (od punktu wjazdu wymagałoby różnicy kształtów — pomijamy).
- **Kolejność:** `events.emit(CityDiscovered)` **przed** zapisem do bazy + `delay(120)` — pokrywka musi leżeć, zanim mgła zniknie, inaczej błyśnie gotowe miasto.
- **Celebracja (Compose overlay nad mapą, `pointerInput` nie przechwytuje dotyku):** nazwa miasta `FontFamily.Serif`, 40 sp, kolor tuszu `#4E3B26` (noc: `#FFD38A`), na 38% wysokości, fade-in 0.5 s, trzymanie 1.5 s, fade-out 0.5 s. „Atramentowy wybuch”: `Canvas`, 40 kropli (prototyp miał 70 — spokojniej), kolory kontynentów z `ContinentPalette`, 1.2 s, bez grawitacyjnego „fajerwerku”. Środek = `map.projection.toScreenLocation(miasto)`; miasto poza ekranem → sama nazwa, kamery nie ruszać.
- **`CelebrationQueue`:** jedna naraz, kolejka max 3, priorytet `CountryEntered` > `CityDiscovered`; reszta czeka. Aplikacja w tle → zdarzenia przepadają (bez `replay`) — powiadomienie z E6 pokaże licznik.
- **Dźwięk:** bez pliku audio — `AudioTrack` z wygenerowanym 0.3 s dźwiękiem (dwie sinusoidy 660→880 Hz, wykładnicze wygaszanie, głośność 0.25). Nie grać, gdy `AudioManager.ringerMode != RINGER_MODE_NORMAL` lub ustawienie „Dźwięk” wyłączone (ustawienie powstaje w E10; do tego czasu stała `true`).
- **Ręczne „Odkryj”** (wyszukiwarka / tap) też puszcza tę samą animację.
- **Ikonki miast — upraszczam względem POMYSLY:** nie robię szarych sylwetek z kafelków (id z kafelków ≠ id z Photona, a tysiące ikon to bodźce). Nieodkryte miasto = zwykła etykieta stylu na mgle (już jest). Odkryte = mała kolorowa kropka z obwódką (własne źródło `discovered-places` z `unlocked_place`, `CircleLayer` r=5, kolor kontynentu, biała obwódka 2) widoczna od zoomu 5. Zapisać w §4.
- **Wieżyczki** → E13.
- **„Cofnij”:** w `PlaceDetailSheet` dla miast `AUTO` przycisk tekstowy „To pomyłka — zakryj” (z potwierdzeniem); `ToggleRevealUseCase` ma przestać odmawiać dla `Source.Auto`. Ślad GPS dalej nieusuwalny.

### [x] E6. Tryb podróży — **zrobione 2026-12-02** (paczka 2)
**Wynik:** build + testy OK. Brak zgód i auto-startu przy uruchomieniu (sprawdzone na emulatorze). Przycisk „Odkrywaj” / „• Podróż trwa” + arkusz („Tylko tu”, „Cała podróż” / „Zakończ podróż”), zgody dopiero przy kliknięciu (`TravelControls`). Podróż: GPS `HIGH_ACCURACY` (`LocationConfig.TRAVEL`), samo-wyłączenie (`TravelWindow`, ustawienia 1/3/7/14/bez limitu), powiadomienie „Dziś: N miast · X km”, „Podróż wstrzymana” przy odmowie systemu. Loty (`FlightDetector`, `flight_arc`, przerywany łuk `flights-line`). Migracja 7→8 (flight_arc, country_stamp, place_note) zgodna z `8.json`, przeszła na emulatorze na bazie v7. Podpowiedź wyjazdu (`SuggestTripUseCase`, karta). Z manifestu usunięte `ACCESS_BACKGROUND_LOCATION` i `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`; okna zgód w tle zdjęte z `MapViewModel`/`MapScreen`.
**Ważne:** stara wersja zostawiała `tracking_requested=true` — bez poprawki po aktualizacji każdemu włączałaby się nieskończona podróż. Klucz `trip_configured` + `isTripActive()`: takie „włączone” jest wyłączane.
**Model: Opus** — cykl życia usługi pierwszoplanowej, zgody i wznawianie po ubiciu procesu.
**Decyzje i pułapki na przyszłość:**
- Bez `ACCESS_BACKGROUND_LOCATION`: podróż = usługa pierwszoplanowa typu `location` uruchamiana z ekranu. Po restarcie telefonu/ubiciu procesu system może nie pozwolić wznowić → powiadomienie „Podróż wstrzymana. Otwórz Tripail, żeby wznowić.”, a `MainActivity.onStart` wznawia, jeśli intencja aktywna i nie wygasła.
- Migracja 7→8 zawiera już tabele na resztę planu: `flight_arc`, `country_stamp` (E8), `place_note` (E10). Nie dodawać ich drugi raz.
- `startForeground` musi zostać pierwszą instrukcją `onStartCommand`. Nie ruszać czterech mechanizmów przetrwania usługi opisanych w KDoc `TrackingService`.
- Do lotów czytaj `session.lastFix` bez limitu (`TrackingSession.bridgeableFix` ma limit 10 min).
- Podpowiedź wyjazdu = karta (nie dialog) przy wejściu na mapę: > 100 km od „domu” (najczęstszy `parentRes7` w `trail_point`), max raz na 24 h.
- Powiadomienie: kanał `IMPORTANCE_LOW`, „Dziś: N miast · X km” (`plurals`), akcja „Zakończ”.
**Do sprawdzenia na telefonie:** §2b T3, T4.

### [x] E7. Mapa jak winda — **zrobione 2026-12-02** (paczka 2)
**Wynik:** build + testy OK. Piętro Świat na MapLibre (`WorldRoute`, `applyWorldFloor`: morze `world-ocean`, kraje w kolorach kontynentów + `world-seam`, zero etykiet/mgły/granic). Tap w kontynent = od razu wjazd z przelotem (Europa wypełnia ekran — stały prostokąt bez Svalbardu/Islandii). Start na kraju (`ResolveStartLevelUseCase`: fix z sesji → ślad → miasta; stos World→Continent→Country), ekran startowy zdejmowany ze stosu, Wstecz na Świecie = wyjście. Zoom: Świat/Kontynent zablokowane (`lockFloor`), Kraj/Region swobodnie (min = kadr − 0.3); szczypanie = winda (`FloorGesture`). Ostatnie 3 miejsca jako chipy w pustej lupce (`RecentPlacesStore`). Sprawdzone na emulatorze: Świat, tap Europa, start na Polsce, Wstecz ×2, lupka „Italia” + chip „Włochy”.
**Naprawione po drodze:** ustawienie granicy kamery (`setLatLngBoundsForCameraTarget`) w trakcie lotu przerywało lot → granica jest teraz nakładana po wylądowaniu.
**Model: Opus** — przebudowa nawigacji, gestów i największego pliku (`TripailMapSurface`).
**Decyzje i pułapki na przyszłość:**
- Piętra Świat i Kontynent: zoom zablokowany przez `setMinZoomPreference = setMaxZoomPreference`; gestów zoomu **nie wyłączać** (wyłączone nie dają zdarzeń skali) — intencję czyta `FloorGesture` z `addOnScaleListener`. Kolejność przy każdej zmianie sceny: odblokuj zakres → animacja kamery → `onFinish` → zablokuj.
- Granicę kamery (`setLatLngBoundsForCameraTarget`) nakładać dopiero po wylądowaniu — w trakcie lotu przerywa lot.
- Na Świecie ukryte są etykiety, mgła i granice; przy wyjściu przywracaj tylko etykiety, których `applyLabelPolicy` nie chowa na stałe.
- „Wstecz” na Świecie = wyjście z apki (ekran startowy zdjęty ze stosu, `popUpTo(Loading){inclusive}`).
- Globus → E13.
**Do sprawdzenia na telefonie:** §2b T5. **Błędy:** §2b P5, P6.

### [x] E8. Statystyki + paszport — **zrobione 2026-12-09** (paczka 3)
Cel: liczniki-kolekcje (miasta, regiony, kraje) i % „okolic” zamiast % powierzchni, paszport z pieczątkami krajów, wibracja przy mieście i kraju. Zakres = instrukcja niżej.
**Wynik:** build + wszystkie testy OK. Karta kraju „12 miast · pasek · 34% okolic · regiony 5/16”, karta regionu „3 miasta” + pasek, karta kontynentu „4 kraje” (liczniki dopełniają się progresywnie — `ObserveCollectionStatsUseCase` emituje po każdej paczce 24 zapytań o kafle). Paszport (ikona osoby, bez przycisków bocznych na tym ekranie), pieczątka wjeżdża przy wejściu do nowego kraju (sprawdzone na emulatorze: PL przez „Tylko tu”, CZ przez podróż, Ostrawa). Wibracja (`Haptics`) przy mieście i kraju, `VIBRATE` w manifeście `:ui`. `CommunityDialog` + `isCommunityOpen` usunięte.
**Syntetyczny ślad (wymóg planu):** Kraków→Gdańsk + Wrocław→Lublin (~870 km) = **5,1% okolic Polski** na rozdzielczości 5 (`AreaShareTest`, zgrubny obrys Polski) — ≥ 5%, więc zostajemy przy res 5 (bez schodzenia na res 4).
**Odstępstwa od instrukcji (decyzje):**
- `StampCountryUseCase` sprawdza kraj przy zmianie komórki **res 9** (nie 5): komórka res 5 ma ~16 km, więc Cieszyn i Český Těšín (900 m) siedzą w jednej i przejście granicy nigdy by nie zostało zauważone. Koszt dalej mały (jedno zapytanie na ~350 m).
- Regiony w paczce są „rozbite” na wyspy (`adm1_code#N`) — liczniki porównują `BoundaryFields.baseRegionId` (bez sufiksu), `BoundaryGeometrySource.regionIds` zwraca bazowe id.
- Miasto → kraj/region przez `featureAt` (zapamiętane per miasto), nie przez `rings` + `pointInPolygon` — jedna ścieżka dla kraju, regionu i komórek.
- Środek odkrytego miasta zawsze liczy się do „okolic” (koło kilkukilometrowe nie zawiera środka komórki res 5, więc samo wypełnienie dałoby 0).
- Pasek pokazuje min. 1%, gdy cokolwiek odkryto (0% obok miasta wyglądało jak błąd).
- Karta kontynentu stoi teraz na papierowej karcie (`PanelCard`), nie na samej mapie.
**Uwaga na testy:** współrzędne z instrukcji (Cieszyn → Czeski Cieszyn) **nie dają pieczątki CZ**: uproszczone granice Natural Earth (z 12% uproszczeniem) przesuwają granicę o kilka km, a Czeski Cieszyn wypada po polskiej stronie. Do testu CZ użyj Ostrawy (49.8209, 18.2625). Emulator: fused GPS odświeża się co 10–15 s — fixy co ~6 s, nie szybciej.

#### E8 — instrukcja wykonawcza
**Model: Sonnet** — dobrze opisane, dość odrębne kawałki (liczniki, ekran paszportu, pieczątki na Canvas); Opus tylko, jeśli liczby „okolic” wyjdą dziwnie.
**Pliki:**
- zmienić: `domain/usecase/ObserveAreaCoverageUseCase.kt`, `domain/geo/CoverageResolutionPolicy.kt` (+test), `ui/explore/components/AreaStatsPanel.kt`, `ui/explore/{Country,Region,Continent}ViewModel.kt`, `ui/shell/chrome/TripailTopBar.kt` (`TripailSideActions`: ikona osoby → paszport), `ui/navigation/{Routes,TripailNavHost}.kt`, `app/service/TrackingService.kt`, stringi (`plurals`).
- utworzyć: `domain/usecase/ObserveCollectionStatsUseCase.kt`, `domain/usecase/StampCountryUseCase.kt`, `domain/repository/CountryStampRepository.kt` + `data/local/CountryStampEntity.kt` (tabela już w migracji 7→8) + impl, `ui/passport/PassportScreen.kt`, `ui/passport/PassportViewModel.kt`, `ui/passport/StampCanvas.kt`, `ui/celebration/Haptics.kt`.
- wycofać: `ui/map/components/CommunityDialog.kt` i `chrome.isCommunityOpen` (społeczność → E13).

**Decyzje techniczne:**
- **Karta kraju (jedna liczba, zmiana 3 i 6):** duże „12 miast” (bez mianownika), pod spodem cienki pasek i mały tekst „34% okolic · regiony 5/16”. Nic więcej. Karta regionu: „3 miasta” + pasek %. Karta kontynentu: „4 kraje”. Brak danych = 0 i zwykły pasek (VISION).
- **Miasta w kraju:** `unlocked_place` nie ma kodu kraju → licz przez punkt-w-wielokącie środka miasta względem granic kraju (`BoundaryGeometrySource.rings` + `GeometryOps.pointInPolygon`), wynik w pamięci per `placeId`.
- **% = „okolice”:** stała rozdzielczość H3 **5** (~250 km²) dla krajów, **6** dla regionów i krajów z < 40 komórkami res 5. Licznik: rodzice res 5/6 z `observeFar()` (res 7 → `parentOf`), środki miast, komórki ręcznie odkrytych regionów. Słowo w UI: „okolice”. Po implementacji policz na syntetycznym śladzie (Kraków→Gdańsk + Wrocław→Lublin) i zapisz wynik tutaj; jeśli < 5% → przejdź na res 4 dla krajów > 100 tys. km².
- **Regiony n/m:** m = liczba ADM1 kraju z kafli; n = regiony z ≥ 1 odkrytą komórką res 6 lub odkryte ręcznie. Mapowanie komórka→region licz leniwie i trzymaj w pamięci.
- **Kraje / pieczątki:** `StampCountryUseCase` wołany w `TrackingService.onFix`, w `DiscoverHereUseCase` i w imporcie (E9). Punkt-w-wielokącie jest drogi → sprawdzaj tylko, gdy zmieniła się komórka res 5 fixa; trzymaj ostatni kraj. Nowy kraj → `country_stamp(iso2, firstAt)` + `DiscoveryEvent.CountryEntered`. **Ręczne „Odkryj” z wyszukiwarki nie daje pieczątki** (paszport = fizyczna obecność).
- **Paszport** (ekran z bocznej ikony): siatka 2 kolumny, sortowanie po dacie. `StampCanvas`: kształt z `hash(iso2) % 3` (koło / zaokrąglony prostokąt / ośmiokąt), podwójny obrys w kolorze kontynentu, nazwa kraju wersalikami, data `MM.RRRR`, obrót ±6° z hasha, krycie 0.85 (wygląd tuszu), tło strony = papier `#E9DDC2`. Żadnych grafik z sieci, flaga-emoji mała w rogu (jest `CountryFlag.kt`). Pusty stan: „Tu pojawią się pieczątki z krajów, które odwiedzisz.”
- **Celebracja kraju:** przez `CelebrationQueue` z E5 — pieczątka wjeżdża ze skalą 1.4→1 i lekkim obrotem (0.4 s), trzymanie 1.2 s. Kraj przed miastem.
- **Wibracja (`Haptics`):** `VibrationEffect.createPredefined(EFFECT_TICK)` (API 29+, niżej `createOneShot(30)`), tylko miasto i kraj, tylko gdy ustawienie włączone. Uprawnienie `VIBRATE` do manifestu.

**Pułapki:** przeczytaj `BoundaryGeometrySource`, `BoundaryMatcher`, `AtlasRepository` zanim napiszesz wyszukiwanie kraju — część już istnieje. `ObserveAreaCoverageUseCase` ma pamięć podręczną mianowników zależną od rozdzielczości — po zmianie polityki stare wiersze `area_stats` same się nadpiszą (porównanie `cached.resolution`). Polskie liczby mnogie: `one` miasto, `few` miasta, `many` miast.

**Testy:** `ObserveCollectionStatsUseCaseTest`, `CoverageResolutionPolicyTest` (nowe progi), `StampCountryUseCaseTest` (ta sama komórka → brak ponownego sprawdzania; nowy kraj → jedno zdarzenie; ten sam kraj drugi raz → nic).

**Emulator / zrzuty:** fixy Cieszyn (49.7497, 18.6355) → Czeski Cieszyn (49.7461, 18.6261) → animacja pieczątki CZ; karta Polski z liczbami; paszport z 2–3 pieczątkami i pusty paszport; to samo po angielsku.

### [x] E9. Import historii — **zrobione 2026-12-18** (paczka 3)
Cel: wczytanie dawnych podróży — ze zdjęć (opcja główna) i z eksportu Osi czasu Google (druga), wszystko lokalnie. Zakres = instrukcja niżej.
**Wynik:** build + testy OK (`GoogleTimelineParserTest` 7 — cztery formaty + śmieci, `ImportHistoryUseCaseTest` 11, `PhotoLocationReaderTest` 6). Na emulatorze: karta „Masz już za sobą podróże?” → ekran importu → Z Google → systemowy wybór pliku → `Timeline.json` (z `data/src/test/resources/timeline/`) → „Odkryto 4 nowe miejsca i 0 miast” → „Pokaż mapę”. **Nie sprawdzone:** import ze zdjęć (tylko testy jednostkowe — do sprawdzenia na telefonie) i prawdziwy eksport Google (nie mamy; formaty wg opisów społeczności, nie dokumentacji Google).
**Decyzje:**
- Parser nie dopasowuje kształtów, tylko rozpoznaje, czym coś *jest*: każdy obiekt z szerokością/długością (E7, liczby, `"50.06°, 19.93°"`, `"geo:…"`) to punkt, czas bierze z najbliższego wpisu nad nim. Odporne na zmianę nazw kluczy. Punkt bez czasu jest pomijany.
- Punkty są przerzedzane przy wczytywaniu (< 80 m i < 10 min od poprzedniego), trzymane w tablicach prymitywnych; zapis paczkami po ~500 punktów w jednej transakcji (`UnlockAreaUseCase.importPaths`, zamiast planowanego `importPath` — transakcja na trasie byłaby minutami).
- Miasta: kandydaci = komórki res 6 z ≥ 3 punktami lub pobytem (max 200), 1 zapytanie/s, bez sieci → `AutoUnlockCityUseCase.Result.Offline` i komunikat. Pieczatki: raz na komórkę res 5 (max 1500), po kolei od najstarszej; `CountryStampRepository.add` przesuwa datę na wcześniejszą.
- „Uzupełnij ze zdjęć” czyta zdjęcia dodane po `lastPhotoImportAt` (`DATE_ADDED`), zapisywane tylko po pełnym przebiegu.
- Boczne przyciski (ustawienia/paszport) są ukryte na ekranach Paszport i Import — zasłaniały treść.
- **Uwaga Google Play:** `READ_MEDIA_IMAGES` podlega polityce uprawnień do zdjęć (lint ostrzega). Przy publikacji trzeba to uzasadnić albo przejść na Photo Picker (ale on nie daje `ACCESS_MEDIA_LOCATION` dla całej galerii).

#### E9 — instrukcja wykonawcza
**Model: Sonnet** — parser z plikami testowymi i prosty ekran to praca według specyfikacji, łatwa do sprawdzenia testami.
**Pliki:**
- utworzyć: `domain/importer/HistoryImporter.kt` (interfejsy `PhotoLocationSource`, `TimelineFileParser` + `ImportedPoint(lat, lng, atMs)`), `domain/usecase/ImportHistoryUseCase.kt`, `data/importer/PhotoLocationReader.kt`, `data/importer/GoogleTimelineParser.kt`, `data/di/ImportModule.kt`, `ui/importer/ImportScreen.kt`, `ui/importer/ImportViewModel.kt`, pliki testowe `data/src/test/resources/timeline/*.json`.
- zmienić: `ui/navigation/{Routes,TripailNavHost}.kt`, `ui/settings/SettingsScreen.kt` (wiersze „Uzupełnij ze zdjęć”, „Wczytaj z Google”), `app/AndroidManifest.xml` (`READ_MEDIA_IMAGES`, `READ_EXTERNAL_STORAGE` z `maxSdkVersion=32`, `ACCESS_MEDIA_LOCATION`), `gradle/libs.versions.toml` + `data/build.gradle.kts` (`androidx.exifinterface`), `domain/usecase/UnlockAreaUseCase.kt` (`importPath`).

**Decyzje techniczne:**
- **Wejścia (zmiana 4 i 10):** (a) po pierwszym pokazaniu mapy karta „Masz już za sobą podróże? Wczytaj je ze zdjęć.” [Wczytaj] [Nie teraz] — raz, nie blokuje; (b) na stałe w Ustawieniach. Ekran importu: dwa duże przyciski „Ze zdjęć” (główny) i „Z Google” (drugorzędny) + zdanie „Wszystko zostaje na Twoim telefonie.”
- **Zdjęcia:** `MediaStore.Images` (kolumny `_ID`, `DATE_TAKEN`), dla każdego `MediaStore.setRequireOriginal(uri)` → `ExifInterface(stream).latLong`. Bez `ACCESS_MEDIA_LOCATION` + `setRequireOriginal` Android **wycina GPS z EXIF** — to najczęstszy błąd. Android 14 „wybrane zdjęcia” → pracuj na tym, co dano. Pomiń (0,0) i brak daty (użyj `DATE_ADDED`). Zapamiętaj `lastPhotoImportAt` → „Uzupełnij” skanuje tylko nowsze. Postęp „1 240 / 5 300”, można przerwać.
- **Google — przed kodowaniem sprawdź aktualne formaty (WebFetch)**; parser strumieniowy (`android.util.JsonReader`, pliki bywają > 100 MB — nie ładować do pamięci), tolerancyjny, rozpoznaje po kluczach:
  1. nowy eksport z telefonu `Timeline.json`: `semanticSegments[]` → `timelinePath[].point` („50.06°, 19.93°”), `visit.topCandidate.placeLocation.latLng`, `activity.start/end.latLng`, czas `startTime` (ISO);
  2. stary Takeout `Records.json`: `locations[]` → `latitudeE7`, `longitudeE7`, `timestamp` lub `timestampMs`;
  3. miesięczne pliki Semantic Location History: `timelineObjects[]` → `placeVisit.location.latitudeE7/longitudeE7`, `activitySegment.startLocation/endLocation`, `waypointPath.waypoints[].latE7/lngE7`;
  4. eksport z iOS: tablica w korzeniu, współrzędne jako `"geo:50.06,19.93"`.
  Nieznany plik → „Nie rozpoznaję tego pliku. Wybierz plik eksportu Osi czasu Google (.json).”
- **Instrukcja Google** na ekranie (3 kroki, zwykły tekst): „1. Ustawienia telefonu → Lokalizacja → Usługi lokalizacyjne → Oś czasu. 2. Eksportuj dane osi czasu. 3. Wróć tu i wybierz zapisany plik.” + przycisk „Wybierz plik” (`OpenDocument`, `*/*`).
- **Zapis:** punkty posortowane po czasie; kolejne oddalone < 2 km i < 10 min → ten sam segment (`UnlockAreaUseCase.importPath`, tryb `UNKNOWN`, nowe `segmentId` z czasu) — wtedy import wygląda jak korytarze, nie rozsypane kropki; reszta jako pojedyncze (`SEGMENT_SINGLE`). Wstawianie paczkami po 500.
- **Miasta z importu:** kandydaci = komórki res 6 z ≥ 3 punktami lub wizytą (`visit`/`placeVisit`); max 200 na import; reverse geocode **1 zapytanie/s** (regulamin Photona), w tle, z postępem „Szukam miast… 12/80”, przerywalne; bez sieci → pomiń z informacją. Reguła „w środku” jak w E5, bez postoju. Bez celebracji — jedno podsumowanie.
- **Pieczątki:** import też stempluje kraje (`StampCountryUseCase`) z datą punktu, bez animacji.
- **Wynik:** „Odkryto 1 240 nowych miejsc i 18 miast.” + „Pokaż mapę”.

**Pułapki:** `kotlinx.serialization` z całym drzewem na 100 MB = OOM. Daty: ISO z offsetem (`OffsetDateTime.parse`, API 26 OK) i milisekundy jako string. `FogComposer` po dużym imporcie przeliczy wszystko raz — w tym czasie pokaż „Rysuję mapę…”. Nie proś o zgodę na zdjęcia przed kliknięciem „Ze zdjęć”.

**Testy:** `GoogleTimelineParserTest` — po jednym małym pliku na każdy z 4 formatów + plik-śmieć; `ImportHistoryUseCaseTest` (segmentacja 2 km/10 min, deduplikacja, limit kandydatów); `PhotoLocationReader` — logika filtrowania na atrapie kursora.

**Emulator:** `adb push` pliku testowego `Timeline.json` do `/sdcard/Download/`, przejście przez systemowy wybór pliku, zrzut wyniku i mapy. **Zdjęć z GPS nie da się wiarygodnie przygotować na emulatorze** — zaznacz w podsumowaniu „import ze zdjęć: tylko testy jednostkowe, do sprawdzenia na telefonie”. Prawdziwego eksportu Google też nie mamy — napisać to użytkownikowi wprost.

### [x] E10. Dodatki — **zrobione 2026-12-18** (paczka 3)
Cel: tryb nocny z lampionami, jeden panel „W okolicy / co tu zobaczyć”, notatki do miejsc, „Moja historia” (▶), ekran ustawień. Zakres = instrukcja niżej. **Przy okazji poprawki z §2b: P1, P2, P6.**
**Wynik:** build + testy OK (`ObserveNearbyUseCaseTest`, `WikipediaResponseDecodingTest`, `PlaceNoteDaoTest`, `AppSettingsDataStoreTest`). Sprawdzone na emulatorze: noc (granatowe karty, kremowy tekst, złoty pasek), ustawienia (5 pozycji + dwa wiersze importu), „W okolicy” dla Warszawy na prawdziwej Wikipedii (3 pozycje z miniaturami + „Więcej”), „Moja historia” (miesiąc zmienia się do dziś, dotknięcie kończy). Pieczatka Polski ma datę 03.2024 z importu (data przesunięta na wcześniejszą).
**Decyzje / odstępstwa:**
- „Dni auto-wyłączenia” zostają w `TrackingIntentRepository` (tam były od E6) — `AppSettingsRepository` ma tylko dźwięk, wibrację i tryb nocny.
- Ustawienia: chipy zamiast list radio (młodsze, wszystko na jednym ekranie). Wiersze importu pod kreską.
- Noc = `CartoonStyle.night()` (karta `#1C2038`, tekst `#F3EBDD`, złoty akcent); cała apka bierze `night` z jednego miejsca (`TripailApp`), także mgła i lampiony. P1: nocą welon `lightOpacityNight` 0.12, złoty brzeg grubszy i jasniejszy. P2: podpis kontynentu stoi teraz na karcie (`PanelCard`), nie na mgle.
- Lampiony: poświata nocna kolor `#FFB84D`, krycie podniesione z 0.55 do **0.8** (z bliska ledwo widać — plan to przewidywał), jądro `#FFE3A3`. Z daleka (zoom ~5) dobrze widoczne; z bliska subtelne.
- „W okolicy”: filtr jednostek administracyjnych po początku opisu („Village in…”, „County in…”, diecezje, gminy). Sprawdzone zapytaniem w 3 miejscach: Kraków i Siena dobre; wieś pod Łowiczem zwracała powiat/gminę/diecezę z opisem (stary filtr „bez zdjęcia i bez opisu” ich nie łapał) — stąd dodatkowy filtr. Miniatury ładowane bez Coil (`URL` + `LruCache` 24).
- Wikipedia ma własnego klienta HTTP z `User-Agent: Tripail/2.0 (Android)`; współdzielony klient Photona podpisuje się adresem kontaktowym i tam nic z tego nie wycieka.
- „Moja historia”: klatka wybierana według **zegara**, nie licznika (wolna klatka = pominięte kolejne, „krok > 200 ms” rozwiązuje się samo); jeden `FogComposer` na całe odtwarzanie (`ObserveFogGeoJsonUseCase.snapshot(input, until, composer)`); w trakcie chowa się pasek i dolna karta. Przycisk ▶ jest w Paszporcie (tylko gdy są pieczatki).
- P6: kraj i region kliknięty na mapie trafiają do „Ostatnich” (`rememberCountry/rememberRegion`). Region zapamiętany ze środkiem ramki — przy wklęsłym regionie środek może wypaść poza nim i chip nie otworzy go po kliknięciu (kraj działa zawsze, bo ma kod).
- Naprawione przy okazji: karta miasta zostawała nad ekranem Ustawień/Paszportu — panel miejsca jest teraz tylko na mapie.
- **Nie sprawdzone:** notatka (zapis przy utracie fokusu) tylko testem DAO; udostępnianie notatki; wibracja i dźwięk w ustawieniach (przełączniki wpięte w `Haptics.enabled`/`DiscoverySound.enabled`, bez sprawdzenia na telefonie).

#### E10 — instrukcja wykonawcza (zakres po zmianach 7 i 12)
**Model: Sonnet** — kilka małych, niezależnych funkcji; wyjątek: „Moja historia” (wydajność kompozytora) — jeśli się tnie, oddać Opusowi.
Robimy: tryb nocny z lampionami, jeden panel „W okolicy / co tu zobaczyć”, notatki, „Moja historia” (▶), ustawienia. **Nie ma** przełącznika „tryb spokojny”.

**Pliki:**
- utworzyć: `domain/settings/AppSettingsRepository.kt` + `data/settings/AppSettingsDataStore.kt` (`sound`, `vibration`, `nightMode: AUTO|ON|OFF`, `autoOffDays`), `data/network/WikipediaApi.kt`, `data/repository/NearbyRepositoryImpl.kt` + `domain/repository/NearbyRepository.kt`, `domain/usecase/ObserveNearbyUseCase.kt`, `domain/repository/PlaceNoteRepository.kt` + `data/local/PlaceNoteEntity.kt` + impl, `ui/nearby/NearbySheet.kt`, `ui/history/HistoryPlayback.kt` (+ViewModel).
- zmienić: `ui/settings/SettingsScreen.kt`, `ui/map/host/TripailMapSurface.kt` (lampiony), `ui/TripailApp.kt` (`night` z ustawienia), `ui/theme/{Theme,Color,CartoonStyle}.kt` (ciemne kolory paneli), `ui/map/components/PlaceDetailSheet.kt`, `ui/travel/DiscoverSheet.kt` (link „W okolicy”), `ui/passport/PassportScreen.kt` (przycisk ▶), `domain/usecase/ObserveFogGeoJsonUseCase.kt`, `data/di/NetworkModule.kt`.

**Decyzje techniczne:**
- **Ustawienia** (cały ekran, 5 wierszy, nic więcej): Język · Wygląd mapy (Automatycznie / Dzień / Noc) · Dźwięk · Wibracja · Podróż wyłącza się po (1/3/7/14 dni/nigdy); pod kreską: Uzupełnij ze zdjęć · Wczytaj z Google.
- **Noc:** „Automatycznie” = systemowy tryb ciemny (nie liczymy zachodu słońca — prostsze i przewidywalne). Paleta mgły już jest (`applyFogPalette`). Karty i paski: ciemny granat `#1C2038`, tekst `#F3EBDD`, akcent złoty `#FFD38A`; sprawdź kontrast każdego tekstu.
- **Lampiony:** źródło `lanterns` = punkty odkrytych miast z właściwością `r` (promień w km / 40). `CircleLayer` poświata: `#FFB84D`, `circle-blur 1`, krycie 0.55, promień `interpolate(exponential 2, zoom, 6 → r·4, 12 → r·256)`; jądro: `#FFE3A3`, blur 0.6, promień 4→10 px. Tylko nocą, nad mgłą, pod etykietami. Prototyp miał je za słabe — jeśli na zrzucie ledwo widać, podnieś krycie poświaty do 0.7.
- **Jeden panel (zmiana 12)** `NearbySheet`, dwa wejścia: link „W okolicy” w arkuszu „Odkrywaj” (wokół gracza) i sekcja „Co tu zobaczyć” w `PlaceDetailSheet` (wokół miasta). Źródło: Wikipedia `action=query&generator=geosearch&ggscoord=lat|lng&ggsradius=10000&ggslimit=30&prop=coordinates|pageimages|description&pithumbsize=200&format=json`, host `{pl|en}.wikipedia.org` wg języka apki. „W okolicy”: 5 zapytań (środek + 4 punkty 20 km na N/E/S/W), scalone, **tylko miejsca poza odkrytym terenem** (`UnlockedAreaRepository.isKnown(komórka)` = fałsz), sortowanie po odległości, wiersz: miniatura · nazwa · „12 km stąd”. Na ekranie **max 3** + „Więcej” (rozwija do 10). Tap → kamera leci do miejsca. `User-Agent`: `Tripail/2.0 (Android)` — bez żadnych danych osobowych. Pamięć podręczna w RAM na sesję. Brak sieci → „Brak internetu — spróbuj później.”
- **Notatki:** pole tekstowe w `PlaceDetailSheet` tylko dla odkrytych miast („Dopisz, co tu było fajne”), zapis przy utracie fokusu do `place_note`. Ikona „Udostępnij” → `ACTION_SEND` tekstem „Kraków — moje notatki:\n…”. Bez serwera.
- **Moja historia:** przycisk ▶ w Paszporcie → mapa w kadrze kraju gracza, 60 kroków w ~12 s od pierwszego `discoveredAt` do dziś, u góry duży napis „marzec 2024”. Dotknięcie = stop i powrót do „teraz”. Technicznie: `ObserveFogGeoJsonUseCase.snapshot()` — **zmień je, by przyjmowało jeden `FogComposer` na całe odtwarzanie** (dziś tworzy nowy przy każdym wywołaniu → zero cache’u → za wolno); `MapHostState` dostaje `fogOverride`. Jeśli krok > 200 ms → zmniejsz liczbę kroków, nie blokuj wątku UI.

**Pułapki:** geosearch zwraca też ulice, szkoły, przystanki — sprawdź jakość w 3 miejscach (Kraków, wieś pod Łowiczem, Siena); jeśli śmieci, odfiltruj wyniki bez miniatury **i** bez opisu. Wikipedia wymaga niepustego `User-Agent`. `PlaceDetailSheet` nie może urosnąć ponad ~60% ekranu — sekcje zwijane.

**Testy:** `ObserveNearbyUseCaseTest` (filtr „nieodkryte”, limit 3, sortowanie), dekodowanie odpowiedzi Wikipedii (wzór: `PhotonResponseDecodingTest`), `PlaceNoteRepository` (DAO, Robolectric), `AppSettingsDataStore` wartości domyślne.

**Emulator / zrzuty:** `adb shell cmd uimode night yes` → mapa nocna z lampionami nad 2 miastami; ustawienia (dzień i noc); „W okolicy” z 3 pozycjami; karta miasta z notatką; klatka z „Mojej historii”.

### [-] E11. Społeczność — przeniesione do E13 (zmiana 11). Nie robić.

### [x] E12. Szlif — **zrobione**: część 1 (teksty PL/EN + P4) 2026-12-18, część 2 (ekran startowy, ikona, offline, kopia, przegląd wyglądu, porządki, P3, P5, P8) 2026-12-25
Cel: teksty PL/EN i porządki (Sonnet), nowy ekran startowy „papier i tusz” + ikona i surowy przegląd wyglądu (Opus). Zakres = instrukcja niżej. **Przy okazji poprawki z §2b: P4 (teksty), P3, P5, P7 (wygląd).**

#### E12 — instrukcja wykonawcza
**Model: Opus** — teksty i porządki zrobi Sonnet, ale nowy ekran startowy, logo i surowy przegląd wyglądu wymagają lepszego oka i szczerej oceny.
**Pliki:** `ui/src/main/res/values*/strings.xml`, `app/src/main/res/values*/strings.xml`, `ui/loading/TripLoadingScreen.kt`, `ui/loading/components/{TripailLogo,SlingshotState}.kt`, `ui/components/WavePatternBackground.kt`, `app/src/main/res/mipmap-*/ic_launcher*` + `drawable/ic_launcher_foreground.xml`, `app/AndroidManifest.xml`, nowy `app/src/main/res/xml/data_extraction_rules.xml`, `ui/TripailApp.kt` (baner offline), `README.md`, `docs/TRIPAIL_VISION.md`, `TODO.md`.

**1. Teksty PL/EN**
- Grep zakazanych słów w obu językach: `powiat|gmina|heks|hex|H3|komórk|cell|GeoJSON|indeks`.
- Jeden słownik, wszędzie te same słowa: Odkrywaj / Explore · Tylko tu / Just here · Cała podróż / Whole trip · Podróż trwa / Trip in progress · Zakończ podróż / End trip · Odkryj / Reveal · Zakryj / Cover · Paszport / Passport · W okolicy / Nearby · okolice / areas · Uzupełnij ze zdjęć / Fill in from photos · Moja historia / My story.
- Styl: zwykłe zdania, bez wykrzykników, bez żargonu, najwyżej 2 linie; przyciski 1–2 słowa. Każdy klucz w obu plikach (porównaj listy kluczy skryptem).

**2. Ekran startowy i logo (decyzja bez pytania — kierunek „papier i tusz”, spójny z mgłą)**
- Obecny jest słaby: białe „Trip” na jasnoniebieskim jest nieczytelne (zrzut 2026-11-14), fale i proca to inny styl niż reszta.
- Nowy: tło papier `#E9DDC2` z ziarnem; napis „Tripail” szeryfowy, tusz `#4E3B26`; pod nim okrągłe „okno” w papierze z kolorowym fragmentem mapy (kolory kontynentów) i postrzępionym brzegiem tuszu, które powoli rośnie podczas ładowania (to jest wskaźnik postępu — prawdziwa gotowość, nie timer). Bez procy, bez fal.
- **Bez przycisku „Wejdź”**: gdy gotowe (min. 0.8 s, żeby nie mignęło) → samo przejście na mapę. Świadoma zmiana VISION poziom 0 (mniej kliknięć, zmiana 1). Błąd ładowania → jedno zdanie + „Spróbuj ponownie”.
- Pierwsze uruchomienie: język → jeden ekran: „Twój świat jest zakryty mgłą. Znika tam, gdzie byłeś.” + „Wszystko zostaje na Twoim telefonie.” + przycisk „Zaczynamy” → mapa.
- Ikona (adaptacyjna, wektor): tło papier, na pierwszym planie okrągłe okno z kolorową mapą i kreską tuszu. Sprawdź maskę koła i kwadratu.

**3. Brakujące drobiazgi z 0.4**
- **Offline:** `MapView.addOnDidFailLoadingMapListener` → wąski, spokojny pasek u góry „Brak internetu — mapa wróci, gdy będzie sieć.” (znika sam). Wyszukiwarka: „Nie udało się wyszukać. Spróbuj za chwilę.”
- **Kopia zapasowa:** `android:allowBackup="true"` + `dataExtractionRules` obejmujące bazę `tripex_pose.db` i DataStore (cloud-backup i device-transfer). W ustawieniach jedna linia tekstu: „Twoja mapa jest w kopii zapasowej telefonu.”
- **Dostępność:** skala czcionki 1.3 (`adb shell settings put system font_scale 1.3`) — nic się nie ucina; cele dotyku ≥ 48 dp; `contentDescription` na ikonach.

**4. Przegląd wyglądu (surowo, jak projektant)**
- Macierz zrzutów: {PL, EN} × {dzień, noc} dla: Świat, Kraj z kartą, arkusz „Odkrywaj”, karta miasta, Paszport, Ustawienia. Do tego mały ekran (`wm size 720x1280`, `wm density 320`) i duży (`wm size 1440x3120`, `wm density 560`) dla mapy i paszportu; potem `wm size reset; wm density reset; settings put system font_scale 1.0`.
- Szukaj: nierówne marginesy (siatka 8 dp, karty 16/24 dp), tekst < 14 sp, ucięte napisy (zwłaszcza EN/PL długie nazwy), więcej niż 1 akcent kolorystyczny na ekran, elementy pod paskiem systemowym, różne promienie zaokrągleń i cienie między ekranami.
- Popraw to, co słabe, przed końcem; resztę wypisz uczciwie.

**5. Porządki:** `ktlintCheck detekt` (ostrzeżenia tylko w nowym kodzie), README (bez klucza MapTiler, nowy opis działania), VISION zaktualizowana do stanu faktycznego (lista świadomych zmian z 0.3 + 0.4), `TODO.md` — usunąć lub skrócić do odsyłacza do tego pliku, `versionName` → `2.0.0`.

**6. Raport końcowy dla użytkownika (po polsku, punkty):** zrzuty najważniejszych ekranów · co zrobione · decyzje podjęte samodzielnie (z §4) · co nie działa / nie było jak sprawdzić (szczypanie, zdjęcia z GPS, prawdziwy eksport Google, pliki do ręcznego usunięcia) · szczera ocena: co ładne, co dalej brzydkie.

### [ ] E13. Na później (nie robić bez prośby; każdy punkt = osobna decyzja użytkownika)

Każdy punkt dopiero po osobnej zgodzie użytkownika. „Kompas ciekawości” = scalony z „W okolicy” (E10). Tu są też: globus, wieżyczki, shader AGSL, społeczność (dawne E11).

#### E13 — rozpiska punktów (zarys; każdy punkt dopiero po osobnej zgodzie użytkownika)
Format: **Pliki** · **Decyzja** · **Pułapka** · **Sprawdzenie** · **Model**. Ścieżki nowych plików to propozycje. Zanim zaczniesz punkt, przeczytaj wskazane istniejące pliki — po E5–E12 mogły się zmienić. Każdy punkt z bodźcem (animacja, dźwięk, karta) musi mieć wyłącznik lub być cichy domyślnie (§0.1).

**Wygląd / klimat**
- **Słoje drzewa.** Pliki: `domain/geo/FogComposer.kt`, `ui/map/host/TripailMapSurface.kt`. Decyzja: nie ruszać mgły — dodać osobne źródło `age-wash` z 3 pasmami wieku (>1 rok, >3 lata, >6 lat) jako półprzezroczystą sepię **nad** odkrytym terenem (krycie 0.08/0.16/0.24), liczone z `discoveredAt` segmentów. Pułapka: łamie zasadę „odkryte zawsze żywe” — efekt ma być ledwo widoczny, a młodsze pasmo musi wycinać starsze (unia per pasmo, różnica). Sprawdzenie: test z punktami o 3 datach → 3 rozłączne kształty; zrzut ze sztucznie postarzonymi danymi. Model: Opus — kolejne operacje na geometrii w gorącej ścieżce kompozytora.
- **Pora roku w śladzie.** Pliki: jak wyżej. Decyzja: robić tylko razem ze słojami, tym samym mechanizmem pasm (miesiąc XII–II → chłodny odcień 0.08), bez wzoru szronu (wzór „pływa” przy zoomie — §3). Pułapka: półkula południowa (odwrócić miesiące po znaku szerokości). Sprawdzenie: punkty z grudnia i lipca na zrzucie. Model: Sonnet — po słojach to kopia gotowego wzorca.
- **Nocne odkrycia.** Pliki: nowy `domain/geo/SunTimes.kt`, `FogComposer.kt`, `data/local/TrailPointEntity.kt` (kolumna `night`, migracja). Decyzja: flagę liczyć przy zapisie punktu algorytmem NOAA offline; rysować jako kolejne pasmo (granat 0.1). Pułapka: strefy czasowe — liczyć w UTC z długości geograficznej, nie z zegara telefonu; noc polarna. Sprawdzenie: test `SunTimes` na 4 znanych datach/miejscach (±5 min). Model: Sonnet — czysta funkcja z testami.
- **Pogoda odkrycia.** Pliki: nowy `data/network/OpenMeteoApi.kt`, `data/local/UnlockedPlaceEntity.kt` (`weatherCode`, migracja), `domain/usecase/UnlockPlaceUseCase.kt`, `ui/map/components/PlaceDetailSheet.kt`. Decyzja: jedno zapytanie przy odkryciu miasta, brak sieci = brak ikonki, nigdy nie blokuje odkrycia. Pułapka: import historii — nie pytać o pogodę wstecz dla setek miast. Sprawdzenie: test dekodowania + karta miasta z ikoną. Model: Sonnet — małe API i jedna kolumna.
- **Mgła czuje pogodę.** Pliki: `OpenMeteoApi.kt`, nowy `ui/weather/WeatherOverlay.kt`, `ui/TripailApp.kt`, ustawienia. Decyzja: nakładka Compose `Canvas` (60–100 kropli), odświeżanie co 30 min tylko przy otwartej mapie, **domyślnie wyłączone** (dodatkowy bodziec). Pułapka: stała animacja = bateria i przebodźcowanie; zatrzymywać po 20 s i przy `ON_STOP`. Sprawdzenie: wstrzyknięty kod pogody → zrzut; profil GPU bez spadków klatek. Model: Sonnet — odrębna nakładka.
- **Przelot 3D nad miastem.** Pliki: `ui/map/host/TripailMapSurface.kt`, `MapHostState.kt`, `ui/celebration/*`. Decyzja: po celebracji `easeCamera(pitch 60, bearing +30, zoom 15)` 3 s i powrót do zapisanej kamery; budynki `FillExtrusionLayer` z warstwy `building`; opcja w ustawieniach, domyślnie wyłączona. Pułapka: blokady zoomu pięter (E7) i `maxBounds` utną lot — odblokować na czas animacji i **zawsze** przywrócić, także po przerwaniu dotykiem; łamie VISION „miasto nie rusza kamery”. Sprawdzenie: odkrycie miasta → kamera wraca dokładnie do punktu wyjścia (porównać `cameraPosition`). Model: Opus — splata się z gestami i kolejką celebracji.
- **Shader AGSL (płynące chmury, prawdziwy papier).** Pliki: nowy `ui/map/host/FogShaderOverlay.kt`, `TripailMapSurface.kt`. Decyzja: najpierw 1-dniowy spike na osobnej gałęzi: `RuntimeShader` (API 33+) jako nakładka z maską mgły renderowaną do bitmapy co ruch kamery; niższe API zostaje przy obecnych warstwach. Pułapka: synchronizacja maski z kamerą MapLibre (opóźnienie 1 klatki = mgła „pływa” względem mapy) — jeśli nie da się zejść do zera, porzucić. Sprawdzenie: nagranie przesuwania mapy, brak rozjazdu; 60 kl./s. Model: Opus — ryzykowny eksperyment graficzny.
- **Globus.** Pliki: `TripailMapSurface.kt`, ustawienia. Decyzja: najpierw sprawdzić w changelogu MapLibre Android, czy `projection: globe` jest stabilne w używanej wersji; jeśli nie — nie robić obejść. Pułapka: `LatLngBounds`, `fitBounds` i warstwy mgły z ramką świata mogą zachowywać się inaczej na kuli. Sprawdzenie: przełącznik → piętro Świat jako kula, wejście w kontynent bez skoku. Model: Opus — zależy od nieznanego stanu biblioteki.

**Ślady i miejsca**
- **Prom.** Pliki: `domain/geo/TravelMode` (+`FERRY`), `TrackingService`/`UnlockAreaUseCase`, `FogComposer.kt`, `TripailMapSurface.kt`. Decyzja: punkt jest „na wodzie”, gdy nie leży w żadnym kraju (ten sam test co pieczątki, E8); 3 takie fixy z rzędu → segment FERRY rysowany przerywaną linią, bez czyszczenia mgły. Pułapka: jeziora, szerokie rzeki i zatoki leżą wewnątrz granic kraju — tam promu nie wykryje (zaakceptować). Sprawdzenie: trasa Gdańsk→Karlskrona przez `geo fix`. Model: Sonnet — rozszerzenie gotowego mechanizmu trybów.
- **Drogi jako trasy.** Pliki: `TripailMapSurface.kt`. Decyzja: tylko wizualnie i tylko z bliska — `queryRenderedFeatures` warstwy `transportation` w obrębie śladu, podświetlenie klas `motorway|trunk|primary`; bez zapisu, bez map-matchingu. Pułapka: zapytanie zwraca kawałki pociete kafelkami i tylko to, co na ekranie — efekt może być poszarpany; zrobić spike i pokazać użytkownikowi przed dalszą pracą. Sprawdzenie: zrzut przejazdu autostradą. Model: Opus — spike z niepewnym wynikiem.
- **Wieżyczki (znane punkty widokowe).** Pliki: nowy skrypt w `tools/atlas/`, `app/src/main/assets/viewpoints.json`, `domain/usecase/` (odkrycie przy < 300 m), `TripailMapSurface.kt` (ikona). Decyzja: paczka offline budowana raz skryptem z Overpass (`tourism=viewpoint` + `wikidata`), nie zapytania z telefonu. Pułapka: rozmiar i jakość danych (tysiące błahych punktów mimo filtra) — limit np. 5 000 na świat wg liczby wersji językowych Wikipedii. Sprawdzenie: fix pod znanym punktem → większe kółko 5 km. Model: Sonnet — skrypt danych + prosty warunek odległości.
- **Dom.** Pliki: `data/local/TrailPointEntity.kt` (zapytanie o najčzęstszą komórkę — jest od E6), ustawienia (ręczne „Tu jest mój dom”), `TripailMapSurface.kt` (ikona), karta statystyk. Decyzja: dom ustawiany ręcznie, automat tylko jako propozycja; „najdalej od domu” liczone przyrostowo i trzymane w DataStore. Pułapka: prywatność — dom nigdy nie trafia do udostępnianych obrazków ani kopii poza telefon. Sprawdzenie: test dystansu; ikona na zrzucie. Model: Sonnet — mały, zamknięty zakres.
- **Kraj offline.** Pliki: nowy `data/map/OfflineMapRepository.kt`, ekran w ustawieniach. Decyzja: MapLibre `OfflineManager`, zoom 0–10 (nie 12), pokazać rozmiar przed pobraniem. Pułapka: **najpierw sprawdzić regulamin OpenFreeMap dot. masowego pobierania** (WebFetch); jeśli zabronione — nie robić. Sprawdzenie: pobrać Luksemburg, tryb samolotowy, mapa działa. Model: Sonnet — gotowe API, główna praca to UI postępu.
- **Moje zdjęcia w miejscu.** Pliki: tabela `place_photo` (migracja), `ui/map/components/PlaceDetailSheet.kt`, nowy `data/photos/PlacePhotoStore.kt`. Decyzja: Photo Picker (bez uprawnień), kopia pomniejszona do `filesDir`, max 3 na miasto. Pułapka: URI z pickera wygasa — kopiować od razu; pliki uwzględnić w kopii zapasowej (rozmiar!). Sprawdzenie: dodać zdjęcie, ubić apkę, dalej widoczne. Model: Sonnet — standardowy wzorzec Androida.

**Nagroda = wiedza / podsumowania**
- **Ciekawostka po odkryciu.** Pliki: `data/network/WikipediaApi.kt` (jest od E10), `ui/celebration/DiscoveryCelebration.kt`. Decyzja: REST `page/summary/{tytuł}`, pierwsze zdanie, max 140 znaków, pod nazwą miasta; cache w Room. Pułapka: tytuł artykułu ≠ nazwa z Photona (homónimy) — brać tytuł z geosearch najbliższego środkowi miasta, nie z nazwy. Sprawdzenie: Kraków, Łowicz, Siena — sensowne zdania w PL i EN. Model: Sonnet — dokładka do istniejącego klienta.
- **Dziennik miesiąca.** Pliki: nowy `domain/usecase/MonthlySummaryUseCase.kt`, `ui/summary/MonthlyCard.kt`. Decyzja: szablon lokalny bez AI („3 nowe miasta, najdalej: Kraków”), karta na mapie raz w miesiącu, nigdy powiadomienie. Pułapka: pusty miesiąc — nie pokazywać nic (nie „0 miast”). Sprawdzenie: test use case’u na danych z dwóch miesięcy. Model: Sonnet — prosta agregacja.
- **Pocztówka z odkrycia.** Pliki: nowy `ui/share/PostcardRenderer.kt`, `PlaceDetailSheet.kt`, `FileProvider` w manifeście. Decyzja: `MapSnapshotter` z kadrem miasta + ramka rysowana na `Canvas` (nazwa, data, kolor kontynentu) → PNG w `cacheDir` → `ACTION_SEND`. Pułapka: snapshotter nie ma naszych warstw mgły — trzeba dodać je do stylu snapshotu albo zrobić zrzut żywej mapy (`MapView.snapshot`); atrybucja OSM musi być na obrazku. Sprawdzenie: plik PNG otwarty w galerii emulatora. Model: Sonnet — jeśli warstwy w snapshocie sprawią kłopot, Opus.
- **Plakat.** Pliki: jak pocztówka + `PdfDocument`, zapis przez SAF. Decyzja: dopiero gdy użytkownik uzna mapę za ładną; A3 300 dpi składane z kafli snapshotów. Pułapka: pamięć (bitmapa 4961×3508 = ~70 MB) i limit tekstur — renderować pasami. Sprawdzenie: PDF otwarty na komputerze, ostry przy 100%. Model: Opus — zarządzanie pamięcią i składanie kafli.
- **Eksport / import mapy do pliku.** Pliki: nowy `data/backup/BackupFile.kt`, ustawienia. Decyzja: jeden plik JSON (punkty, miasta, regiony, pieczątki, notatki) przez SAF; import = scalenie, nie nadpisanie. Pułapka: wersjonowanie formatu od pierwszego dnia (`"version": 1`). Sprawdzenie: eksport → `pm clear` → import → identyczna mapa. Model: Sonnet — serializacja z testem w obie strony.
- **Podpowiedź wyjazdu przez geofence** (ulepszenie E6). Pliki: `app/` nowy `GeofenceReceiver`, `TravelViewModel`. Decyzja: jedna strefa 100 km wokół domu; wyjście → jedno powiadomienie „Włączyć podróż?”. Pułapka: wymaga zgody na lokalizację w tle, z której w E6 świadomie zrezygnowaliśmy — zapytać użytkownika, czy chce tę zgodę przywrócić. Sprawdzenie: `geo fix` 150 km od domu przy zamkniętej apce. Model: Opus — zgody w tle i wymogi Google Play.

**Społeczność (wszystko wymaga decyzji o serwerze i koncie Supabase użytkownika; przed publikacją: polityka prywatności, zgłaszanie/blokowanie treści)**
- **Mapa skarbów od znajomego — jedyny punkt bez serwera, robić pierwszy.** Pliki: `AndroidManifest.xml` (deeplink `tripail://treasure`), nowy `domain/usecase/TreasureUseCase.kt`, tabela `treasure`, `TripailMapSurface.kt` (kropka na mgle). Decyzja: link z `lat,lng,note` wysyłany przez `ACTION_SEND`; odkrycie przy < 300 m. Pułapka: link to dane z zewnątrz — walidować zakresy i długość notatki, tekst pokazywać jako zwykły tekst. Sprawdzenie: `adb shell am start -d "tripail://treasure?..."` → kropka; fix obok → odkrycie. Model: Sonnet — mały, lokalny zakres.
- **Moja ulubiona rzecz w mieście (dawne E11).** Pliki: nowy moduł/pakiet `data/community/` (klient Supabase), `PlaceDetailSheet.kt`. Decyzja: logowanie anonimowe, 1 wpis na osobę na miasto, limit 120 znaków, widać dopiero po odkryciu miasta. Pułapka: moderacja cudzych tekstów i reguły RLS w bazie (bez nich każdy nadpisze każdego); klucz `anon` jest publiczny z definicji — bezpieczeństwo tylko w RLS. Sprawdzenie: dwa emulatory, wpis z jednego widoczny na drugim; próba edycji cudzego wpisu odrzucona. Model: Opus — bezpieczeństwo i prywatność.
- **Mapa znajomego.** Pliki: `data/community/`, nowy ekran podglądu. Decyzja: użytkownik świadomie publikuje **uproszczony** kształt czystej warstwy (tolerancja ≥ 2 km, bez domu), kod zaproszenia; czat — nie budować, link do komunikatora. Pułapka: nawet uproszczony ślad zdradza miejsce zamieszkania — wyciąć okolicę domu i wymagać wyraźnej zgody przy każdej publikacji. Sprawdzenie: opublikowany kształt nie zawiera punktów w promieniu 5 km od domu (test). Model: Opus — ryzyko wycieku lokalizacji.
- **List w butelce.** Decyzja: robić tylko, jeśli powyższe dwa działają i jest pomysł na moderację. Pułapka: sprawdzanie „jesteś na miejscu” po stronie klienta da się oszukać — traktować jako zabawę, nie zabezpieczenie. Model: Opus.
- **Ślady innych (poświata popularności).** Decyzja: ostatnie albo wcale; agregaty H3 res 7 liczone na serwerze, pokazywane tylko komórki z ≥ 10 osobami. Pułapka: przy małej liczbie użytkowników agregat = pojedyncza osoba. Model: Opus.

**Platformy i porządki**
- **Widget.** Pliki: nowy `app/widget/TripWidget.kt` (Glance), manifest. Decyzja: miniatura mapy z zapisanego zrzutu + jeden przycisk podróży. Pułapka: start usługi lokalizacji z widgetu przy zamkniętej apce jest blokowany przez system — przycisk ma otwierać apkę z arkuszem, nie startować usługi sam. Sprawdzenie: widget na ekranie emulatora, tap otwiera arkusz „Odkrywaj”. Model: Sonnet — jest gotowa umiejętność/wzorzec Glance.
- **Usunięcie starej tabeli `unlocked_hex`.** Pliki: `data/local/*`, `Migrations.kt`, `H3Converter` (martwe metody), `UnlockedHexMapper` (+test), `UnlockedHexDao.insertAll`. Decyzja: dopiero wersję po tym, jak v2 pobyła u użytkownika bez zgłoszeń o znikniętych śladach. Pułapka: migracja nieodwracalna — najpierw eksport do pliku (punkt wyżej). Sprawdzenie: test migracji; mapa identyczna przed i po. Model: Sonnet — mechaniczne, ale z testem migracji.
- **iOS.** Decyzja: osobny projekt, nie „punkt”; najpierw sprawdzić, czym zastąpić JTS (nie działa poza JVM) — od tego zależy cały `FogComposer`. Pułapka: wymaga Maca i przepisania śledzenia w tle. Sprawdzenie: testy `:domain` przechodzą na celu iOS. Model: Opus — decyzje architektoniczne.

## 2b. Otwarte sprawy ze zrobionych etapów

Każdy wpis „do poprawy” trafia **tutaj** (nie zostaje pod etapem) i do `docs/STAN.md` — z właścicielem i etapem, przy którym go zrobić. Po zrobieniu usuń wpis tu i w STAN.md.

**Testy na prawdziwym telefonie** (użytkownik; Claude może pomóc przez kabel i adb). Emulator po zimnym starcie nie dostarcza apce GPS z `geo fix` i nie umie wysłać gestu dwoma palcami; logikę pokrywają testy jednostkowe.
- **T1** (E3/E4) Jazda autem: węższy odkryty pas + szeroka lekka mgła. W trakcie ubić apkę (przesunąć z ostatnich), jechać dalej → ślad ciągły, bez przerwy.
- **T2** (E5) Postój ~3 min w centrum miasta → miasto odkrywa się z animacją. Przejazd obwodnicą/autostradą obok miasta → miasto zostaje zakryte. Emulator (po wipe): `adb shell setprop debug.tripail.dwell_s 20`, postój w Łowiczu (52.1070, 19.9450) vs A2 (52.03, 19.90 → 20.05).
- **T3** (E6) „Cała podróż” → przesunąć apkę z ostatnich → jechać dalej → ślad dalej rośnie; powiadomienie „Dziś: N miast · X km”.
- **T4** (E6) Przy okazji lotu: przerywany łuk + kółka na obu końcach.
- **T5** (E7) Szczypanie: zsunięcie palców = piętro wyżej, rozsunięcie = piętro niżej.
- **T6** (E8) Przejazd granicy (np. do Czech): wjeżdża pieczatka kraju, krótka wibracja, wpis w Paszporcie. Uwaga: uproszczone granice (Natural Earth) mogą w pasie kilku km przy granicy wskazać zły kraj — pieczatka wpada kawałek dalej.
- **T7** (E9) „Uzupełnij ze zdjęć” na telefonie ze zdjęciami z GPS: zgoda → postęp → wynik. Zdjęć z GPS nie dało się sprawdzić na emulatorze, tylko testy jednostkowe.
- **T8** (E9) Prawdziwy eksport Osi czasu Google: nie mamy prawdziwego pliku; parser dopasowany do opisów społeczności. Gdy „Nie rozpoznaję pliku” — obciąć plik do kilkudziesięciu wpisów i dopasować parser.
- **T9** (E10) Noc na telefonie (lampiony), przełączniki Dźwięk/Wibracja w ustawieniach, notatka do miasta i jej udostępnianie.
- **T10** (E12, dawne P7) Mgła w apce obok `prototype/fog.html` w zwykłej przeglądarce (Claude nie ma przeglądarki z WebGL — Edge/Chrome headless rysują pustą mapę; 3 próby 2026-12-25). Parametry warstw sprawdzone 1:1 z kodem prototypu; świadoma różnica: lampiony z bliska 4× większa poświata (P8).
- **T11** (E12) Kopia zapasowa: nowy telefon / reset → przywrócenie z kopii Google → mapa, miasta, pieczątki i notatki wracają. Emulator nie ma konta z kopią.

**Poprawki dla Claude'a**
- **P9** (z E12, przegląd wyglądu) Karta miasta bierze nazwę z Photona, mapa z kafli: na mapie „Praga”, w karcie „Praha”; kontekst „województwo małopolskie” nieskrócony; Kraków wyszukany po nazwie bywa „Miejsce” zamiast „Miasto” (inny obiekt OSM). Do rozważenia: nazwa z `name:pl` kafla pod środkiem wyniku, gdy jest. → przy najbliższej sesji z wyszukiwarką (Sonnet).
- **P10** (z E12, przegląd wyglądu) Drobne: na mapie w dzień dwa akcenty (różowy pasek postępu w karcie + morski przycisk „Odkrywaj”); karta „W okolicy” w arkuszu to sam tekst bez obramowania (inny styl niż dwa kafle nad nim); odkryty teren nocą wygląda szarawo (przyciemnienie 25% z prototypu). → do decyzji użytkownika, nie pilne.
- **P11** (z E12) Zimny start na emulatorze ~5 s: ekran startowy czeka też na kraj startowy (`ResolveStartLevelUseCase` czyta granice z PMTiles). Na telefonie zmierzyć; jeśli > 2 s — liczyć kraj startowy w tle po wejściu i dolecieć kamerą. → po teście na telefonie (Sonnet).

---

## 3. Parametry ustalone w prototypie
Prototyp: `prototype/fog.html` (lokalnie, wykluczony z gita; serwer: `.claude/launch.json` → `prototype`, port 8765). Stan na 2026-11-13, **zatwierdzony przez użytkownika** (wygląd do przeniesienia w E4):
- mgła dzień `#CBBE9F`, krycie 0.95; noc `#1C2038`, odkryte przyciemnione tylko o 25%, brzeg złoty `#FFD38A`.
- **tekstura:** `fill-pattern` w MapLibre ma stały rozmiar w pikselach ekranu → duże plamy/włókna „pływają” przy zoomie (użytkownik odrzucił). Drobne ziarno 1 px też usunięte w E4: `fill-pattern` na warstwach mgły sprawiał, że MapLibre Android w ogóle nie rysował wypełnienia. Prawdziwy papier = dopiero shader (E13).
- promienie: pieszo 1 km, autem 0.5 km (czysto), okolica 6 km. **Lekka mgła: krycie 0.2** — różnica czysto/lekka ma być mała (0.35 i 0.6 — za duża).
- brzeg: linia tuszu `#4E3B26` (0.6) + rozmyta smuga **tylko na zewnętrznej granicy** (gęsta mgła ↔ reszta). Granica czysto ↔ lekka mgła **bez żadnej linii**, sam miękki gradient o kryciu lekkiej mgły — użytkownikowi najbardziej przeszkadzała widoczna krawędź w tym miejscu. Postrzępienie ±120 m (czyste) / ±600 m (lekka). Postrzępiony brzeg — użytkownik: ✅.
- łatanie dziur < 8 km².
- odkrycie miasta: promień 0 → R w 1.8 s (ease-out cubic) + wybuch kropli w kolorach kontynentów + nazwa (Georgia, ~44 px).
- nie zrobione w prototypie: mocniejsze lampiony (E10). Rozmycie z daleka zrobione w E4 (kształt 25 km).

## 4. Decyzje podjęte zamiast pytań (użytkownik może je zmienić w poprawkach)
- Przycisk: **„Odkrywaj”**; tryb: **„Podróż”** („Cała podróż”, „Podróż trwa”, „Zakończ podróż”).
- „Tylko tu” odkrywa całe miasto, jeśli stoisz w jego wewnętrznej połowie; inaczej samo kółko 1 km.
- Animacja: atramentowy wybuch jak w prototypie, spokojniejszy (40 kropli); dźwięk cichy, domyślnie włączony, milczy przy wyciszonym telefonie.
- Prototyp zostaje w repo (`prototype/`).
- Mgła z daleka: szeroki kształt 25 km zamiast heatmapy. Odcień kontynentu: 10% domieszki do papieru.
- Stare ślady (heksy) po migracji rysowane kropkami 230 m, nie korytarzem.
- Ikonki miast: tylko kolorowa kropka dla odkrytych; bez szarych sylwetek.
- Pokrywka animacji rusza od razu dla każdego miasta; kolejkowana jest tylko nazwa + krople. Poza mapą (np. ustawienia) celebracja jest pomijana.
- Bez zgody na lokalizację w tle; podróż działa jako usługa pierwszoplanowa uruchamiana z ekranu.
- E12 teksty: słownik PL/EN ujednolicony wg §2 (EN: Explore / Whole trip / End trip zamiast Discover / The whole trip / End the trip); „Enter” na ekranie startowym po polsku „Wejdź” (przycisk i tak znika w E12 wygląd); martwy klucz `settings_travel_days` usunięty; „powiat” i „gmina” odfiltrowane już w mapperze Photona (`PhotonMapper`: wyniki typu county i nazwy zaczynające się od powiat/gmina odpadają, `województwo X` skrócone do `X`). Klucze PL/EN sprawdzone skryptem — zgodne. Nie ruszone (to część 3 i dalej): baner offline, kopia zapasowa, dostępność, przegląd wyglądu.
- % = „okolice” na H3 res 5 (regiony res 6); pieczątka tylko za fizyczną obecność lub import, nie za ręczne „Odkryj”.
- Noc „automatycznie” = tryb ciemny systemu. Ekran startowy bez przycisku „Wejdź”.
- **E12 wygląd (2026-12-25):** ekran startowy nocą granat + złoto (nie jasny papier — po zmroku nie oślepia). Okno = postęp: udział gotowych kroków startu (5 sygnałów), start od 30% otwarcia; napis „Przygotowuję…” dopiero po 1.5 s. Wyjście czeka też na odczyt języka i kraju startowego (`canLeave`), żeby nie pominąć wyboru języka ani nie wylądować na Świecie. Systemowy ekran Androida 12+ bez ikony (sam papier) — inaczej dwa różne obrazki po sobie. Powitanie tylko raz, zaraz po wyborze języka (kto wyszedł Wstecz, już go nie zobaczy). Ikona = to samo okno co na starcie; trzy plamy lądu przerobione na wybrzeże + róg innego lądu + 2 wyspy (pierwsza wersja wyglądała jak twarz). Napis „Tripail” = systemowy szeryf (Noto Serif) — tymczasowo, do nowego logo. Kopia zapasowa: baza + `settings_prefs` + `tracking_prefs`, **bez** pliku granic i jego flagi. Pasek offline znika po 6 s i wraca tylko przy nowej zmianie stanu. P5: lot na gracza na kontynencie usunięty całkiem (start i tak jest na jego kraju); `ContinentFocusPolicy.focus` zostaje w domenie z testami, nieużywane. P8: tytuł po wyszukaniu w innym kraju = nazwa tego kraju, a karta piętra chowa się do zmiany piętra; lampiony z bliska 4× większa poświata (odstępstwo od prototypu na prośbę z P8). Przy okazji: wszystkie style tekstu w Baloo (część była w Roboto), w ustawieniach jeden akcent (morski) i bez bocznych przycisków, „Odkrywaj” chowa się nad kartą miasta, karta „Wczytaj ze zdjęć” nie pokazuje się na niskich ekranach z dużą czcionką (zasłaniała paszport), atrybucja mapy ma stały rozmiar (przy 130% ucinało „contributors”), język JVM ustawiany ponownie po każdej zmianie konfiguracji (po przełączeniu nocy kraje wychodziły po angielsku). `versionName` 2.0.0 (`versionCode` 2).
