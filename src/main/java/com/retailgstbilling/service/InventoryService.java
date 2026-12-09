package com.retailgstbilling.service;

import com.retailgstbilling.model.Product;
import com.retailgstbilling.model.StockBatch;
import com.retailgstbilling.repository.StockBatchRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import com.retailgstbilling.model.StockMovement;
import com.retailgstbilling.model.StockMovement.MovementType;
import com.retailgstbilling.repository.ProductRepository;
import com.retailgstbilling.repository.StockMovementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@Transactional
public class InventoryService {
    private final ProductRepository products;
    private final StockMovementRepository movements;
    private final TaxCalculator tax;
    private final StockBatchRepository batches;

    public InventoryService(ProductRepository products, StockMovementRepository movements, TaxCalculator tax, StockBatchRepository batches) {
        this.products = products;
        this.movements = movements;
        this.tax = tax;
        this.batches = batches;
    }

    public Product saveProduct(Long id, Product input) {
        if (input.getStockQty() < 0 || input.getReorderLevel() < 0 || input.getUnitPrice().signum() < 0
                || !tax.isSupportedRate(input.getGstRate())) {
            throw new BillingException("Check the product price, GST slab and stock quantities");
        }
        if (products.findBySku(input.getSku()).filter(p -> !p.getId().equals(id)).isPresent()) {
            throw new BillingException("SKU already exists");
        }
        if (id == null) {
            products.save(input);
            batches.save(new StockBatch(input, "OPENING", null, BigDecimal.ZERO, input.getStockQty(), Instant.now()));
            record(input, MovementType.OPENING, input.getStockQty(), input.getSku(), "Opening stock");
            return input;
        }
        Product product = lockProduct(id);
        product.updateCatalog(input.getSku(), input.getName(), input.getCategory(), input.getHsnCode(),
                input.getUnit(), input.getUnitPrice(), input.getGstRate(), input.getReorderLevel(), input.isActive());
        return product;
    }

    public void restock(long id, int quantity, String note) {
        receiveBatch(id, quantity, UUID.randomUUID().toString(), null, BigDecimal.ZERO, note);
    }

    public void receiveBatch(long id, int quantity, String batchNumber, LocalDate expiry,
                             BigDecimal cost, String note) {
        if (batchNumber == null || batchNumber.isBlank() || batchNumber.length() > 60 || cost == null
                || cost.signum() < 0 || cost.scale() > 2 || cost.precision() - cost.scale() > 10) {
            throw new BillingException("Check the batch number and purchase cost");
        }
        if (quantity <= 0) {
            throw new BillingException("Restock quantity must be positive");
        }
        Product product = lockProduct(id);
        if (batches.existsByProductIdAndBatchNumber(id, batchNumber)) {
            throw new BillingException("This batch number already exists for the product");
        }
        product.changeStock(quantity);
        batches.save(new StockBatch(product, batchNumber, expiry, cost, quantity, Instant.now()));
        record(product, MovementType.RESTOCK, quantity, product.getSku(), note);
    }

    Product lockProduct(long id) {
        return products.lockById(id).orElseThrow(() -> new BillingException("Product does not exist"));
    }

    void sell(Product product, int quantity, String invoiceNumber) {
        product.changeStock(-quantity);
        record(product, MovementType.SALE, -quantity, invoiceNumber, null);
    }

    void returnStock(Product product, int quantity, String reference) {
        product.changeStock(quantity);
        record(product, MovementType.RETURN, quantity, reference, null);
    }

    private void record(Product product, MovementType type, int delta, String reference, String note) {
        movements.save(new StockMovement(product, type, delta, reference, note, Instant.now()));
    }
}
