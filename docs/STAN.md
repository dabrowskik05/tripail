# Tripail — stan (dla mnie)

> Ostatnia aktualizacja: **2026-12-18** (po E8, E9, E10 i tekstach z E12).
> Tylko ten plik czytasz na co dzień. Szczegóły dla Claude'a są w `docs/PLAN.md` (numery w nawiasach, np. **E12**, **P3**, prowadzą tam). Nowe pomysły zapisuj w `docs/POMYSLY.md`.
> Claude po każdej sesji aktualizuje ten plik.

---

## ▶️ Teraz

- Następne do zrobienia: **E12 wygląd** (Opus) — nowy ekran startowy, ikona, surowy przegląd wyglądu, poprawki P3, P5, P7.
- Nic nie czeka na Ciebie pilnie. Ale warto sprawdzić na telefonie rzeczy z tabeli niżej (zwłaszcza zdjęcia i prawdziwy eksport z Google).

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

**Decyzje na później**
- ☐ **Logo:** od zera w nowym czacie Claude Design, kiedy zechcesz.
- ☐ **Zdjęcia a Google Play:** uprawnienie do zdjęć podlega osobnej polityce sklepu. Przy publikacji trzeba je uzasadnić (albo zmienić sposób wybierania zdjęć). Szczegóły w planie, E9.

**Ręczne usuwanie plików:** nic.

---

## 🛠️ Do zrobienia przez Claude'a (po kolei)

| | Co to jest (po ludzku) | Plan | Kto |
|---|---|---|---|
| ☐ | **Nowy wygląd startu.** Ekran startowy „papier i tusz”, nowa ikona, brak przycisku „Wejdź”, baner offline, kopia zapasowa, surowy przegląd wyglądu wszystkich ekranów. Przy okazji P3, P5, P7. | E12 (wygląd) | Claude **Opus** |

### Drobne poprawki (zrobią się przy E12 wygląd)

| | Co jest nie tak | Nr |
|---|---|---|
| ☐ | Puste białe prostokąty zamiast numerów dróg | P3 |
| ☐ | Przy pierwszym wejściu w kontynent kamera sama zjeżdża na Ciebie i blokuje przybliżenie | P5 |
| ☐ | Porównać mgłę w apce z zatwierdzonym prototypem | P7 |

Nowe, drobne (z tej sesji, do przeglądu wyglądu): napis na górze mapy wciąż pokazuje „Czechy”, gdy kamera jest nad Polską po wyszukaniu; pasek pod mapą jest jasny także w nocy; lampiony z bliska są subtelne.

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

E11 (społeczność) przeniesione do „Na później”.
