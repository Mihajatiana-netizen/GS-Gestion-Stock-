USE GestionStock;
GO
IF OBJECT_ID('dbo.Mouvement','U') IS NULL
CREATE TABLE dbo.Mouvement (
 id_mouvement BIGINT IDENTITY PRIMARY KEY,
 id_produit INT NOT NULL,
 type_mouvement VARCHAR(10) NOT NULL CHECK (type_mouvement IN ('ENTREE','SORTIE')),
 quantite INT NOT NULL CHECK (quantite > 0),
 date_mouvement DATETIME2 NOT NULL CONSTRAINT DF_Mouvement_Date DEFAULT SYSDATETIME(),
 observation NVARCHAR(255) NULL
);
IF OBJECT_ID('dbo.Produit','U') IS NULL
CREATE TABLE dbo.Produit (
 id_produit INT IDENTITY PRIMARY KEY,
 nom NVARCHAR(150) NOT NULL,
 description NVARCHAR(255) NULL,
 prix_unitaire DECIMAL(12,2) NOT NULL CHECK (prix_unitaire >= 0),
 quantite_stock INT NOT NULL CONSTRAINT DF_Produit_Stock DEFAULT 0 CHECK (quantite_stock >= 0),
 seuil_minimum INT NOT NULL CONSTRAINT DF_Produit_Seuil DEFAULT 5 CHECK (seuil_minimum >= 0),
 id_categorie INT NOT NULL,
 actif BIT NOT NULL CONSTRAINT DF_Produit_Actif DEFAULT 1
);
IF OBJECT_ID('dbo.Categorie','U') IS NULL
CREATE TABLE dbo.Categorie (
 id_categorie INT IDENTITY PRIMARY KEY,
 nom NVARCHAR(100) NOT NULL UNIQUE,
 description NVARCHAR(255) NULL
);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name='FK_Produit_Categorie') ALTER TABLE dbo.Produit ADD CONSTRAINT FK_Produit_Categorie FOREIGN KEY (id_categorie) REFERENCES dbo.Categorie(id_categorie);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name='FK_Mouvement_Produit') ALTER TABLE dbo.Mouvement ADD CONSTRAINT FK_Mouvement_Produit FOREIGN KEY (id_produit) REFERENCES dbo.Produit(id_produit);
GO
