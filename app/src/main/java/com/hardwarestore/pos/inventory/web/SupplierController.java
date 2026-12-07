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

import com.hardwarestore.pos.inventory.dto.SupplierForm;
import com.hardwarestore.pos.inventory.entity.Supplier;
import com.hardwarestore.pos.inventory.service.SupplierService;

@Controller
public class SupplierController {

    private static final String LIST = "redirect:/admin/suppliers";

    private final SupplierService service;

    public SupplierController(SupplierService service) {
        this.service = service;
    }

    @GetMapping("/admin/suppliers")
    public String list(Model model) {
        model.addAttribute("suppliers", service.list());
        return "suppliers/list";
    }

    @GetMapping("/admin/suppliers/new")
    public String newForm(Model model) {
        model.addAttribute("form", new SupplierForm());
        return formView(model, "Nuevo proveedor", "/admin/suppliers");
    }

    @PostMapping("/admin/suppliers")
    public String create(@Valid @ModelAttribute("form") SupplierForm form, BindingResult result,
                         Model model, RedirectAttributes flash) {
        if (!result.hasErrors()) {
            try {
                service.create(form);
                flash.addFlashAttribute("message", "Proveedor creado.");
                return LIST;
            } catch (IllegalArgumentException ex) {
                result.rejectValue("name", "duplicate", ex.getMessage());
            }
        }
        return formView(model, "Nuevo proveedor", "/admin/suppliers");
    }

    @GetMapping("/admin/suppliers/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Supplier s = service.get(id);
        SupplierForm form = new SupplierForm();
        form.setName(s.getName());
        form.setPhone(s.getPhone());
        form.setEmail(s.getEmail());
        model.addAttribute("form", form);
        return formView(model, "Editar proveedor", "/admin/suppliers/" + id);
    }

    @PostMapping("/admin/suppliers/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") SupplierForm form,
                         BindingResult result, Model model, RedirectAttributes flash) {
        if (!result.hasErrors()) {
            try {
                service.update(id, form);
                flash.addFlashAttribute("message", "Proveedor actualizado.");
                return LIST;
            } catch (IllegalArgumentException ex) {
                result.rejectValue("name", "duplicate", ex.getMessage());
            }
        }
        return formView(model, "Editar proveedor", "/admin/suppliers/" + id);
    }

    @PostMapping("/admin/suppliers/{id}/toggle")
    public String toggle(@PathVariable Long id, RedirectAttributes flash) {
        try {
            service.toggleActive(id);
            flash.addFlashAttribute("message", "Proveedor actualizado.");
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return LIST;
    }

    private String formView(Model model, String title, String action) {
        model.addAttribute("title", title);
        model.addAttribute("action", action);
        return "suppliers/form";
    }
}
