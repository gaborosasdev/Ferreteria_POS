package com.hardwarestore.pos.inventory.web;

import java.security.Principal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;

import com.hardwarestore.pos.inventory.dto.StockForm;
import com.hardwarestore.pos.inventory.service.ProductService;
import com.hardwarestore.pos.inventory.service.StockService;

@Controller
public class StockController {

    private final ProductService products;
    private final StockService stock;

    public StockController(ProductService products, StockService stock) {
        this.products = products;
        this.stock = stock;
    }

    @GetMapping("/pos/stock")
    public String list(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("products", products.list(q));
        model.addAttribute("q", q == null ? "" : q);
        return "stock/list";
    }

    @GetMapping("/pos/stock/{productId}")
    public String detail(@PathVariable Long productId, Model model) {
        model.addAttribute("form", new StockForm());
        return detailView(productId, model);
    }

    @PostMapping("/pos/stock/{productId}")
    public String adjust(@PathVariable Long productId, @Valid @ModelAttribute("form") StockForm form,
                         BindingResult result, Principal principal, Model model, RedirectAttributes flash) {
        if (!result.hasErrors()) {
            try {
                var newStock = stock.adjust(principal.getName(), productId, form);
                flash.addFlashAttribute("message",
                        "Movimiento registrado. Existencia actual: " + newStock.stripTrailingZeros().toPlainString());
                return "redirect:/pos/stock/" + productId;
            } catch (IllegalArgumentException ex) {
                result.reject("stock", ex.getMessage());
            }
        }
        return detailView(productId, model);
    }

    private String detailView(Long productId, Model model) {
        model.addAttribute("product", products.get(productId));
        model.addAttribute("movements", stock.lastMovements(productId, 30));
        return "stock/detail";
    }
}
