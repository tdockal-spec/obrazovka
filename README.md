# HalfScreen Photo Launcher (Android)

Nativní aplikace pro Android (minSdk 24 / Android 7.0+, doporučeno Android 12–15), která zobrazí vybranou fotku v horní polovině displeje a ve spodní polovině spustí zvolenou aplikaci (`com.spotify.music`).

## Možnost A: Sestavení APK online bez instalace do PC (GitHub Actions)
1. Rozbalte tento ZIP archiv.
2. V prohlížeči na **github.com** vytvořte nový repozitář a nahrajte do něj všechny soubory (včetně skryté složky `.github`).
3. Otevřete záložku **Actions** — workflow *Sestavit Android APK* se spustí automaticky v cloudu.
4. Po cca 2 minutách si ze sekce **Artifacts** stáhněte hotový soubor `HalfScreenPhoto-debug-apk.zip` obsahující `app-debug.apk`.

## Možnost B: Sestavení v Android Studiu
1. Rozbalte tento ZIP archiv do složky v počítači.
2. Otevřete **Android Studio**, zvolte **Open** a vyberte rozbalenou složku `HalfScreenPhotoLauncher`.
3. Počkejte na synchronizaci Gradle a sestavte APK přes **Build > Build APK(s)**.
