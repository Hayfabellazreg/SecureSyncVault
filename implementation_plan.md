# Implémentation de la vérification de l'E-mail & Tests Cloud/Hors-ligne

Pour répondre à vos demandes, voici les explications et le plan technique.

## 1. Comment tester le Cloud et le mode Hors-ligne (Offline) ?

L'application a été conçue ("Offline First") grâce au système de répertoires d'authentification (`AuthRepository.kt`).
* **Test hors-ligne (Offline) :** Activez simplement le **Mode Avion** sur votre téléphone ou coupez le Wi-Fi/Données Mobiles, puis essayez de vous inscrire ou de vous connecter. Vous verrez que l'application va créer le compte ou vous connecter automatiquement en lisant/écrivant directement dans la base de données locale encryptée du téléphone (grâce au mécanisme de secours `localFallback`).
* **Test Cloud (Online) :** Actuellement, l'URL de l'API est définie sur `https://api.securesyncvault.com/v1/`. S'il s'agit d'un serveur d'API réel que vous possédez, assurez-vous simplement d'avoir une connexion internet, et l'application appellera directement ce serveur. S'il s'agit d'une URL factice de test, il faudrait configurer un faux serveur (comme Postman Mock Server) pour intercepter et répondre aux requêtes réseau.

---

## 2. Plan d'implémentation : Vérification par E-mail

Puisque nous n'avons pas d'accès direct au code d'une API backend permettant d'envoyer réellement des e-mails, je propose d'implémenter un **système de vérification d'e-mail simulé dans l'application Android**.

### Changements proposés

#### [MODIFIÉ] `Models.kt`
- Ajout d'un nouvel état d'authentification : `AuthState.VerificationRequired` qui stockera temporairement l'email, le mot de passe, le pseudo, et le code secret simulé (ex: "123456").

#### [MODIFIÉ] `AuthViewModel.kt`
- Modification de la fonction `register(...)`. Au lieu d'appeler directement le dépôt distant/local pour s'inscrire, elle simulera l'envoi d'un e-mail et définira l'état sur `VerificationRequired`.
- Ajout d'une nouvelle fonction `verifyEmail(code: String)`. Si le code entré par l'utilisateur correspond au code exigé (123456), alors nous procèderons à la véritable création de compte locale & distante (`authRepository.register`).
- Ajout d'une fonction `resendCode()` pour simuler le renvoi du code.
- Ajout d'une fonction `cancelRegistration()` pour retourner à l'écran de Login.

#### [MODIFIÉ] `AuthScreens.kt`
- Création d'un nouvel écran UI **`EmailVerificationScreen`**. Cet écran demandera à l'utilisateur d'entrer le code à 6 chiffres envoyé à son adresse e-mail.
- Un design sécurisé et soigné (style Vault) dans la continuité des écrans Login/Register, avec un champ de texte spécifiquement conçu pour le code (OTP).

#### [MODIFIÉ] `VaultNavGraph.kt`
- Enregistrement du chemin de navigation `Screen.EmailVerification.route`.
- Logique mise à jour pour observer l'état `AuthState.VerificationRequired` et rediriger automatiquement l'utilisateur vers cet écran.

> [!IMPORTANT]
> **Validation Requise**  
> Étant donné que le backend réel n'est pas fourni dans ce projet, l'application vous affichera toujours un faux code de test (ex: `123456`) (et une alerte visuelle) à utiliser lors de la vérification afin que l'interface fonctionne. C'est idéal pour le développement. Le vrai backend s'intégrera très facilement par-dessus à l'avenir.
> **La modification de ce parcours utilisateur vous convient-elle ?**
