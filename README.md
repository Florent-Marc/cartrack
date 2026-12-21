# CarTrack

Application Android de suivi des véhicules et de leurs entretiens. Le garage et son historique sont sauvegardés sur l’appareil.

## Compiler

Avec le JDK 17 et le SDK Android 35, lancer `./gradlew :app:assembleDebug`.
Les builds GitHub Actions publient aussi un APK de débogage pour les essais.

## Configurer la signature une seule fois

Crée un keystore Android privé, par exemple `cartrack-release.jks`, et conserve une sauvegarde de la clé, de son alias et de ses mots de passe. Utilise cette même clé pour toutes les versions distribuées.

Tu peux créer la clé sans Android Studio avec le JDK. La commande te demande un mot de passe et les informations du certificat.

```sh
keytool -genkeypair -keystore cartrack-release.jks -storetype PKCS12 \
  -alias cartrack -keyalg RSA -keysize 2048 -validity 10000
```

Avec ce keystore PKCS12, utilise le même mot de passe pour les deux secrets de mot de passe.

Ajoute les secrets suivants dans **Settings → Secrets and variables → Actions** sur GitHub.

| Secret | Valeur |
| --- | --- |
| `CARTRACK_KEYSTORE_BASE64` | Fichier du keystore encodé en Base64 |
| `CARTRACK_KEYSTORE_PASSWORD` | Mot de passe du keystore |
| `CARTRACK_KEY_ALIAS` | Alias de la clé dans le keystore |
| `CARTRACK_KEY_PASSWORD` | Mot de passe de la clé |

Avec GitHub CLI, tu peux transférer le keystore encodé directement, sans afficher sa valeur ni créer un fichier Base64 intermédiaire.

```sh
base64 < cartrack-release.jks | tr -d '\n' | gh secret set CARTRACK_KEYSTORE_BASE64 --repo Florent-Marc/cartrack
```

## Publier une version

1. Dans `app/build.gradle.kts`, augmente le `versionCode` à chaque mise à jour et définis le `versionName`, par exemple `1.1.0`.
2. Depuis **Actions → CarTrack release → Run workflow**, lance le workflow sur `master`. Il compile, signe et vérifie l’APK puis le joint à une release en brouillon. Le tag est dérivé de la version de l’APK, par exemple `v1.1.0`.
3. Ouvre le brouillon dans **Releases**, vérifie le contenu et publie-le comme dernière version stable. Le tag est créé par GitHub au moment de la publication.

Au lancement, CarTrack propose la dernière release stable si elle est plus récente que l’app installée et contient un APK. Pour qu’Android accepte la mise à jour, les APK distribués doivent garder le même identifiant d’application et être signés avec le même certificat. Les APK de débogage du workflow **Android build** servent aux essais.
