# PLAN_HISTORIA.md — skończone etapy E1–E12 (dla Claude)

Opisy przeniesione bez zmian z `docs/PLAN.md` (2026-12-25). Nie czytaj całości: otwórz tylko etap, na który powołuje się plan (np. „jak w E5”). Odsyłacze „§…” prowadzą do `docs/PLAN.md`. Wygląd opisany w E4, E5, E8, E10 i E12 zastępuje nowy projekt (E14–E23); logika i pułapki dalej obowiązują.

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
