# Tripail — stan (dla mnie)

> Ostatnia aktualizacja: **2026-12-26** (decyzje podjęte, wdrożenie podzielone na 4 paczki).
> Tylko ten plik czytasz na co dzień. Szczegóły dla Claude'a są w `docs/PLAN.md` (numery, np. **E14**, prowadzą tam), a opisy skończonych etapów w `docs/PLAN_HISTORIA.md`. Nowe pomysły zapisuj w `docs/POMYSLY.md`.
> Claude po każdej sesji aktualizuje ten plik.

---

## ▶️ Teraz

- Stara apka (E1–E12) jest skończona i działa.
- Nowy wygląd wchodzi w **4 paczkach** (tabela niżej). Puszczasz paczkę, a po jej końcu sprawdzasz na telefonie.
- **Następny krok:** paczka 1 (E14–E16) na modelu Opus.

---

## 🙋 Twoje zadania

### 1. Po paczce 1: obejrzeć nową mapę
- ☐ Zainstaluj apkę na telefonie i zobacz mapę w dzień i w nocy. To najważniejszy moment, bo reszta ekranów stoi na tym wyglądzie. Paczkę 2 puść dopiero, gdy Ci się podoba.

### 2. Sprawdzić na prawdziwym telefonie
Te rzeczy nie zależą od wyglądu, więc możesz je testować już teraz. Claude może pomóc przez kabel. **T1–T3 zrób przed paczką 3**, bo ona przerabia ekrany podróży.

| | Co sprawdzić | Skąd |
|---|---|---|
| ☐ | **Jazda autem:** odkrywa się węższy pas i szeroka lekka mgła. W trakcie zamknij apkę (przesuń z ostatnich) i jedź dalej: ślad ma być ciągły. | T1 · E3/E4 |
| ☐ | **Miasto samo się odkrywa:** postój ~3 min w centrum → miasto z animacją. Przejazd obwodnicą obok → miasto zostaje zakryte. | T2 · E5 |
| ☐ | **Podróż w tle:** włącz „Cała podróż”, zamknij apkę, jedź dalej → ślad rośnie, powiadomienie „Dziś: N miast · X km”. | T3 · E6 |
| ☐ | **Lot** (przy okazji): na mapie przerywany łuk i kółka na obu końcach. | T4 · E6 |
| ☐ | **Dwa palce (dopiero po paczce 1):** wybierz kraj, region i miasto, na każdym przybliż i mocno oddal. Ma działać płynnie, bez zacięć i wyrzucania piętro wyżej, także z otwartą kartą miasta i w trakcie animacji. | T5 · E16 |
| ☐ | **Pieczątka przy granicy:** przejedź granicę (np. do Czech) → pieczątka kraju + krótka wibracja. W Paszporcie jest nowy wpis. | T6 · E8 |
| ☐ | **Wczytaj ze zdjęć:** Ustawienia → „Uzupełnij ze zdjęć” → zgoda → postęp → wynik. Zdjęcia z GPS trzeba mieć w galerii. | T7 · E9 |
| ☐ | **Prawdziwy eksport z Google:** wczytaj własny plik osi czasu. Jeśli „Nie rozpoznaję tego pliku”, daj mi plik (może być obcięty) i poprawię. | T8 · E9 |
| ☐ | **Dźwięk i wibracja:** wyłącz oba w ustawieniach i sprawdź, że milczą. | T9 · E10 |
| ☐ | **Kopia zapasowa:** przy zmianie telefonu (albo resecie) przywróć kopię Google → mapa, miasta, pieczątki i notatki mają wrócić. | T11 · E12 |

### 3. Decyzja na później
- ☐ **Zdjęcia a Google Play:** uprawnienie do zdjęć podlega osobnej polityce sklepu. Przy publikacji trzeba je uzasadnić (albo zmienić sposób wybierania zdjęć). Szczegóły w `docs/PLAN_HISTORIA.md`, E9.

**Ręczne usuwanie plików:** nic nie trzeba. Plik `Tripail.zip` w folderze projektu możesz skasować, jest już rozpakowany.

---

## 🛠️ Do zrobienia przez Claude'a (po kolei)

Każda paczka to jedna sesja. Po każdym etapie jest osobny commit, więc da się cofnąć jeden etap. W trakcie apka będzie mieszanką starego i nowego wyglądu. To normalne.

| Paczka | Etapy | Model | Zanim puścisz |
|---|---|---|---|
| ☐ **1** | E14, E15, E16 | Opus | nic, można od razu |
| ☐ **2** | E18, E19 | Opus | mapa z paczki 1 Ci się podoba |
| ☐ **3** | E17, E20, E21, E22 | Sonnet | zrobione testy T1–T3 |
| ☐ **4** | E23 | Opus | paczki 1–3 gotowe |

| | Etap | Co się zmieni (po ludzku) | Paczka |
|---|---|---|---|
| ☐ | **E14** Kolory i klocki | Nowe kolory (inne dla każdego kontynentu), czcionka, przyciski, ikona i logo. | 1 |
| ☐ | **E15** Mapa z warstw papieru | Najważniejszy etap: zakryty arkusz, półpiętro, kremowy odkryty teren, noc. | 1 |
| ☐ | **E16** Góra i dół ekranu | „Świat › Europa › Polska”, liczba miast, dolny pasek Moje / Odkrywaj / Blisko. Znika dolna karta i boczne ikony. Pod tytułem miękki pas tła, żeby był czytelny. Dwa palce przybliżają i oddalają zawsze. | 1 |
| ☐ | **E17** Start i podróż | Pierwsze uruchomienie, zgoda na lokalizację, „Odkrywaj”, wynik dnia, „gdy telefon był w kieszeni”. Przy okazji szybszy start (P11). | 3 |
| ☐ | **E18** Moment odkrycia | Spokojna animacja miasta, nowy kontynent, pieczątka z kształtem kraju. | 2 |
| ☐ | **E19** Świat jako kula | Kula do obracania palcem, wszystkie kontynenty, Antarktyda. | 2 |
| ☐ | **E20** Moje | Paszport, Moja historia z suwakiem, Postęp, Ustawienia. | 3 |
| ☐ | **E21** Miasto i okolica | Karta miasta, co tu zobaczyć, Blisko, notatka, szukanie, dopisywanie. Przy okazji nazwy „Praga”/„Praha” (P9). | 3 |
| ☐ | **E22** Dawne podróże | Zdjęcia i Google krok po kroku, wynik na mapie, ręczne dodanie lotu. | 3 |
| ☐ | **E23** Szlif | Porównanie każdego ekranu z projektem, angielski, duża czcionka. Wersja 3.0.0. | 4 |

**Czego nie da się zrobić dokładnie jak w projekcie** (pełna lista w planie, O1–O18):
- **Kula:** nasza mapa jej nie umie → narysuję ją osobno i płynnie przejdę do mapy.
- **Prawdziwy kształt miasta:** najpierw próba z darmowymi danymi o zabudowie. Miasta, których tam nie ma, dostaną falisty kształt, zawsze taki sam.
- **Szeroka trasa na mapie kraju:** prawdziwa byłaby cienka jak włos → z daleka rysuję ją grubiej.
- **Odmiana nazw miast** („do Krakowa”) → „Wrocław → Kraków”. Kraje odmienimy normalnie: „Twoje 12. miasto w Polsce”.
- **Samo znajdowanie pliku Google:** Android zabrania → wskazujesz plik w okienku.
- **Powiadomienie:** wygląd narzuca telefon → nasza ikona, kolor i teksty.

**Co zdecydowałeś (2026-12-25):**
- Wikipedia w apce, bez wyrzucania do przeglądarki. „Blisko” najpierw pokazuje miejsce na mapie.
- Znika „% okolic” i odkrywanie całego regionu jednym przyciskiem.
- Nazwy nieodkrytych miast są blade i widać je dopiero po przybliżeniu.
- Nowy kontynent, kraj i miasto naraz to jeden ekran. W menu nie ma powtórek, wszędzie jest „Dopisz”.
- Dwa palce zawsze płynnie przybliżają i oddalają mapę, w dowolnym momencie, a szczególnie na wybranym kraju, regionie i mieście (dopisane 2026-12-26).
- Rosja cała w Azji. Z listy „Na później” nic nie skreślamy.
- **Uwaga:** miasta, które dodałeś ręcznie, zmienią się z „odkryte” na „pół piętra” (tak jest w projekcie).

---

## 🌙 Na później (tylko na Twoją prośbę)

Każdy punkt to osobna decyzja. Szczegóły w planie: **E13**. Projekt ma już gotowe ekrany dla większości z nich, więc od razu będą w nowym stylu.

- **Pierwsze w kolejce: kopia mapy do pliku** (chroni wszystko, co odkryjesz), po paczce 4.
- **Wygląd:** stare odkrycia lekko wyblakłe („słoje”), pora roku w śladzie, nocne odkrycia, pogoda odkrycia, deszcz na mapie, gdy naprawdę pada, przelot 3D nad miastem, płynące chmury (shader). Globus przeszedł do E19.
- **Ślady i miejsca:** prom, podświetlone drogi, punkty widokowe, dom („najdalej od domu”), mapa kraju offline, własne zdjęcia przy mieście.
- **Wiedza i podsumowania:** ciekawostka po odkryciu miasta, dziennik miesiąca, pocztówka do wysłania, plakat do druku.
- **Ze znajomymi:** mapa skarbów od znajomego (bez serwera), ulubiona rzecz w mieście, mapa znajomego, list w butelce, ślady innych.
- **Inne:** widget, podpowiedź wyjazdu bez otwierania apki, usunięcie starej tabeli z bazy, iPhone.

---

## ✅ Zrobione

| Etap | Co | Kiedy |
|---|---|---|
| E1 | Prototyp wyglądu mgły w przeglądarce | 2026-11-13 |
| E2 | Darmowa mapa i wyszukiwarka (OpenFreeMap + Photon) | 2026-11-14 |
| E3 | Ślad jako gładkie, okrągłe „tunele” zamiast sześciokątów | 2026-11-16 |
| E4 | Mgła w 3 stanach (gęsta / lekka / czysto), postrzępiony brzeg, noc | 2026-11-16 |
| E5 | Miasta odkrywane tylko „ze środka”, animacja z nazwą i dźwiękiem, „To pomyłka — zakryj” | 2026-12-02 |
| E6 | Przycisk „Odkrywaj”: „Tylko tu” albo „Cała podróż” (sama się wyłącza), loty | 2026-12-02 |
| E7 | Mapa jak winda: Świat → Kontynent → Kraj → Region, start tam, gdzie jesteś | 2026-12-02 |
| — | Porządki: usunięty martwy kod i stare okna zgód | 2026-12-03 |
| E8 | Liczniki „12 miast · regiony 5/16 · 34% okolic”, Paszport z pieczątkami krajów, wibracja przy mieście i kraju | 2026-12-09 |
| E9 | Wczytywanie dawnych podróży: ze zdjęć i z eksportu Osi czasu Google (wszystko na telefonie) | 2026-12-18 |
| E10 | Noc z lampionami, „W okolicy / co tu zobaczyć”, notatki do miast, „Moja historia” (▶ w Paszporcie), nowy ekran ustawień; poprawki P1, P2, P6 | 2026-12-18 |
| E12 teksty | Jedne słowa w obu językach (Odkrywaj / Explore itd.), „powiat” znika z wyszukiwarki (P4) | 2026-12-18 |
| E12 wygląd | Nowy start „papier i tusz” (okno z mapą rośnie, samo przechodzi na mapę, bez „Wejdź”), powitanie przy pierwszym uruchomieniu, nowa ikona, pasek „Brak internetu”, mapa w kopii zapasowej telefonu, przegląd wyglądu (jedna czcionka, mniej przycisków naraz, poprawki dla dużej czcionki), wersja 2.0.0. Poprawki P3, P5, P8. | 2026-12-25 |
| Projekt | Nowy projekt wyglądu i logo (Twój), ocena i plan wdrożenia E14–E23 | 2026-12-25 |
| Porządki | Usunięte stare logo, druga kopia prototypu i nieaktualne dokumenty; opisy skończonych etapów w osobnym pliku | 2026-12-25 |

- E11 (społeczność) przeniesione do „Na później”.
- Test T10 (mgła obok starego prototypu) i poprawka P10 skreślone: nowy projekt zastępuje tamten wygląd.
