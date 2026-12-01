# Poker Banque

Application Android qui sert de **banque** pour une soirée poker : jetons de chacun, mises, pot, gagnant.
Les cartes restent physiques, l'appli ne gère que l'argent.

## Comment ça marche

- **Téléphone hôte** : il lance un petit serveur (port 8080) et affiche les liens à donner (`http://192.168.x.x:8080`).
- **Les autres joueurs** : ils ouvrent le lien dans n'importe quel navigateur, ou dans l'appli (bouton « Rejoindre une table »).
- **Sans internet** : le serveur est interne au réseau. Il suffit que tout le monde soit sur le même Wi-Fi, ou que l'hôte active le **partage de connexion** (point d'accès Wi-Fi) et que les autres s'y connectent. Aucun accès internet n'est nécessaire.

## Utilisation

1. Hôte : ouvrir l'appli, « Je suis l'hôte », régler les jetons de départ, puis partager le lien.
2. Joueurs : ouvrir le lien, saisir un prénom, s'asseoir.
3. En jeu : Miser (montant libre, ½ pot, pot, tapis), Suivre/Check, Se coucher.
4. L'hôte appuie sur « Nouveau tour de mises » entre les tours, puis sur « Gagnant » à la fin de la main (ou « Égalité »).
5. L'hôte peut ajouter ou retirer des jetons (recave) et exclure un joueur.

Si un joueur est déconnecté, il se reconnecte avec le même prénom et retrouve ses jetons.

## Compiler l'APK

1. Ouvrir ce dossier dans Android Studio (version récente), laisser Gradle se synchroniser.
2. Brancher un téléphone ou utiliser un émulateur, puis Run.
3. Pour un APK partageable : Build > Build APK(s).

Le code n'a pas pu être compilé ni testé dans cet environnement (pas d'accès réseau pour Gradle). Il faudra peut-être corriger de petites erreurs à la première compilation.

## Limites de cette V1

- Le serveur s'arrête si Android ferme l'appli en arrière-plan : garder l'écran de l'hôte ouvert (l'écran reste allumé automatiquement).
- Pas de mot de passe de table : n'importe qui sur le même réseau avec le lien peut rejoindre.
- Pas de QR code ni de service en arrière-plan (idées pour la V2), ni de blinds automatiques.
- Jouer à distance via internet nécessiterait un tunnel ou un serveur public, non inclus.
