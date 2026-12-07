package com.hardwarestore.pos.inventory.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;

import com.hardwarestore.pos.inventory.dto.CategoryForm;
import com.hardwarestore.pos.inventory.entity.Category;
import com.hardwarestore.pos.inventory.service.CategoryService;

@Controller
public class CategoryController {

    private static final String LIST = "redirect:/admin/categories";

    private final CategoryService service;

    public CategoryController(CategoryService service) {
        this.service = service;
    }

    @GetMapping("/admin/categories")
    public String list(Model model) {
        var list = service.list();
        var counts = service.productCounts();
        long organized = counts.values().stream().mapToLong(Long::longValue).sum();
        String main = list.stream()
                .max(java.util.Comparator.comparingLong(c -> counts.getOrDefault(c.getId(), 0L)))
                .filter(c -> counts.getOrDefault(c.getId(), 0L) > 0)
                .map(Category::getName).orElse("—");
        model.addAttribute("categories", list);
        model.addAttribute("counts", counts);
        model.addAttribute("organized", organized);
        model.addAttribute("mainCategory", main);
        return "categories/list";
    }

    @GetMapping("/admin/categories/new")
    public String newForm(Model model) {
        model.addAttribute("form", new CategoryForm());
        model.addAttribute("title", "Nueva categoría");
        model.addAttribute("action", "/admin/categories");
        return "categories/form";
    }

    @PostMapping("/admin/categories")
    public String create(@Valid @ModelAttribute("form") CategoryForm form, BindingResult result,
                         Model model, RedirectAttributes flash) {
        if (!result.hasErrors()) {
            try {
                service.create(form);
                flash.addFlashAttribute("message", "Categoría creada.");
                return LIST;
            } catch (IllegalArgumentException ex) {
                result.rejectValue("name", "duplicate", ex.getMessage());
            }
        }
        model.addAttribute("title", "Nueva categoría");
        model.addAttribute("action", "/admin/categories");
        return "categories/form";
    }

    @GetMapping("/admin/categories/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Category c = service.get(id);
        CategoryForm form = new CategoryForm();
        form.setName(c.getName());
        form.setDescription(c.getDescription());
        model.addAttribute("form", form);
        model.addAttribute("title", "Editar categoría");
        model.addAttribute("action", "/admin/categories/" + id);
        return "categories/form";
    }

    @PostMapping("/admin/categories/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") CategoryForm form,
                         BindingResult result, Model model, RedirectAttributes flash) {
        if (!result.hasErrors()) {
            try {
                service.update(id, form);
                flash.addFlashAttribute("message", "Categoría actualizada.");
                return LIST;
            } catch (IllegalArgumentException ex) {
                result.rejectValue("name", "duplicate", ex.getMessage());
            }
        }
        model.addAttribute("title", "Editar categoría");
        model.addAttribute("action", "/admin/categories/" + id);
        return "categories/form";
    }

    @PostMapping("/admin/categories/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes flash) {
        try {
            service.delete(id);
            flash.addFlashAttribute("message", "Categoría eliminada.");
        } catch (IllegalStateException | IllegalArgumentException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return LIST;
    }
}
