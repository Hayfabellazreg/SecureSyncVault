# Polices requises — res/font/

Télécharger depuis Google Fonts et placer dans ce dossier :

## JetBrains Mono
https://fonts.google.com/specimen/JetBrains+Mono
- jetbrains_mono_regular.ttf   (weight 400)
- jetbrains_mono_bold.ttf      (weight 700)

## Plus Jakarta Sans
https://fonts.google.com/specimen/Plus+Jakarta+Sans
- plus_jakarta_sans_regular.ttf   (weight 400)
- plus_jakarta_sans_medium.ttf    (weight 500)
- plus_jakarta_sans_semibold.ttf  (weight 600)
- plus_jakarta_sans_bold.ttf      (weight 700)

## Commande rapide (macOS/Linux avec wget)
```bash
# JetBrains Mono
wget "https://fonts.gstatic.com/s/jetbrainsmono/v18/tDbY2o-flEEny0FZhsfKu5WU4xD-IQ.woff2" -O jetbrains_mono_regular.ttf
wget "https://fonts.gstatic.com/s/jetbrainsmono/v18/tDbV2o-flEEny0FZhsfKu5WU4xD-IQ.woff2" -O jetbrains_mono_bold.ttf

# Plus Jakarta Sans — télécharger depuis Google Fonts directement
```

Sans ces fichiers, le projet ne compilera pas (référencés dans Typography.kt).
