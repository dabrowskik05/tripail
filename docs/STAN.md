# Tripail — stan (dla mnie)

> Ostatnia aktualizacja: **2026-12-25** (po E12 — cały szlif zrobiony, wersja 2.0.0).
> Tylko ten plik czytasz na co dzień. Szczegóły dla Claude'a są w `docs/PLAN.md` (numery w nawiasach, np. **E12**, **P3**, prowadzą tam). Nowe pomysły zapisuj w `docs/POMYSLY.md`.
> Claude po każdej sesji aktualizuje ten plik.

---

## ▶️ Teraz

- Plan główny (E1–E12) jest **skończony**. Dalej: drobne poprawki P9–P11 (niżej) i rzeczy „Na później”, każda tylko na Twoją prośbę.
- Najbardziej przyda się teraz test na prawdziwym telefonie (tabela niżej) — zwłaszcza nowy start, zdjęcia i eksport z Google.

---

## 🙋 Twoje zadania

**Sprawdzić na prawdziwym telefonie** (emulator tego nie umie). Claude może pomóc przez kabel.

| | Co sprawdzić | Skąd |
|---|---|---|
| ☐ | **Jazda autem:** odkrywa się węższy pas i szeroka lekka mgła. W trakcie zamknij apkę (przesuń z ostatnich) i jedź dalej: ślad ma być ciągły. | T1 · E3/E4 |
| ☐ | **Miasto samo się odkrywa:** postój ~3 min w centrum → miasto z animacją. Przejazd obwodnicą obok → miasto zostaje zakryte. | T2 · E5 |
| ☐ | **Podróż w tle:** włącz „Cała podróż”, zamknij apkę, jedź dalej → ślad rośnie, powiadomienie „Dziś: N miast · X km”. | T3 · E6 |
| ☐ | **Lot** (przy okazji): na mapie przerywany łuk i kółka na obu końcach. | T4 · E6 |
| ☐ | **Szczypanie palcami:** zsunięcie = piętro wyżej, rozsunięcie = niżej. | T5 · E7 |
| ☐ | **Pieczątka przy granicy:** przejedź granicę (np. do Czech) → wjeżdża pieczątka kraju + krótka wibracja. W Paszporcie jest nowy wpis. | T6 · E8 |
| ☐ | **Wczytaj ze zdjęć:** Ustawienia → „Uzupełnij ze zdjęć” → zgoda → postęp → wynik. Zdjęcia z GPS trzeba mieć w galerii. Na emulatorze się nie dało. | T7 · E9 |
| ☐ | **Prawdziwy eksport z Google:** wczytaj własny plik osi czasu. Nie widziałem prawdziwego pliku, tylko opisy formatów — jeśli „Nie rozpoznaję tego pliku”, daj mi plik (może być obcięty) i poprawię. | T8 · E9 |
| ☐ | **Noc i ustawienia:** przełącz Wygląd mapy na Noc (lampiony nad miastami), wyłącz Dźwięk i Wibrację i sprawdź, że milczą. | T9 · E10 |
| ☐ | **Mgła obok prototypu:** otwórz `prototype/fog.html` w przeglądarce i porównaj z apką. Ja nie mam przeglądarki, która rysuje mapę. | T10 · E12 |
| ☐ | **Kopia zapasowa:** przy zmianie telefonu (albo resecie) przywróć kopię Google → mapa, miasta, pieczątki i notatki mają wrócić. | T11 · E12 |

**Decyzje na później**
- ☐ **Logo:** od zera w nowym czacie Claude Design, kiedy zechcesz.
- ☐ **Zdjęcia a Google Play:** uprawnienie do zdjęć podlega osobnej polityce sklepu. Przy publikacji trzeba je uzasadnić (albo zmienić sposób wybierania zdjęć). Szczegóły w planie, E9.

**Ręczne usuwanie plików:** nic.

---

## 🛠️ Do zrobienia przez Claude'a (po kolei)

| | Co to jest (po ludzku) | Plan | Kto |
|---|---|---|---|
Nic dużego. Zostały drobne poprawki z przeglądu wyglądu:

| | Co jest nie tak | Nr | Kto |
|---|---|---|---|
| ☐ | Karta miasta i mapa nazywają miasto inaczej („Praga” na mapie, „Praha” w karcie); Kraków z wyszukiwarki bywa „Miejsce” zamiast „Miasto”. | P9 | Sonnet |
| ☐ | Drobiazgi do Twojej decyzji: w dzień dwa kolory akcentu na mapie (różowy pasek + morski przycisk), „W okolicy” wygląda inaczej niż kafle nad nim, odkryty teren nocą trochę szarawy. | P10 | — |
| ☐ | Start na emulatorze trwa ~5 s (apka szuka kraju, w którym jesteś). Zmierzyć na telefonie; jeśli długo — przyspieszyć. | P11 | Sonnet |

---

## 🌙 Na później (tylko na Twoją prośbę)

Każdy punkt to osobna decyzja. Szczegóły w planie: **E13**.

- **Wygląd:** stare odkrycia lekko wyblakłe („słoje”), pora roku w śladzie, nocne odkrycia, pogoda odkrycia, deszcz na mapie, gdy naprawdę pada, przelot 3D nad miastem, płynące chmury (shader), globus.
- **Ślady i miejsca:** prom, podświetlone drogi, znane punkty widokowe („wieżyczki”), dom („najdalej od domu”), mapa kraju offline, własne zdjęcia przy mieście.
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
| E12 wygląd | Nowy start „papier i tusz” (okno z mapą rośnie, samo przechodzi na mapę, bez „Wejdź”), powitanie przy pierwszym uruchomieniu, nowa ikona, pasek „Brak internetu”, mapa w kopii zapasowej telefonu, przegląd wyglądu (jedna czcionka, mniej przycisków naraz, poprawki dla dużej czcionki), wersja 2.0.0. Poprawki: numery dróg na tarczach (P3), kontynent już nie zjeżdża sam na Ciebie (P5), napis na górze nadąża za wyszukanym miastem + ciemny pasek w nocy + wyraźniejsze lampiony (P8). Porównanie z prototypem (P7) przeszło do Twoich testów jako T10. | 2026-12-25 |

E11 (społeczność) przeniesione do „Na później”.
