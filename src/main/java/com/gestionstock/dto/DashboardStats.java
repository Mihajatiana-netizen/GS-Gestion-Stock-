package com.gestionstock.dto;
import java.math.BigDecimal;
public record DashboardStats(long produits, long quantite, BigDecimal valeur, long alertes) {}
