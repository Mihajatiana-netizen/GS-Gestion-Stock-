# GestionStock

Application desktop de gestion de stock en Java 25, JavaFX/FXML et SQL Server 2022.

## Prérequis

- JDK 25 et Maven 3.9+
- Docker avec le plugin Compose

## Démarrage de SQL Server

Copiez `.env.example` vers `.env`, remplacez les mots de passe, puis chargez le fichier dans le terminal :

```sh
cp .env.example .env
# Modifiez .env avec des mots de passe personnels, puis :
set -a
source .env
set +a
docker compose up -d
docker compose ps
```

Le port `MSSQL_PORT` (1440 par défaut) est publié sur l'ordinateur et redirigé vers le port 1433 du conteneur. Exécutez les scripts SQL dans cet ordre depuis la racine du projet :

```sh
docker compose exec -T sqlserver /opt/mssql-tools18/bin/sqlcmd -S 127.0.0.1,1433 -U sa -P "$MSSQL_SA_PASSWORD" -C < database/01_create_database.sql
docker compose exec -T sqlserver /opt/mssql-tools18/bin/sqlcmd -S 127.0.0.1,1433 -U sa -P "$MSSQL_SA_PASSWORD" -C < database/02_create_tables.sql
docker compose exec -T sqlserver /opt/mssql-tools18/bin/sqlcmd -S 127.0.0.1,1433 -U sa -P "$MSSQL_SA_PASSWORD" -C < database/03_create_indexes.sql
docker compose exec -T sqlserver /opt/mssql-tools18/bin/sqlcmd -S 127.0.0.1,1433 -U sa -P "$MSSQL_SA_PASSWORD" -C -v "APP_DB_USER=$APP_DB_USER" "APP_DB_PASSWORD=$APP_DB_PASSWORD" < database/04_create_application_user.sql
```

Le compte de l'application est dédié et séparé du compte `sa`.

## Lancer

```sh
mvn javafx:run
```

L'application lit automatiquement `.env` depuis le répertoire du projet (ou ses répertoires parents). Les variables réellement définies dans l'environnement du processus ont priorité. Les paramètres `DB_HOST`, `MSSQL_PORT`, `DB_NAME`, `APP_DB_USER`, `APP_DB_PASSWORD` et `DB_POOL_SIZE` sont lus directement depuis ce fichier. La base se configure explicitement; aucun jeu de données fictif n'est créé.

## Sauvegarde et restauration

Une sauvegarde SQL Server peut être réalisée avec `BACKUP DATABASE GestionStock TO DISK = '/var/opt/mssql/backup/GestionStock.bak' WITH INIT;`. Pour restaurer, utilisez `RESTORE DATABASE GestionStock FROM DISK = '/var/opt/mssql/backup/GestionStock.bak' WITH REPLACE;`. Montez un volume dédié au dossier de sauvegarde avant d'utiliser ces commandes afin de conserver le fichier hors du conteneur.

## Fonctionnalités

L'application utilise une fenêtre unique avec navigation latérale. Les formulaires de création, modification, mouvement, archivage et suppression s'affichent directement dans la zone centrale de la fenêtre; aucun formulaire métier ne s'ouvre dans une fenêtre séparée. Elle permet de créer, modifier et supprimer les catégories non utilisées, créer/modifier/rechercher/paginer/archiver les produits, enregistrer les entrées et sorties de stock avec historique transactionnel, filtrer l'historique par produit/type/période, consulter les alertes et afficher les indicateurs et mouvements récents du tableau de bord. Les alertes du tableau de bord sont actualisées périodiquement.
