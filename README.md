# Gestion des formations - Spring Boot 3.3 (Java 17)

Spring MVC + Thymeleaf + Spring Data JPA + Spring Security + Bean Validation (H2 par defaut, MySQL optionnel).

## Lancer
    mvn spring-boot:run
Ouvrir http://localhost:8081  (port modifiable : `server.port` ou variable d'environnement PORT)

## Comptes de demonstration
| Role  | Login | Mot de passe | Droits |
|-------|-------|--------------|--------|
| ADMIN | admin | admin123     | Tout : apprenants, formateurs, themes, sessions, inscriptions |
| USER  | user  | user123      | Consultation : accueil, recherche, sessions |
Tout nouveau compte cree via **Creer un compte** a le role USER.
La connexion accepte le nom d'utilisateur OU l'email.

## Fonctionnalites
- **Connexion / Inscription / Mot de passe oublie** (comptes stockes en base, mots de passe BCrypt)
- **Jour / nuit** : bouton en haut (choix memorise)
- **Langues** : Francais, English, Arabic (affichage droite-gauche), Espanol. Fichiers `src/main/resources/messages*.properties`
  (ajouter une langue = copier `messages_en.properties` en `messages_xx.properties` + l'ajouter dans `LangController` et le menu `parts.html`)
- **Validation** (serveur, messages traduits) : CIN = 8 chiffres, noms 2-50 lettres, email au bon format, dates coherentes
  (naissance passee, age >= 16, fin >= debut, session <= 365 jours), unicite CIN / email / nom d'utilisateur / inscription,
  mot de passe >= 8 caracteres avec majuscule + minuscule + chiffre

## Securite (jetons)
- **Jeton CSRF** sur tous les formulaires (Spring Security)
- **Jeton anti-robot Cloudflare Turnstile** verifie cote serveur (connexion, inscription, mot de passe oublie).
  Les cles dans `application.properties` sont les cles de TEST officielles de Cloudflare (le widget reussit toujours).
  En production : creer un site Turnstile sur https://dash.cloudflare.com et remplacer `app.turnstile.site-key` et `secret-key`.
  Hors ligne : `app.turnstile.enabled=false`.
- **Jeton de reinitialisation du mot de passe** : aleatoire (256 bits), a usage unique, expire en 30 min, seule son empreinte SHA-256 est stockee.
  Sans serveur mail configure, le lien est affiche dans la **console** du serveur (cherchez "LIEN DE REINITIALISATION").
  Pour de vrais emails : renseigner `spring.mail.host`, `spring.mail.port`, `spring.mail.username`, `spring.mail.password`.
- **Anti force brute** : 5 echecs => compte verrouille 15 min (`app.security.*`)
- **Remember-me** (14 jours), cookies supprimes a la deconnexion, reponse identique que l'email existe ou non (pas d'enumeration)

## Scenario de test du cahier des charges
1. admin / admin123  >  Gestion des themes  >  Nouveau theme `Developpement Web avec Spring`
2. Gestion des sessions  >  Nouvelle session : description `Developpement d'applications Web avec Spring Boot`, theme (liste), du 02/11/2026 au 13/11/2026
3. Gestion des apprenants : 3 apprenants existent deja, ajoutez-en
4. Inscriptions : inscrire des apprenants a la session
5. Rechercher une formation : theme + du 01/11/2026 au 30/11/2026

## MySQL
    mvn spring-boot:run -Dspring-boot.run.profiles=mysql
(adapter `application-mysql.properties`)
