# Agora Helpdesk

Application interne de gestion de tickets, d'interventions techniques et de suivi de projets, développée avec **Spring Boot 4.2** (Java 21), **Angular 22** et **PostgreSQL 17**.

## Aperçu fonctionnel (MVP)

Accès direct à l'écran de connexion (sans landing page, interface sobre sans animations) pour les profils suivants :

- **Client (`ROLE_CLIENT`)** : créer un ticket et consulter/commenter les tickets de son organisation.
- **Technicien (`ROLE_TECHNICIAN`)** : consulter ses tickets assignés, démarrer / mettre en pause / reprendre / clôturer une intervention (calcul automatique des minutes effectives + détails supplémentaires).
- **Cadrant / Dispatcher (`ROLE_DISPATCHER`)** : consulter tous les tickets de tous les clients, suivre la charge des techniciens, affecter un ticket ou s'auto-affecter (hérite de `ROLE_TECHNICIAN`).
- **Coordinatrice & Directeurs (`ROLE_COORDINATOR`, `ROLE_DIRECTOR`)** : vue globale des tickets, métriques de performance et onglet **Suivi des Projets**.
- **Super Admin (`ROLE_SUPER_ADMIN`)** : gestion des sociétés clientes et comptes clients, ajout de collaborateurs/techniciens, configuration SMTP dynamique (notifications internes via serveur Mail Helpdesk Lab) et panneaux de paramétrage dédiés à la Direction.

Les interfaces d'intégration **Active Directory On-Premises (LDAPS)** (`DirectoryAuthenticator`) et **Exchange On-Premises** (`ExchangeMailGateway`) sont déjà présentes dans le backend et désactivées par défaut en MVP (`AD_ENABLED=false`, `EXCHANGE_ENABLED=false`).

## Architecture

- `backend/` : API REST Spring Boot 4.2, Spring Security (OAuth2 Resource Server JWT), Spring Data JPA, Flyway (`helpdesk` schema), Spring LDAP, Spring Mail, OpenAPI / Swagger UI.
- `frontend/` : SPA Angular 22 standalone components en mode strict, proxy dev `/api` → `http://localhost:8080`.
- `docker-compose.yml` : PostgreSQL 17 (`5432`) + pgAdmin 4 (`5050`).

## Démarrage en local

### 1. Base de données PostgreSQL
```powershell
docker compose up -d
```

### 2. Backend Spring Boot (port 8080)
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```
Swagger UI : `http://localhost:8080/swagger-ui.html`

### 3. Frontend Angular (port 4200)
```powershell
cd frontend
npm install
ng serve
```
Application : `http://localhost:4200`

## Comptes de démonstration (dev)

Mot de passe commun : `Agora2026!`

| Rôle | Identifiant |
|---|---|
| Super Admin | `superadmin@agora.local` |
| Client (ACME) | `client@acme.fr` |
| Client (Nova Logistique) | `client@novalog.fr` |
| Cadrant 1 | `cadrant1@agora.local` |
| Cadrant 2 | `cadrant2@agora.local` |
| Technicien 1 | `tech1@agora.local` |
| Technicien 2 | `tech2@agora.local` |
| Coordinatrice | `coordinatrice@agora.local` |
| Directeur | `directeur@agora.local` |
