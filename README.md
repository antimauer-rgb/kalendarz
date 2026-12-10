# ❄ Kalendarz Adwentowy (Paper 26.x)

Plugin z codziennymi nagrodami: kalendarz z prezentami, losowanie w GUI w stylu ruletki,
rzadkości (Zwykły → Mityczny), anonimowe ogłoszenia o rzadkich dropach i przypomnienia na czacie.

## Instalacja
1. Pobierz `kalendarz.jar` z zakładki **Releases** (tag `latest`) albo z artefaktu w **Actions**.
2. Wrzuć do `plugins/` serwera Paper 26.x (Java 25) i zrestartuj.

## Zasady odbierania
- Prezent odbierasz co **24 h** (liczone od chwili odebrania, zmienisz w configu / GUI).
- Nieodebrany prezent **nie przepada**, ale **nie kumuluje się** - czeka zawsze maksymalnie 1.
  Odbierzesz go później, a kolejny dopiero 24 h po odebraniu.
- Dzień finałowy gwarantuje minimum rzadkość `EPIC` (`calendar.final-day-min-rarity`).

## Komendy i uprawnienia
| Komenda | Opis | Uprawnienie |
|---|---|---|
| `/kalendarz` (`/adwent`) | Otwiera kalendarz; `odbierz`, `info`, `pomoc` | `kalendarz.use` (domyślnie wszyscy) |
| `/drop` | Co można wylosować i z jaką szansą | `kalendarz.drop` (wszyscy) |
| `/dropadmin` | Panel admina w GUI; `reload`, `reset <gracz>`, `skip <gracz>` | `kalendarz.admin` (OP) |

## Panel `/dropadmin`
- Zakładki rzadkości u góry; **−/+** zmieniają wagę rzadkości (szansę widać od razu w procentach).
- **Kliknij przedmiot w swoim ekwipunku**, aby dodać go do wybranej rzadkości.
- Na nagrodzie: LPM/PPM waga ±1, Shift+LPM/PPM ilość ±1, `Q` usuwa.
- Dzwonek: ogłaszanie wszystkim (LPM) i fajerwerki (PPM). Komparator: ustawienia (czas, przypomnienia, reload).

## Ogłoszenia
Rzadkości z `broadcast: true` (domyślnie Legendarny i Mityczny) wysyłają **anonimową** wiadomość
„Ktoś właśnie otrzymał … z kalendarza adwentowego!” do reszty serwera. Gracz o każdym swoim dropie
dostaje wiadomość i tytuł tylko dla siebie.

## Nagrody-komendy (rewards.yml)
```yaml
entries:
  vip:
    command: "lp user %player% parent addtemp vip 7d"
    icon: GOLDEN_HELMET
    display: "<gold>Ranga VIP na 7 dni"
    weight: 1
```

## Build
Workflow `.github/workflows/build.yml` sam wybiera najnowsze `paper-api` 26.3 (a jeśli go nie ma, najnowsze 26.x),
buduje projekt na Javie 25 i publikuje `kalendarz.jar` jako artefakt oraz w Release `latest`.
Lokalnie: `mvn -Dpaper.version=<wersja> clean package` (wymaga JDK 25).
