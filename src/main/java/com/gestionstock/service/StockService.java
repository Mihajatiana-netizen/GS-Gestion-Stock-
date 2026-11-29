package com.gestionstock.service;

import com.gestionstock.config.Async;
import com.gestionstock.dto.DashboardStats;
import com.gestionstock.model.*;
import com.gestionstock.repository.StockRepository;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StockService {
    private static final Logger LOG = LoggerFactory.getLogger(StockService.class);
    private final StockRepository repository;
    public StockService() { this(new StockRepository()); }
    public StockService(StockRepository repository) { this.repository=repository; }
    private <T> T call(SqlSupplier<T> operation) { try{return operation.get();}catch(SQLException e){LOG.error("Échec d'une opération SQL",e);throw new IllegalStateException("Base SQL indisponible: "+e.getMessage(),e);} }
    public CompletableFuture<List<Categorie>> categories(){return Async.supply(()->call(repository::categories));}
    public CompletableFuture<List<Produit>> produits(String filtre,int page,int taille){return Async.supply(()->call(()->repository.produits(filtre,page*taille,taille,false)));}
    public CompletableFuture<List<Produit>> tousProduits(){return Async.supply(()->call(()->repository.produits("",0,1000,true)));}
    public CompletableFuture<List<Produit>> alertes(){return Async.supply(()->call(repository::alertes));}
    public CompletableFuture<List<Mouvement>> mouvements(Integer produitId,String type,java.time.LocalDate du,java.time.LocalDate au,int page,int taille){return Async.supply(()->call(()->repository.mouvements(produitId,type,du,au,page*taille,taille)));}
    public CompletableFuture<DashboardStats> stats(){return Async.supply(()->call(repository::stats));}
    public CompletableFuture<Void> enregistrerMouvement(int id,String type,int quantite,String observation){return Async.supply(()->{if(id<1||quantite<1||!("ENTREE".equals(type)||"SORTIE".equals(type)))throw new IllegalArgumentException("Produit, type et quantité doivent être valides.");call(()->{repository.mouvement(id,type,quantite,observation);return null;});return null;});}
    public CompletableFuture<Void> enregistrerCategorie(Integer id,String nom,String description){return Async.supply(()->{if(nom==null||nom.isBlank()||nom.trim().length()>100)throw new IllegalArgumentException("Le nom de catégorie est obligatoire (100 caractères maximum).");call(()->{repository.saveCategorie(id,nom,description);return null;});return null;});}
    public CompletableFuture<Void> enregistrerProduit(Integer id,String nom,String description,BigDecimal prix,int seuil,int categorieId){return Async.supply(()->{if(nom==null||nom.isBlank()||nom.trim().length()>150||prix==null||prix.signum()<0||seuil<0||categorieId<1)throw new IllegalArgumentException("Vérifiez les champs du produit.");call(()->{repository.saveProduit(id,nom,description,prix,seuil,categorieId);return null;});return null;});}
    public CompletableFuture<Void> archiver(int id){return Async.supply(()->{call(()->{repository.archive(id);return null;});return null;});}
    public CompletableFuture<Void> supprimerCategorie(int id){return Async.supply(()->{call(()->{repository.deleteCategorie(id);return null;});return null;});}
    @FunctionalInterface private interface SqlSupplier<T>{T get()throws SQLException;}
}
