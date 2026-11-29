package com.gestionstock.model;

public record Categorie(int id, String nom, String description, long nombreProduits) {
    public Categorie(int id, String nom, String description) { this(id, nom, description, 0); }
    @Override public String toString() { return nom; }
}
