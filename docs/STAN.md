# Tripail — stan (dla mnie)

> Ostatnia aktualizacja: **2026-12-03** (po porządkach w repo).
> Tylko ten plik czytasz na co dzień. Szczegóły dla Claude'a są w `docs/PLAN.md` (numery w nawiasach, np. **E8**, **P1**, prowadzą tam). Nowe pomysły zapisuj w `docs/POMYSLY.md`.
> Claude po każdej sesji aktualizuje ten plik.

---

## ▶️ Teraz

- Następne do zrobienia: **E8 + E9 + E10** (Sonnet). Mogą iść razem w jednym czacie.
- Nic nie czeka na Ciebie pilnie.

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

**Decyzje na później**
- ☐ **Logo:** od zera w nowym czacie Claude Design, kiedy zechcesz.

**Ręczne usuwanie plików:** nic.

---

## 🛠️ Do zrobienia przez Claude'a (po kolei)

| | Co to jest (po ludzku) | Plan | Kto |
|---|---|---|---|
| ☐ | **Statystyki i paszport.** Liczniki „12 miast · regiony 5/16 · 34% okolic” zamiast samego procentu. Paszport z pieczątkami krajów, pieczątka wjeżdża przy przekroczeniu granicy. Lekka wibracja przy nowym mieście i kraju. | E8 | Claude **Sonnet** |
| ☐ | **Wczytaj dawne podróże.** Ze zdjęć w galerii (gdzie były robione) albo z eksportu Osi czasu Google. Wszystko zostaje na telefonie. | E9 | Claude **Sonnet** |
| ☐ | **Dodatki.** Noc z ciepłymi lampionami nad miastami, panel „W okolicy / co tu zobaczyć” (max 3 rzeczy), notatki do miast, „Moja historia” (▶ odtwarza, jak odkrywałeś świat), ekran ustawień. Przy okazji poprawki P1, P2, P6. | E10 | Claude **Sonnet** |
| ☐ | **Teksty PL/EN i porządki.** Jedne, proste słowa w całej apce. Przy okazji P4. | E12 (teksty) | Claude **Sonnet** |
| ☐ | **Nowy wygląd startu.** Ekran startowy „papier i tusz”, nowa ikona, surowy przegląd wyglądu wszystkich ekranów. Przy okazji P3, P5, P7. | E12 (wygląd) | Claude **Opus** |

### Drobne poprawki (zrobią się przy etapach wyżej)

| | Co jest nie tak | Kiedy | Nr |
|---|---|---|---|
| ☐ | Noc: lekka mgła za wyraźna, złoty brzeg mgły prawie niewidoczny | przy E10 | P1 |
| ☐ | Noc: napis „Dotknij kraju…” nieczytelny (granat na granacie) | przy E10 | P2 |
| ☐ | „Ostatnie” w lupce nie pamiętają kraju/regionu klikniętego na mapie | przy E10 | P6 |
| ☐ | Słowo „powiat” w wynikach wyszukiwarki | przy E12 teksty | P4 |
| ☐ | Puste białe prostokąty zamiast numerów dróg | przy E12 wygląd | P3 |
| ☐ | Przy pierwszym wejściu w kontynent kamera sama zjeżdża na Ciebie i blokuje przybliżenie | przy E12 wygląd | P5 |
| ☐ | Porównać mgłę w apce z zatwierdzonym prototypem | przy E12 wygląd | P7 |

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

E11 (społeczność) przeniesione do „Na później”.
