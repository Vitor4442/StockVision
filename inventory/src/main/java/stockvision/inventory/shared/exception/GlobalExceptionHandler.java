package stockvision.inventory.shared.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String SKU_CONSTRAINT = "uk_product_sku";
    private static final Set<String> CONFLICT_SQL_STATES = Set.of(
            "23505", // valor único duplicado
            "23503"  // registro em uso por outra tabela
    );

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleResourceNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", HttpStatus.NOT_FOUND.value());
        body.put("error", "Recurso não encontrado");
        body.put("message", ex.getMessage());
        body.put("path", request.getRequestURI());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(DuplicateSkuException.class)
    public ResponseEntity<Map<String, Object>> handleDuplicateSku(DuplicateSkuException ex, HttpServletRequest request) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", HttpStatus.CONFLICT.value()); // HTTP 409 Conflict
        body.put("error", "Conflito de SKU");
        body.put("message", ex.getMessage());
        body.put("path", request.getRequestURI());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler({DuplicateStockProductAndLocation.class})
    public ResponseEntity<Map<String, Object>> handleDuplicateProductAndLocation(DuplicateStockProductAndLocation ex, HttpServletRequest request) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", HttpStatus.CONFLICT.value()); // HTTP 409 Conflict
        body.put("error", "Produtos e local já cadastrado");
        body.put("message", ex.getMessage());
        body.put("path", request.getRequestURI());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler({NotFoundTrackingCode.class})
    public ResponseEntity<Map<String, Object>> handleDuplicateProductAndLocation(NotFoundTrackingCode ex, HttpServletRequest request) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", HttpStatus.CONFLICT.value()); // HTTP 409 Conflict
        body.put("error", "Produto sem codigo por favor gere");
        body.put("message", ex.getMessage());
        body.put("path", request.getRequestURI());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler({InsufficientStockException.class})
    public ResponseEntity<Map<String, Object>> insufficientStock(InsufficientStockException ex, HttpServletRequest request) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", HttpStatus.CONFLICT.value()); // HTTP 409 Conflict
        body.put("error", "A quantidade solicitada para movimentação é superior ao estoque disponível.");
        body.put("message", ex.getMessage());
        body.put("path", request.getRequestURI());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    // Última barreira: o banco recusou a gravação, por exemplo com dois cadastros simultâneos do mesmo SKU.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleDataIntegrityViolation(DataIntegrityViolationException ex, HttpServletRequest request) {
        // Outras violações, como campo obrigatório nulo, são falhas nossas e devem continuar como erro 500.
        if (!(ex.getCause() instanceof ConstraintViolationException violation)
                || !CONFLICT_SQL_STATES.contains(violation.getSQLState())) {
            throw ex;
        }

        boolean duplicateSku = SKU_CONSTRAINT.equalsIgnoreCase(violation.getConstraintName());

        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", HttpStatus.CONFLICT.value()); // HTTP 409 Conflict
        body.put("error", duplicateSku ? "Conflito de SKU" : "Conflito de dados");
        body.put("message", duplicateSku
                ? "O SKU informado já pertence a outro produto"
                : "A operação conflita com dados já existentes");
        body.put("path", request.getRequestURI());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }
}
