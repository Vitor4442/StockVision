package stockvision.inventory.movement;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import stockvision.inventory.event.StockEventPublisher;
import stockvision.inventory.location.LocationRepository;
import stockvision.inventory.movement.dto.StockMovementRequestDTO;
import stockvision.inventory.product.ProductRepository;
import stockvision.inventory.shared.exception.InsufficientStockException;
import stockvision.inventory.stock.Stock;
import stockvision.inventory.stock.StockMapper;
import stockvision.inventory.stock.StockRepository;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Sobe o contexto com @EnableRetry porque o proxy de retry pode trocar o tipo da exceção.
@SpringJUnitConfig(StockMovementServiceTest.Config.class)
class StockMovementServiceTest {

    @EnableRetry
    @Import(StockMovementService.class)
    static class Config {
    }

    @Autowired
    private StockMovementService service;

    @MockBean
    private StockMovementMapper mapper;
    @MockBean
    private StockMovementRepository stockMovementRepository;
    @MockBean
    private ProductRepository productRepository;
    @MockBean
    private LocationRepository locationRepository;
    @MockBean
    private StockRepository stockRepository;
    @MockBean
    private StockEventPublisher stockEventPublisher;
    @MockBean
    private StockMapper stockMapper;

    @Test
    void devePropagarEstoqueInsuficienteSemEmbrulharAExcecao() {
        when(locationRepository.existsById(1L)).thenReturn(true);
        when(productRepository.existsById(1L)).thenReturn(true);
        when(stockRepository.findByProductIdAndLocationId(1L, 1L))
                .thenReturn(Optional.of(Stock.builder().quantity(new BigDecimal("5")).build()));

        assertThrows(InsufficientStockException.class,
                () -> service.RemoveQuantity(new StockMovementRequestDTO(1L, 1L, new BigDecimal("6"), null)));

        verify(stockMovementRepository, never()).save(any());
    }
}
