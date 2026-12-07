package com.hardwarestore.pos.inventory.web;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

import com.hardwarestore.pos.inventory.dto.ProductForm;
import com.hardwarestore.pos.inventory.dto.StockCounts;
import com.hardwarestore.pos.inventory.entity.Product;
import com.hardwarestore.pos.inventory.service.CategoryService;
import com.hardwarestore.pos.inventory.service.ProductService;
import com.hardwarestore.pos.inventory.service.SupplierService;

@Controller
public class ProductController {

    private static final String LIST = "redirect:/admin/products";

    private final ProductService products;
    private final CategoryService categories;
    private final SupplierService suppliers;

    public ProductController(ProductService products, CategoryService categories, SupplierService suppliers) {
        this.products = products;
        this.categories = categories;
        this.suppliers = suppliers;
    }

    @GetMapping("/admin/products")
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) Long categoryId,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false, defaultValue = "all") String view,
                       Model model) {
        List<Product> base = products.list(q).stream()
                .filter(p -> categoryId == null || p.getCategory().getId().equals(categoryId))
                .filter(p -> !"active".equals(status) || p.isActive())
                .filter(p -> !"inactive".equals(status) || !p.isActive())
                .toList();

        model.addAttribute("products", StockCounts.filter(base, view));
        model.addAttribute("counts", StockCounts.of(base));
        model.addAttribute("categories", categories.list());
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("status", status == null ? "" : status);
        model.addAttribute("view", view);
        return "products/list";
    }

    @GetMapping("/admin/products/new")
    public String newForm(Model model) {
        model.addAttribute("form", new ProductForm());
        return formView(model, "Nuevo producto", "/admin/products");
    }

    @PostMapping("/admin/products")
    public String create(@Valid @ModelAttribute("form") ProductForm form, BindingResult result,
                         Model model, RedirectAttributes flash) {
        if (!result.hasErrors()) {
            try {
                products.create(form);
                flash.addFlashAttribute("message", "Producto creado. Registra su existencia en Inventario.");
                return LIST;
            } catch (IllegalArgumentException ex) {
                result.reject("save", ex.getMessage());
            }
        }
        return formView(model, "Nuevo producto", "/admin/products");
    }

    @GetMapping("/admin/products/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Product p = products.get(id);
        ProductForm form = new ProductForm();
        form.setSku(p.getSku());
        form.setName(p.getName());
        form.setDescription(p.getDescription());
        form.setPrice(p.getPrice());
        form.setCost(p.getCost());
        form.setMinStock(p.getMinStock());
        form.setUnit(p.getUnit());
        form.setCategoryId(p.getCategory().getId());
        form.setSupplierId(p.getSupplier() == null ? null : p.getSupplier().getId());
        model.addAttribute("form", form);
        return formView(model, "Editar producto", "/admin/products/" + id);
    }

    @PostMapping("/admin/products/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") ProductForm form,
                         BindingResult result, Model model, RedirectAttributes flash) {
        if (!result.hasErrors()) {
            try {
                products.update(id, form);
                flash.addFlashAttribute("message", "Producto actualizado.");
                return LIST;
            } catch (IllegalArgumentException ex) {
                result.reject("save", ex.getMessage());
            }
        }
        return formView(model, "Editar producto", "/admin/products/" + id);
    }

    @PostMapping("/admin/products/{id}/toggle")
    public String toggle(@PathVariable Long id, RedirectAttributes flash) {
        try {
            products.toggleActive(id);
            flash.addFlashAttribute("message", "Producto actualizado.");
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return LIST;
    }

    private String formView(Model model, String title, String action) {
        model.addAttribute("title", title);
        model.addAttribute("action", action);
        model.addAttribute("categories", categories.list());
        model.addAttribute("suppliers", suppliers.list());
        model.addAttribute("units", units());
        return "products/form";
    }

    private Map<String, String> units() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("piece", "Pieza");
        m.put("meter", "Metro");
        m.put("kg", "Kilogramo");
        m.put("liter", "Litro");
        return m;
    }
}
