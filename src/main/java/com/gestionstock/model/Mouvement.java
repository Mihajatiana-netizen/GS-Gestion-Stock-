package com.gestionstock.model;
import java.time.LocalDateTime;
public record Mouvement(long id, int produitId, String produit, String type, int quantite, LocalDateTime date, String observation) {}
