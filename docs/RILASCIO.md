# Pubblicare una nuova versione

Gli APK si compilano su GitHub Actions: in locale serve solo Android Studio per sviluppare e provare l'app.

## Una tantum: chiave di firma

Android accetta un aggiornamento solo se è firmato con **la stessa chiave** della versione installata. Se la chiave si perde, gli amici dovranno disinstallare l'app (perdendo i dati) per installare la nuova: conservala con cura, con una copia di riserva fuori dal PC.

1. Installa [Android Studio](https://developer.android.com/studio): contiene `keytool`.
2. Crea la chiave **fuori dalla cartella del progetto** (le password le sceglie e le digita chi esegue il comando):

   ```powershell
   & "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v -keystore "$HOME\cambiopalla-release.jks" -alias cambiopalla -keyalg RSA -keysize 4096 -validity 10000
   ```

3. Carica la chiave e le password come segreti del repository (ogni comando chiede il valore da digitare):

   ```powershell
   gh secret set KEYSTORE_BASE64 --repo FeeeedeBu/cambiopalla --body ([Convert]::ToBase64String([IO.File]::ReadAllBytes("$HOME\cambiopalla-release.jks")))
   gh secret set KEYSTORE_PASSWORD --repo FeeeedeBu/cambiopalla
   gh secret set KEY_ALIAS --repo FeeeedeBu/cambiopalla
   gh secret set KEY_PASSWORD --repo FeeeedeBu/cambiopalla
   ```

   `KEY_ALIAS` è `cambiopalla`. Se in `keytool` non hai dato una password diversa alla chiave, `KEY_PASSWORD` è uguale a `KEYSTORE_PASSWORD`.

## Ogni versione

```powershell
git tag v0.1.0
git push origin v0.1.0
```

La GitHub Action **Release** compila l'APK firmato e crea la Release `v0.1.0` con il file `CambioPalla-0.1.0.apk`. Il link da mandare agli amici è sempre <https://github.com/FeeeedeBu/cambiopalla/releases/latest>.

## Compilare in locale

Apri la cartella in Android Studio. Per firmare in locale una build di release crea `keystore.properties` nella radice del progetto (è escluso da git):

```properties
storeFile=C:/Users/<utente>/cambiopalla-release.jks
storePassword=...
keyAlias=cambiopalla
keyPassword=...
```
