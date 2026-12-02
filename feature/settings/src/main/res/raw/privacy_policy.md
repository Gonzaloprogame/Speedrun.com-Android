# Speedrun Mobile Privacy Policy

Last updated: December 2, 2026

Speedrun Mobile is an independent app to browse public speedrun.com data and practice speedruns with local tools. It is not affiliated with or endorsed by speedrun.com.

## Summary

- The app has no server of its own: the developer does not receive, store or sell any of your data.
- There is no advertising, analytics, tracking or third-party crash reporting.
- Your splits, attempts, favorites and history are stored only on your device.
- The speedrun.com API key is optional, encrypted on the device and only sent to speedrun.com.

## Data sent to speedrun.com

To show games, leaderboards, runs and runners, the app makes requests to the official speedrun.com API (https://www.speedrun.com/api/v1). Those requests include what you search for or open (for example, a game name) and, like any internet connection, your IP address and the app identifier ("SpeedrunMobile/1.0 (Android)"). Images are loaded from the addresses returned by the API. speedrun.com processes that data under its own privacy policy.

## speedrun.com API key (optional)

You can link your account by pasting your personal speedrun.com API key. The app never asks for your password.

- It is validated with speedrun.com before being saved.
- It is stored encrypted (AES-256-GCM) with an Android Keystore key that cannot leave the device.
- It is excluded from backups and device-to-device transfers.
- It is only sent, in the X-API-Key header over HTTPS, to speedrun.com and only on the requests that need it: your profile, your official notifications and, if you are a moderator, verifying or rejecting runs.
- You can delete it at any time in Settings. To also invalidate it on the server, regenerate it on speedrun.com.

## Data stored on your device

The app stores locally: your preferences (language, theme, timer), favorites and followed items, history of visited games, runs, runners and leaderboards, a cache of API responses for offline use, your split sets, attempts, local challenges and races, and the state of the running timer. This data is not sent to the developer.

If you share a card of your PB or of a run, the image is generated on the device and only sent to the app you pick in the share sheet.

If Android backup is enabled, the system may include this local data (never the API key) in your Google account backup, depending on your settings.

## Permissions

- Internet and network state: to query the speedrun.com API and check connectivity.
- Notifications (optional): only if you enable following, to alert you about new records, PBs or changes in what you follow. Checks run periodically in the background with WorkManager, with at most 30 requests per check, and can be turned off in Settings.
- Vibration: optional haptic feedback for the timer.

## External links

Videos, speedrun.com pages and other links open in your browser or the corresponding app. What happens there depends on those services.

## YouTube videos

If you tap "Watch here" on a run with a YouTube link, the app loads the official YouTube player (youtube.com) inside the app. From that moment YouTube (Google) receives your IP address and whatever data its player needs, under Google's privacy policy. Nothing is loaded from YouTube until you tap the button, and in Settings > Videos you can turn this off to open videos outside the app.

## Use of speedrun.com data

speedrun.com data is published under the CC BY-NC 4.0 license. The app shows it with attribution, for non-commercial purposes, does not scrape and does not use leaderboard data to train artificial intelligence models.

## Children

The app is not directed at children under 13 and does not knowingly collect personal data from any user.

## How to delete your data

Delete the API key in Settings, remove favorites, splits or history inside the app, or erase everything by uninstalling the app or from Android Settings > Apps > Speedrun Mobile > Storage > Clear data.

## Changes

If this policy changes, the new version will be published with its update date in the app and on the Google Play listing.

## Contact

For any privacy question, write to the developer contact email shown on the Speedrun Mobile listing on Google Play.
