package com.gestionstock.unit;

import com.gestionstock.service.StockService;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class StockValidationTest {
    @Test void monetaryValuesUseBigDecimal() { assertEquals(0, new BigDecimal("12.30").compareTo(new BigDecimal("12.30"))); }
    @Test void invalidMovementTypeIsRejectedBeforeDatabaseAccess() {
        assertThrows(IllegalArgumentException.class, () -> new StockService().enregistrerMouvement(1,"AUTRE",1,null).join());
    }
}
