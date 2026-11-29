package com.gestionstock.model;
import java.math.BigDecimal;
public record Produit(int id, String nom, String description, BigDecimal prix, int stock, int seuil, int categorieId, String categorie, boolean actif) {
    @Override public String toString() { return nom + " (#" + id + ") — stock " + stock; }
}
