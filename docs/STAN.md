# Tripail — stan (dla mnie)

> Ostatnia aktualizacja: **2026-12-25** (nowy projekt wyglądu oceniony, plan wdrożenia gotowy: E14–E23).
> Tylko ten plik czytasz na co dzień. Szczegóły dla Claude'a są w `docs/PLAN.md` (numery w nawiasach, np. **E14**, **D3**, prowadzą tam). Nowe pomysły zapisuj w `docs/POMYSLY.md`.
> Claude po każdej sesji aktualizuje ten plik.

---

## ▶️ Teraz

- Stara apka (E1–E12) jest skończona i działa.
- Masz nowy projekt wyglądu. Plan mówi, jak przenieść go do apki w **10 etapach** (tabela niżej). Kodu jeszcze nie ruszałem.
- **Następny krok:** odpowiedz na pytania niżej, potem w nowym czacie: „Zrób etap E14”.

---

## 🙋 Twoje zadania

### 1. Pytania do Ciebie
Możesz odpisać „tak na wszystko” albo tylko numery, z którymi się nie zgadzasz. Bez odpowiedzi robię tak, jak jest w projekcie (D3, D8, D9 i D10 zostają jak dziś).

| | Pytanie | Moja propozycja |
|---|---|---|
| ☐ D1 | **Wikipedia:** opis i zdjęcie pokazać w apce, zamiast wyrzucać do przeglądarki? | Tak. Główny przycisk „Prowadź”, na dole mały link do źródła. |
| ☐ D2 | **Blisko:** stuknięcie w miejsce najpierw pokazuje je na mapie, a „Prowadź” to osobny przycisk? | Tak. Inaczej łatwo przypadkiem wylądować w nawigacji. |
| ☐ D3 | **Cały region jednym „Odkryj”:** usunąć? | Tak. Zalicza za dużo naraz, w projekcie też go nie ma. To, co już odkryte, zostaje. |
| ☐ D4 | **„% okolic”:** usunąć? | Tak. Nikt nie wie, co to okolica. Zostają miasta i regiony. |
| ☐ D5 | **Nazwy nieodkrytych miast:** pokazywać dopiero po przybliżeniu? | Tak, blade. W projekcie nie ma ich wcale i trudno się zorientować. |
| ☐ D6 | **Nowy kontynent, kraj i miasto naraz:** jeden ekran zamiast trzech po kolei? | Tak. Najważniejsze duże, reszta w podpisie. |
| ☐ D7 | **Powtórki w menu** (dawne podróże i lot są po dwa razy): usunąć i wszędzie pisać „Dopisz”? | Tak. |
| ☐ D8 | **Rosja:** cała w Azji czy podzielona na Uralu? | Cała w Azji, jak dziś. |
| ☐ D9 | **Skreślić z „Na później”:** deszcz na mapie, przelot 3D, widoki pora roku/noc, polecane od innych? | Tak. Dużo bodźców albo potrzebny płatny serwer. |
| ☐ D10 | **Kopia mapy do pliku** jako pierwsza rzecz z „Na później”? | Tak. Chroni wszystko, co odkryjesz. |

**Do wiadomości:** kiedyś wolałeś bardzo delikatną różnicę między „odkryte” a „byłem obok”. Nowy projekt pokazuje ją mocniej, pełnym kolorem. Robię jak w projekcie.

### 2. Sprawdzić na prawdziwym telefonie
Te rzeczy nie zależą od wyglądu, więc możesz je testować już teraz. Claude może pomóc przez kabel.

| | Co sprawdzić | Skąd |
|---|---|---|
| ☐ | **Jazda autem:** odkrywa się węższy pas i szeroka lekka mgła. W trakcie zamknij apkę (przesuń z ostatnich) i jedź dalej: ślad ma być ciągły. | T1 · E3/E4 |
| ☐ | **Miasto samo się odkrywa:** postój ~3 min w centrum → miasto z animacją. Przejazd obwodnicą obok → miasto zostaje zakryte. | T2 · E5 |
| ☐ | **Podróż w tle:** włącz „Cała podróż”, zamknij apkę, jedź dalej → ślad rośnie, powiadomienie „Dziś: N miast · X km”. | T3 · E6 |
| ☐ | **Lot** (przy okazji): na mapie przerywany łuk i kółka na obu końcach. | T4 · E6 |
| ☐ | **Szczypanie palcami:** zsunięcie = piętro wyżej, rozsunięcie = niżej. | T5 · E7 |
| ☐ | **Pieczątka przy granicy:** przejedź granicę (np. do Czech) → pieczątka kraju + krótka wibracja. W Paszporcie jest nowy wpis. | T6 · E8 |
| ☐ | **Wczytaj ze zdjęć:** Ustawienia → „Uzupełnij ze zdjęć” → zgoda → postęp → wynik. Zdjęcia z GPS trzeba mieć w galerii. | T7 · E9 |
| ☐ | **Prawdziwy eksport z Google:** wczytaj własny plik osi czasu. Jeśli „Nie rozpoznaję tego pliku”, daj mi plik (może być obcięty) i poprawię. | T8 · E9 |
| ☐ | **Dźwięk i wibracja:** wyłącz oba w ustawieniach i sprawdź, że milczą. | T9 · E10 |
| ☐ | **Kopia zapasowa:** przy zmianie telefonu (albo resecie) przywróć kopię Google → mapa, miasta, pieczątki i notatki mają wrócić. | T11 · E12 |

### 3. Decyzja na później
- ☐ **Zdjęcia a Google Play:** uprawnienie do zdjęć podlega osobnej polityce sklepu. Przy publikacji trzeba je uzasadnić (albo zmienić sposób wybierania zdjęć). Szczegóły w planie, E9.

**Ręczne usuwanie plików:** nic nie trzeba. Plik `Tripail.zip` w folderze projektu możesz skasować, jest już rozpakowany.

---

## 🛠️ Do zrobienia przez Claude'a (po kolei)

E14, E15 i E16 to podstawa i idą po kolei. Potem kolejność jest dowolna, E19 najwcześniej po E16, a E23 na końcu. W trakcie apka będzie mieszanką starego i nowego wyglądu. To normalne.

| | Etap | Co się zmieni (po ludzku) | Kto |
|---|---|---|---|
| ☐ | **E14** Kolory i klocki | Nowe kolory (inne dla każdego kontynentu), czcionka, przyciski, ikona i logo. | Sonnet |
| ☐ | **E15** Mapa z warstw papieru | Najważniejszy etap: zakryty arkusz, półpiętro, kremowy odkryty teren, noc. | Opus |
| ☐ | **E16** Góra i dół ekranu | „Świat › Europa › Polska”, liczba miast, dolny pasek Moje / Odkrywaj / Blisko. Znika dolna karta i boczne ikony. | Opus |
| ☐ | **E17** Start i podróż | Pierwsze uruchomienie, zgoda na lokalizację, „Odkrywaj”, wynik dnia, „gdy telefon był w kieszeni”. Przy okazji szybszy start (P11). | Sonnet |
| ☐ | **E18** Moment odkrycia | Spokojna animacja miasta, nowy kontynent, pieczątka z kształtem kraju. | Opus |
| ☐ | **E19** Świat jako kula | Kula do obracania palcem, wszystkie kontynenty, Antarktyda. | Opus |
| ☐ | **E20** Moje | Paszport, Moja historia z suwakiem, Postęp, Ustawienia. | Sonnet |
| ☐ | **E21** Miasto i okolica | Karta miasta, co tu zobaczyć, Blisko, notatka, szukanie, dopisywanie. Przy okazji nazwy „Praga”/„Praha” (P9). | Sonnet |
| ☐ | **E22** Dawne podróże | Zdjęcia i Google krok po kroku, wynik na mapie, ręczne dodanie lotu. | Sonnet |
| ☐ | **E23** Szlif | Porównanie każdego ekranu z projektem, angielski, duża czcionka. Wersja 3.0.0. | Opus |

**Czego nie da się zrobić dokładnie jak w projekcie** (pełna lista w planie, O1–O18):
- **Kula:** nasza mapa jej nie umie → narysuję ją osobno i płynnie przejdę do mapy.
- **Prawdziwy kształt miasta:** nie ma darmowego źródła dla apki → falisty kształt, zawsze taki sam dla danego miasta. Spróbuję dołączyć prawdziwe kształty większych miast.
- **Szeroka trasa na mapie kraju:** prawdziwa byłaby cienka jak włos → z daleka rysuję ją grubiej.
- **Odmiana nazw** („w Polsce”, „do Krakowa”) → „Twoje 12. miasto · Polska”, „Wrocław → Kraków”.
- **Samo znajdowanie pliku Google:** Android zabrania → wskazujesz plik w okienku.
- **Powiadomienie:** wygląd narzuca telefon → nasza ikona, kolor i teksty.

---

## 🌙 Na później (tylko na Twoją prośbę)

Każdy punkt to osobna decyzja. Szczegóły w planie: **E13**. Projekt ma już gotowe ekrany dla większości z nich, więc od razu będą w nowym stylu.

- **Wygląd:** stare odkrycia lekko wyblakłe („słoje”), pora roku w śladzie, nocne odkrycia, pogoda odkrycia, deszcz na mapie, gdy naprawdę pada, przelot 3D nad miastem, płynące chmury (shader). Globus przeszedł do E19.
- **Ślady i miejsca:** prom, podświetlone drogi, punkty widokowe, dom („najdalej od domu”), mapa kraju offline, własne zdjęcia przy mieście.
- **Wiedza i podsumowania:** ciekawostka po odkryciu miasta, dziennik miesiąca, pocztówka do wysłania, plakat do druku, kopia mapy do pliku.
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

- E11 (społeczność) przeniesione do „Na później”.
- Test T10 (mgła obok starego prototypu) i poprawka P10 skreślone: nowy projekt zastępuje tamten wygląd.
