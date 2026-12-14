**Pour mettre à jour, ne désinstallez jamais l'application** : installez ce fichier APK par-dessus la version
déjà installée. Désinstaller gardeno efface votre jardin.

Crédits des données (stations de gel d'ECCC, municipalités du Québec) : voir
[NOTICE.md](https://github.com/wetwicky/gardeno/blob/main/NOTICE.md).

Pour vérifier le fichier : `sha256sum -c gardeno-X.Y.Z.apk.sha256`, puis `apksigner verify --print-certs` doit afficher
le certificat SHA-256 `1b3b063cafa46d668c6487d5375fc6fde48b9e892693f4e44f0f6f957c8a165f`
([docs/release-signing.md](https://github.com/wetwicky/gardeno/blob/main/docs/release-signing.md)).
