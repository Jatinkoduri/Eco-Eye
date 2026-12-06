# Eco-Eye demonstration / recording script

No video has been recorded. Use an emulator or device with the isolated debug APK and a permitted sample plant photo. Before recording a live example, start the local backend with a configured key and set `adb reverse tcp:8000 tcp:8000`; do not show the key. If the backend is unavailable, choose the explicitly labeled demo flow and say it does not analyze the image.

1. **Identify:** From Home, choose Camera or Gallery; capture/select a photo, review it and choose **Identify with Pl@ntNet** for live candidates or **Try demo results** for fixed examples. Select a candidate and confirm. Point out that a candidate is not a verified identification and that scores are estimates. The demo has fixed examples regardless of photo.
2. **Safety:** On Details distinguish **Your submitted photo** from any labeled reference image. Open **Plant safety**, describe the listed precautions or the unavailable-information state, open a cited source if available, and return. Do not assert that the app makes a plant safe to touch or eat.
3. **Save and reopen:** Save the discovery, choose **View saved**, force-stop/reopen the test app if demonstrating persistence, and open the same entry and its submitted photo. Optionally show History and explain its separate setting and confirmation before clearing.

Conclude with the local-backend requirement, the curated-content coverage, uncertainty, and the absence of production authentication/deployment. No real live recognition or human test results should be represented unless observed during the recording.
