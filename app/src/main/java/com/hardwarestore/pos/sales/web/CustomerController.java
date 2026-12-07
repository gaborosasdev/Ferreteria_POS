package com.hardwarestore.pos.sales.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.hardwarestore.pos.chat.entity.Customer;
import com.hardwarestore.pos.sales.dto.CustomerForm;
import com.hardwarestore.pos.sales.dto.CustomerRow;
import com.hardwarestore.pos.sales.service.SaleService;
import com.hardwarestore.pos.sales.service.CustomerService;

import jakarta.validation.Valid;

@Controller
public class CustomerController {

    private static final String LIST = "redirect:/pos/customers";

    private final CustomerService service;
    private final SaleService sales;

    public CustomerController(CustomerService service, SaleService sales) {
        this.service = service;
        this.sales = sales;
    }

    @GetMapping("/pos/customers")
    public String list(@RequestParam(required = false) Long selected, Model model) {
        var rows = service.listWithStats();
        CustomerRow current = rows.stream().filter(r -> r.id().equals(selected)).findFirst().orElse(null);

        model.addAttribute("customers", rows);
        model.addAttribute("recurring", rows.stream().filter(r -> r.purchases() >= 2).count());
        model.addAttribute("newThisMonth", service.newThisMonth());
        model.addAttribute("selected", current);
        model.addAttribute("history", current == null ? java.util.List.of() : sales.recentByCustomer(current.id(), 5));
        model.addAttribute("payments", SaleService.PAYMENT_LABELS);
        return "customers/list";
    }

    @GetMapping("/pos/customers/new")
    public String newForm(Model model) {
        model.addAttribute("form", new CustomerForm());
        return formView(model, "Nuevo cliente", "/pos/customers");
    }

    @PostMapping("/pos/customers")
    public String create(@Valid @ModelAttribute("form") CustomerForm form, BindingResult result,
                         Model model, RedirectAttributes flash) {
        if (result.hasErrors()) {
            return formView(model, "Nuevo cliente", "/pos/customers");
        }
        service.create(form);
        flash.addFlashAttribute("message", "Cliente creado.");
        return LIST;
    }

    @GetMapping("/pos/customers/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Customer c = service.get(id);
        CustomerForm form = new CustomerForm();
        form.setName(c.getName());
        form.setPhone(c.getPhone());
        form.setEmail(c.getEmail());
        model.addAttribute("form", form);
        return formView(model, "Editar cliente", "/pos/customers/" + id);
    }

    @PostMapping("/pos/customers/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") CustomerForm form,
                         BindingResult result, Model model, RedirectAttributes flash) {
        if (result.hasErrors()) {
            return formView(model, "Editar cliente", "/pos/customers/" + id);
        }
        service.update(id, form);
        flash.addFlashAttribute("message", "Cliente actualizado.");
        return LIST;
    }

    private String formView(Model model, String title, String action) {
        model.addAttribute("title", title);
        model.addAttribute("action", action);
        return "customers/form";
    }
}
