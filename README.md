# CarTrack

Application Android de suivi des véhicules et de leurs entretiens. Le garage et son historique sont sauvegardés sur l’appareil.

## Compiler

Avec le JDK 17 et le SDK Android 35, lancer `./gradlew :app:assembleDebug`.
Les builds GitHub Actions publient aussi un APK de débogage pour les essais.

## Publier une mise à jour

1. Dans `app/build.gradle.kts`, augmente le `versionCode` et définis le `versionName`, par exemple `1.1.0`.
2. Génère un APK de distribution signé. Garde le même identifiant d’application et le même certificat de signature entre les versions distribuées.
3. Publie une GitHub Release stable marquée comme version la plus récente, avec le tag correspondant au `versionName`, par exemple `v1.1.0`. Attache l’APK signé à la release.

La vérification au lancement utilise la dernière release stable du dépôt public. L’application affiche une proposition si le tag est plus récent que la version installée et qu’un APK est joint. Les APK de débogage du workflow servent aux essais. Pour mettre à jour une installation existante, Android exige une signature compatible avec celle de l’APK déjà installé.
