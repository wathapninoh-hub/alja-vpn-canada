# ALJA VPN Canada
Client OpenVPN Android minimal (Kotlin). Au lancement: télécharge la liste publique VPN Gate (https://www.vpngate.net/api/iphone/), filtre les serveurs Canada (CA), choisit le meilleur score, décode la config .ovpn en mémoire (aucun config/secret dans le repo), bouton Connecter/Déconnecter.
Moteur: io.github.tim06:openvpn:1.1.3 (fork Apache-2.0 d'ics-openvpn/OpenVPN3, Maven Central) — ics-openvpn original est GPL et non publié sur Maven.
⚠️ VPN Gate = serveurs bénévoles publics: gratuit mais PAS garanti sécurisé/confidentiel; ne pas utiliser pour banque/mots de passe sensibles.
Build: GitHub Actions (workflow Build APK) ou `gradle assembleDebug` (JDK17).
