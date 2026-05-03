# 🔐 SecureSync Vault

SecureSync Vault est une application Android sécurisée permettant de stocker, gérer et synchroniser des données sensibles telles que mots de passe, notes et fichiers, tout en garantissant un haut niveau de protection et de confidentialité.

---

## 🚀 Fonctionnalités principales

### 🔐 Coffre-fort numérique

* Stockage sécurisé des mots de passe (URL, notes, force)
* Notes sécurisées avec support Markdown
* Stockage de fichiers avec métadonnées
* Organisation via catégories, tags et favoris
* Chiffrement local AES de toutes les données

---

### 🛡️ Sécurité avancée

* Authentification biométrique (empreinte digitale, Face ID)
* Mode furtif (application déguisée en calculatrice)
* Capture d’intrus (photo automatique en cas d’échec de connexion)

---

### ⌨️ Autofill & intégration système

* Service Autofill (Android 8 à 13)
* Credential Provider (Android 14+)
* Détection automatique des nouvelles connexions
* Suggestion d’enregistrement des identifiants

---

### ☁️ Synchronisation & sauvegarde

* Synchronisation multi-appareils
* Gestion des conflits (local vs distant)
* Import / Export des données chiffrées
* Notifications en temps réel (Firebase Cloud Messaging)

---

### 📊 Tableau de bord de sécurité

* Détection des mots de passe faibles ou réutilisés
* Analyse de l’ancienneté des mots de passe
* Score global de sécurité
* Recommandations personnalisées

---

### 📜 Journal d’activité (Audit Log)

* Historique complet des actions utilisateur
* Logs de connexion et événements critiques
* Informations sur appareil et adresse IP

---

### 📷 OCR intelligent

* Extraction de texte depuis images
* Scan de documents et cartes
* Intégration Google ML Kit

---

## 🏗️ Architecture

L’application suit une architecture moderne basée sur :

* MVVM (Model - View - ViewModel)
* Base de données locale (Room / ORM)
* API REST pour la synchronisation
* Services Android (Autofill, Credential Provider)
* Firebase (notifications temps réel)

---

## 🔒 Sécurité

* Chiffrement AES des données locales
* Authentification forte (biométrie + mot de passe maître)
* Isolation des données sensibles
* Protection contre accès non autorisé

---

## 🛠️ Technologies utilisées

* Kotlin / Java
* Android SDK
* CameraX
* Google ML Kit
* Firebase Cloud Messaging
* Room Database

---

## 📦 Installation

```bash
git clone https://github.com/username/securesync-vault.git
```

Ouvrir le projet avec Android Studio puis :

```bash
Build → Run
```

---

## 📌 Cas d’utilisation

* Gestion sécurisée des mots de passe
* Stockage de documents sensibles
* Synchronisation de données privées
* Analyse de sécurité personnelle

---

## ⚠️ Bonnes pratiques

* Ne jamais partager votre mot de passe maître
* Activer la biométrie pour plus de sécurité
* Sauvegarder régulièrement vos données
* Vérifier le score de sécurité périodiquement

---

## 📄 Licence

Ce projet est sous licence MIT.

---

## 👩‍💻 Auteur

Développé par [Ben lazreg haifa]

---