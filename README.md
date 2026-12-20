# Widgetify

Open-source Formula 1 widgets for Android. Built with Kotlin and Jetpack Compose.

Pulls live standings, schedules, and results from [Jolpica-F1](https://github.com/jolpica/jolpica-f1), driver headshots from [OpenF1](https://openf1.org/), track layouts from [bacinger/f1-circuits](https://github.com/bacinger/f1-circuits), and race-week weather from [Open-Meteo](https://open-meteo.com/).

## Samples

### Next Race & Results
| Next Race | Last Race Results |
| :---: | :---: |
| ![Next Race](screenshots/preview_next_race.png) | ![Last Race](screenshots/preview_last_session.png) |

### Standings
| Driver Standings (WDC) | Constructor Standings (WCC) |
| :---: | :---: |
| ![WDC](screenshots/preview_wdc.png) | ![WCC](screenshots/preview_wcc.png) |

### Cards
| Driver | Team |
| :---: | :---: |
| ![Driver](screenshots/preview_driver.png) | ![Team](screenshots/preview_team.png) |

### Minimal / Transparent
| Driver | Team | Countdown |
| :---: | :---: | :---: |
| ![Transparent Driver](screenshots/preview_trans_driver.png) | ![Transparent Team](screenshots/preview_trans_team.png) | ![Transparent Countdown](screenshots/preview_trans_countdown.png) |

## What's inside

- **9 widgets** across home screen and lockscreen (Next Race, Last Race, WDC, WCC, Driver, Team, plus 3 transparent minimalist ones).
- **Scrollable WDC** standings that adjust cleanly when resized narrower.
- **Race alerts** 5 minutes before Sprint Qualifying, Sprint, Qualifying, and Grand Prix (skips practices). Tap the notification to jump straight into whichever app you pick.
- **6 themes**: Default, Formula 1, Dark, Light, Translucent, and Transparent.
- **12h/24h time**, Celsius/Fahrenheit, optional countdown or track map.
- **Weather** shows up within 2–3 days of a race so you aren't staring at useless forecasts months out.
- **Long-press to configure** — tapping a widget won't accidentally open settings.
- **OTA updates** via GitHub Releases from **More → Check for Updates**.

## Install

Grab the latest APK from [Releases](https://github.com/Abaymelethil/widgetify/releases), or build it yourself:

```bash
git clone https://github.com/Abaymelethil/widgetify.git
cd widgetify
./gradlew assembleDebug
```

Requires Android 8.0 (API 26) or newer.

## Contact

Made by **Abay** — [GitHub](https://github.com/Abaymelethil) · abay@astermail.org
