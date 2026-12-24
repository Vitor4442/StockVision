package stockvision.inventory.stock;

import org.junit.jupiter.api.Test;
import stockvision.inventory.shared.exception.InsufficientStockException;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StockTest {

    @Test
    void deveBloquearSaidaMaiorQueOSaldoSemAlterarAQuantidade() {
        Stock stock = Stock.builder().quantity(new BigDecimal("5")).build();

        assertThrows(InsufficientStockException.class, () -> stock.removeStock(new BigDecimal("6")));

        assertEquals(new BigDecimal("5"), stock.getQuantity());
    }

    @Test
    void devePermitirSaidaDeTodoOSaldo() {
        Stock stock = Stock.builder().quantity(new BigDecimal("5")).build();

        stock.removeStock(new BigDecimal("5"));

        assertEquals(0, stock.getQuantity().signum());
    }

    @Test
    void deveIniciarComQuantidadeMinimaZero() {
        assertEquals(BigDecimal.ZERO, Stock.builder().build().getMinimumQuantity());
        assertEquals(BigDecimal.ZERO, new Stock().getMinimumQuantity());
    }
}
