USE GestionStock;
GO
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name='IX_Produit_Actif_Alerte') CREATE INDEX IX_Produit_Actif_Alerte ON dbo.Produit(actif, quantite_stock, seuil_minimum) INCLUDE(nom, id_categorie, prix_unitaire);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name='IX_Mouvement_Date_Produit') CREATE INDEX IX_Mouvement_Date_Produit ON dbo.Mouvement(date_mouvement DESC, id_produit) INCLUDE(type_mouvement, quantite, observation);
GO
