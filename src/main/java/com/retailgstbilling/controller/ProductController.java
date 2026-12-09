package com.retailgstbilling.controller;

import com.retailgstbilling.model.Product;
import com.retailgstbilling.repository.ProductRepository;
import com.retailgstbilling.repository.StockMovementRepository;
import com.retailgstbilling.service.BillingException;
import com.retailgstbilling.service.InventoryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import com.retailgstbilling.repository.StockBatchRepository;

@Controller
@RequestMapping("/products")
public class ProductController {
    private final ProductRepository products;
    private final StockMovementRepository movements;
    private final InventoryService inventory;
    private final StockBatchRepository batches;

    public ProductController(ProductRepository products, StockMovementRepository movements, InventoryService inventory,
                             StockBatchRepository batches) {
        this.products = products;
        this.movements = movements;
        this.inventory = inventory;
        this.batches = batches;
    }

    public record ProductForm(Long id, @NotBlank @Size(max=60) String sku, @NotBlank @Size(max=255) String name,
            @NotBlank @Size(max=100) String category, @NotNull @Pattern(regexp="[0-9]{4,8}") String hsnCode,
            @NotBlank @Size(max=20) String unit, @NotNull @PositiveOrZero @Digits(integer=10,fraction=2) BigDecimal unitPrice,
            @NotNull BigDecimal gstRate, @Min(0) int stockQty, @Min(0) int reorderLevel, boolean active) {}

    @GetMapping
    String list(@RequestParam(required=false) Long edit, Model model) {
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("warningDate", LocalDate.now().plusDays(30));
        model.addAttribute("batches", edit == null ? java.util.List.of() : batches.findByProductIdOrderByCreatedAtAscIdAsc(edit));
        model.addAttribute("products", products.findAll(Sort.by("name")));
        model.addAttribute("editing", edit == null ? null : products.findById(edit).orElse(null));
        model.addAttribute("movements", movements.findTop50ByOrderByIdDesc());
        return "products";
    }

    @PostMapping
    String save(@Valid @ModelAttribute ProductForm form, BindingResult errors, RedirectAttributes flash, Model model) {
        try {
            if (errors.hasErrors()) {
                throw new BillingException("Check product fields, including HSN and price");
            }
            inventory.saveProduct(form.id(), new Product(form.sku().trim(), form.name().trim(), form.category(),
                    form.hsnCode(), form.unit(), form.unitPrice(), form.gstRate(), form.stockQty(),
                    form.reorderLevel(), form.active()));
        } catch (BillingException ex) {
            model.addAttribute("error", ex.getMessage());
            list(null, model);
            model.addAttribute("editing", form);
            return "products";
        }
        flash.addFlashAttribute("message", "Product saved");
        return "redirect:/products";
    }

    @PostMapping("/{id}/restock")
    String restock(@PathVariable long id, @RequestParam int quantity, @RequestParam String note,
                   @RequestParam(required=false) String batchNumber, @RequestParam(required=false) LocalDate expiry,
                   @RequestParam(defaultValue="0") BigDecimal purchaseCost, RedirectAttributes flash) {
        try {
            if (note.length() > 500) throw new BillingException("Use a shorter stock note");
            if (batchNumber == null) inventory.restock(id, quantity, note);
            else inventory.receiveBatch(id, quantity, batchNumber.trim(), expiry, purchaseCost, note);
            flash.addFlashAttribute("message", "Stock received");
        } catch (BillingException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/products";
    }
}
