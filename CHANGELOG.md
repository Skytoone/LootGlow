# Changelog

Toutes les modifications notables de **LootGlow** sont documentées dans ce fichier.

Le format est basé sur [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/), et ce projet suit la gestion de version sémantique.

## [Unreleased]

## [1.6.5] - 2026-12-07

### Ajouts
- **Menu Préférences & Filtre de Butin (`/lg gui` ou `/lg settings`)** *(permission `lootglow.gui`, activée par défaut)* :
  - Permet à chaque joueur d'activer/désactiver les effets visuels, l'aimant à butin et les alertes actionbar.
  - Sous-menu **Filtre de Rareté** pour ignorer certaines catégories de butin (sauvegardé en base SQLite).
  - Nouvelle option `settings.loot-filter.block-manual-pickup` dans `LootGlow-Core/src/main/resources/config.yml` pour bloquer aussi le ramassage manuel des raretés ignorées.
- **Support multi-langue (EN / FR)** :
  - Remplacement de `messages.yml` par `messages_en.yml` et `messages_fr.yml`.
  - Nouvelle option `settings.language` (`"en"` ou `"fr"`, avec fallback automatique sur l'anglais).
- **Nouvelles commandes admin** :
  - `/lg debug` : active/désactive le mode debug en temps réel.
  - `/lg test [category]` : fait apparaître un drop de test devant le joueur (utilise l'item en main ou un item par défaut de la catégorie).
- **API d'animations de particules (`LootGlow-API`)** :
  - Nouvelles classes `ParticleAnimation` (presets `orbit`, `helix`, composition `andThen`, `filter`, `interval`, `offset`), `ParticleAnimationContext`, `ParticleAnimationRegistry` et `ParticleBuilder`.
  - Ajout de `.particleAnimation(...)` et `.withParticleAnimation(...)` sur `LootGlowItemBuilder`.
- **Détection d'items custom étendue** : support amélioré de **EcoItems**, **Auxilium** et **LibreForge** (nouvelles clés PDC + fallback via l'API EcoItems).
- **Tests unitaires** : ajout des tests pour `ParticleAnimationRegistry`, `ConfigParser`, `CategoryConfig` et `FarmingConfig`.

### Améliorations & Changements
- **PacketEvents** : mise à jour de `packetevents-spigot` de `2.0.0` vers `2.7.0`.
- **Catégorie `epic`** : couleur passée de `LIGHT_PURPLE` à `DARK_PURPLE` (l'alias `"purple"` dans `ConfigParser` pointe désormais vers `DARK_PURPLE`).
- **Sacs de butin (Groupes)** : le sac prend désormais la couleur de la rareté la plus élevée du groupe et ajuste son échelle et sa hauteur selon le matériau du sac.
- **Détection de catégorie** : priorité réorganisée (ID custom → lore/NBT/tiers → matériau) avec support du texte brut sans codes couleur et détection automatique de couleur depuis le nom de l'item.
- **Parsing des sons** : mise en cache via `Registry.SOUNDS` acceptant les clés `minecraft:`, les clés courtes et les anciens noms `ENUM_STYLE`.
- **Rebond (`bouncing.blocked-blocks`)** : liste vide par défaut (ne bloque plus l'herbe par défaut).
- **Folia** : migration des appels asynchrones/synchrones de `DatabaseManager` vers `FoliaScheduler`.

### Corrections
- **Conteneur de butin (GUI de groupe)** :
  - Correction des désynchronisations de slots lors du retrait d'items (`slotMap` dédié au lieu de l'index brut de la liste).
  - Dissolution propre du groupe lorsqu'il ne reste qu'un seul item (restauration de l'alignement, de la rotation et du scale au sol).
- **Ramassage clic droit (RMB)** : prise en charge correcte de `rmb-pickup.enable-for-groups` avec dissolution du groupe.
- **Animation d'aspiration** : correction de la disparition prématurée de l'affichage volant lors du ramassage (`removeGlowKeepDisplays` + création d'un `ItemDisplay` de secours).
- **Aimant à butin** : respect des régions bloquées **WorldGuard**, du filtre de raretés ignorées du joueur, et synchronisation de l'état via `LootStateRepository`.
- **Configuration & Reload** :
  - Compatibilité avec les clés `settings.holograms.*` (en plus de `settings.hologram.*`) et `settings.loot-protection.*` (en plus de `settings.protection.*`).
  - Correction de l'échappement YAML dans `ConfigUpdater` (`\`, `"`, `{`, `}`, `-`, `?`).
  - `/lg reload` recharge désormais toute la configuration du plugin, et les préférences des joueurs déjà connectés sont rechargées au démarrage.
- **Hologrammes & Raretés** : meilleure détection des items non catégorisés (`hide-uncategorized`), désactivation des raretés codées en dur si la section `rarities` est configurée, et prise en compte de `particle-animation` même sans liste `items`.
- **Visuels & Stabilité** : désactivation effective des ombres quand `shadows.enabled: false`, correction de l'interpolation et du LOD sur les marqueurs de farming, nettoyage complet des entités dans `VisualSpawner.removeGlow`, et sécurisation de `/lg stats` / `/lg top` (joueur hors-ligne ou UUID invalide).
