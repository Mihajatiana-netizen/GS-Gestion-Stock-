package com.gestionstock.repository;

import com.gestionstock.config.Database;
import com.gestionstock.dto.DashboardStats;
import com.gestionstock.exception.BusinessException;
import com.gestionstock.model.*;
import java.sql.*;
import java.util.*;

public class StockRepository {
    public List<Categorie> categories() throws SQLException {
        String sql="SELECT c.id_categorie,c.nom,c.description,COUNT(p.id_produit) AS nombre_produits FROM dbo.Categorie c LEFT JOIN dbo.Produit p ON p.id_categorie=c.id_categorie GROUP BY c.id_categorie,c.nom,c.description ORDER BY c.nom";
        try (var c=Database.connection(); var s=c.prepareStatement(sql); var r=s.executeQuery()) {
            var rows=new ArrayList<Categorie>(); while(r.next()) rows.add(new Categorie(r.getInt(1),r.getString(2),r.getString(3),r.getLong(4))); return rows;
        }
    }
    public void deleteCategorie(int id) throws SQLException {
        try (var c=Database.connection(); var s=c.prepareStatement("DELETE FROM dbo.Categorie WHERE id_categorie=? AND NOT EXISTS (SELECT 1 FROM dbo.Produit WHERE id_categorie=?)")) {
            s.setInt(1,id); s.setInt(2,id);
            if(s.executeUpdate()!=1) throw new BusinessException("La catégorie est utilisée par un produit ou n'existe plus.");
        }
    }
    public List<Produit> produits(String search, int offset, int limit, boolean archived) throws SQLException {
        String sql="SELECT p.id_produit,p.nom,p.description,p.prix_unitaire,p.quantite_stock,p.seuil_minimum,p.id_categorie,c.nom,p.actif FROM dbo.Produit p JOIN dbo.Categorie c ON c.id_categorie=p.id_categorie WHERE (?=1 OR p.actif=1) AND p.nom LIKE ? ORDER BY p.nom OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
        try(var c=Database.connection();var s=c.prepareStatement(sql)){s.setBoolean(1,archived);s.setString(2,"%"+(search==null?"":search)+"%");s.setInt(3,offset);s.setInt(4,limit);try(var r=s.executeQuery()){var out=new ArrayList<Produit>();while(r.next())out.add(new Produit(r.getInt(1),r.getString(2),r.getString(3),r.getBigDecimal(4),r.getInt(5),r.getInt(6),r.getInt(7),r.getString(8),r.getBoolean(9)));return out;}}
    }
    public void saveCategorie(Integer id,String nom,String description) throws SQLException {
        String sql=id==null?"INSERT INTO dbo.Categorie(nom,description) VALUES(?,?)":"UPDATE dbo.Categorie SET nom=?,description=? WHERE id_categorie=?";
        try(var c=Database.connection();var s=c.prepareStatement(sql)){s.setString(1,nom.trim());s.setString(2,description);if(id!=null)s.setInt(3,id);s.executeUpdate();}
    }
    public void saveProduit(Integer id,String nom,String description,java.math.BigDecimal prix,int seuil,int categorieId) throws SQLException {
        String sql=id==null?"INSERT INTO dbo.Produit(nom,description,prix_unitaire,seuil_minimum,id_categorie) VALUES(?,?,?,?,?)":"UPDATE dbo.Produit SET nom=?,description=?,prix_unitaire=?,seuil_minimum=?,id_categorie=? WHERE id_produit=?";
        try(var c=Database.connection();var s=c.prepareStatement(sql)){s.setString(1,nom.trim());s.setString(2,description);s.setBigDecimal(3,prix);s.setInt(4,seuil);s.setInt(5,categorieId);if(id!=null)s.setInt(6,id);s.executeUpdate();}
    }
    public void archive(int id) throws SQLException { try(var c=Database.connection();var s=c.prepareStatement("UPDATE dbo.Produit SET actif=0 WHERE id_produit=?")){s.setInt(1,id);s.executeUpdate();} }
    public void mouvement(int produitId,String type,int quantite,String observation) throws SQLException {
        if(quantite<1||!(type.equals("ENTREE")||type.equals("SORTIE"))) throw new BusinessException("Type ou quantité de mouvement invalide.");
        try(var c=Database.connection()) { c.setAutoCommit(false); try {
            String update=type.equals("ENTREE")?"UPDATE dbo.Produit SET quantite_stock=quantite_stock+? WHERE id_produit=? AND actif=1 AND quantite_stock<=2147483647-?":"UPDATE dbo.Produit SET quantite_stock=quantite_stock-? WHERE id_produit=? AND actif=1 AND quantite_stock>=?";
            try(var s=c.prepareStatement(update)){s.setInt(1,quantite);s.setInt(2,produitId);s.setInt(3,quantite);if(s.executeUpdate()!=1)throw new BusinessException("Produit indisponible ou stock insuffisant.");}
            try(var s=c.prepareStatement("INSERT INTO dbo.Mouvement(id_produit,type_mouvement,quantite,observation) VALUES(?,?,?,?)")){s.setInt(1,produitId);s.setString(2,type);s.setInt(3,quantite);s.setString(4,observation);s.executeUpdate();}
            c.commit();
        } catch(Exception e){try{c.rollback();}catch(SQLException rollback){e.addSuppressed(rollback);}if(e instanceof SQLException se)throw se;if(e instanceof RuntimeException re)throw re;throw new SQLException(e);} finally{c.setAutoCommit(true);} }
    }
    public DashboardStats stats() throws SQLException {
        String sql="SELECT COUNT_BIG(*) produits,COALESCE(SUM(CONVERT(BIGINT,quantite_stock)),0) quantite,COALESCE(SUM(prix_unitaire*quantite_stock),0) valeur,COALESCE(SUM(CASE WHEN quantite_stock<seuil_minimum THEN 1 ELSE 0 END),0) alertes FROM dbo.Produit WHERE actif=1";
        try(var c=Database.connection();var s=c.prepareStatement(sql);var r=s.executeQuery()){r.next();return new DashboardStats(r.getLong(1),r.getLong(2),r.getBigDecimal(3),r.getLong(4));}
    }
    public List<Mouvement> mouvements(Integer produitId,String type,java.time.LocalDate du,java.time.LocalDate au,int offset,int limit) throws SQLException {
        String sql="SELECT m.id_mouvement,m.id_produit,p.nom,m.type_mouvement,m.quantite,m.date_mouvement,m.observation FROM dbo.Mouvement m JOIN dbo.Produit p ON p.id_produit=m.id_produit WHERE (? IS NULL OR m.id_produit=?) AND (? IS NULL OR m.type_mouvement=?) AND (? IS NULL OR m.date_mouvement>=?) AND (? IS NULL OR m.date_mouvement<?) ORDER BY m.date_mouvement DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
        try(var c=Database.connection();var s=c.prepareStatement(sql)){
            if(produitId==null){s.setNull(1,Types.INTEGER);s.setNull(2,Types.INTEGER);}else{s.setInt(1,produitId);s.setInt(2,produitId);}
            if(type==null){s.setNull(3,Types.VARCHAR);s.setNull(4,Types.VARCHAR);}else{s.setString(3,type);s.setString(4,type);}
            Timestamp start=du==null?null:Timestamp.valueOf(du.atStartOfDay());
            Timestamp end=au==null?null:Timestamp.valueOf(au.plusDays(1).atStartOfDay());
            if(start==null){s.setNull(5,Types.TIMESTAMP);s.setNull(6,Types.TIMESTAMP);}else{s.setTimestamp(5,start);s.setTimestamp(6,start);}
            if(end==null){s.setNull(7,Types.TIMESTAMP);s.setNull(8,Types.TIMESTAMP);}else{s.setTimestamp(7,end);s.setTimestamp(8,end);}
            s.setInt(9,offset);s.setInt(10,limit);
            try(var r=s.executeQuery()){var out=new ArrayList<Mouvement>();while(r.next())out.add(new Mouvement(r.getLong(1),r.getInt(2),r.getString(3),r.getString(4),r.getInt(5),r.getTimestamp(6).toLocalDateTime(),r.getString(7)));return out;}
        }
    }
    public List<Produit> alertes() throws SQLException { return produitsAlertes(); }
    private List<Produit> produitsAlertes() throws SQLException {
        String sql="SELECT p.id_produit,p.nom,p.description,p.prix_unitaire,p.quantite_stock,p.seuil_minimum,p.id_categorie,c.nom,p.actif FROM dbo.Produit p JOIN dbo.Categorie c ON c.id_categorie=p.id_categorie WHERE p.actif=1 AND p.quantite_stock<p.seuil_minimum ORDER BY p.quantite_stock,p.nom";
        try(var c=Database.connection();var s=c.prepareStatement(sql);var r=s.executeQuery()){var out=new ArrayList<Produit>();while(r.next())out.add(new Produit(r.getInt(1),r.getString(2),r.getString(3),r.getBigDecimal(4),r.getInt(5),r.getInt(6),r.getInt(7),r.getString(8),r.getBoolean(9)));return out;}
    }
}
