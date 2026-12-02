#!/usr/bin/env bash
# Copies the app's fonts, icon and demo-data screenshots into public/.
# Screenshots come from: ./gradlew :app:testDebugUnitTest -PstoreAssets=true --tests '*ScreenAudit*' --tests '*Store*'
# and :feature:splits:testDebugUnitTest --tests '*ShareCard*' (run from the repository root).
set -euo pipefail
cd "$(dirname "$0")/.."
R=../../..
S=$R/app/build/outputs/store
G=$R/docs/play-store/graphics
mkdir -p public/screens public/fonts
for k in 0 1 2 3 4 5 6; do cp "$S/video_timer_es/timer_seq_$k.png" public/screens/; done
cp "$G/phone-es-3-leaderboard.png" public/screens/leaderboard.png
cp "$G/phone-es-7-multitimer_race.png" public/screens/race.png
cp "$S/video_extra_es/moderation_review.png" public/screens/review.png
cp "$R/feature/splits/build/outputs/share/pb_card.png" public/screens/pb_card.png
cp "$G/icon-512.png" public/icon.png
cp "$R/core/designsystem/src/main/res/font/space_grotesk.ttf" "$R/core/designsystem/src/main/res/font/jetbrains_mono.ttf" public/fonts/
echo "assets ready"
