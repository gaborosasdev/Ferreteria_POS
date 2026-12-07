package com.hardwarestore.pos.sales.web;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.LinkedHashMap;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.hardwarestore.pos.chat.entity.Customer;
import com.hardwarestore.pos.inventory.service.CategoryService;
import com.hardwarestore.pos.inventory.service.ProductService;
import com.hardwarestore.pos.sales.service.CustomerService;
import com.hardwarestore.pos.sales.service.SaleService;

import jakarta.servlet.http.HttpSession;

@Controller
public class PosController {

    private static final String CART = "cart";
    private static final String POS = "redirect:/pos/sale";

    private final SaleService sales;
    private final ProductService products;
    private final CustomerService customers;
    private final CategoryService categories;

    public PosController(SaleService sales, ProductService products, CustomerService customers,
                         CategoryService categories) {
        this.sales = sales;
        this.products = products;
        this.customers = customers;
        this.categories = categories;
    }

    // ---------- caja ----------

    @GetMapping("/pos/sale")
    public String pos(@RequestParam(required = false) String q,
                      @RequestParam(required = false) Long categoryId,
                      HttpSession session, Model model) {
        var cart = cart(session);
        var customerList = customers.list();

        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("results", products.list(q).stream()
                .filter(p -> p.isActive() && p.getStock().signum() > 0)
                .filter(p -> categoryId == null || p.getCategory().getId().equals(categoryId))
                .limit(60).toList());
        model.addAttribute("categories", categories.list());
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("cart", sales.view(cart));
        model.addAttribute("customers", customerList);
        model.addAttribute("defaultCustomerId", customerList.stream()
                .filter(c -> "Público en general".equals(c.getName()))
                .map(Customer::getId).findFirst().orElse(null));
        model.addAttribute("payments", SaleService.PAYMENT_LABELS);
        return "sale/pos";
    }

    @PostMapping("/pos/sale/add")
    public String add(@RequestParam Long productId, @RequestParam BigDecimal quantity,
                      @RequestParam(required = false) String q,
                      @RequestParam(required = false) Long categoryId,
                      HttpSession session, RedirectAttributes flash) {
        try {
            sales.addToCart(cart(session), productId, quantity);
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return backToPos(q, categoryId);
    }

    @PostMapping("/pos/sale/decrease")
    public String decrease(@RequestParam Long productId, HttpSession session) {
        sales.decrease(cart(session), productId);
        return POS;
    }

    @PostMapping("/pos/sale/set")
    public String setQuantity(@RequestParam Long productId, @RequestParam(required = false) BigDecimal quantity,
                              HttpSession session, RedirectAttributes flash) {
        try {
            sales.setQuantity(cart(session), productId, quantity);
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return POS;
    }

    @PostMapping("/pos/sale/remove")
    public String remove(@RequestParam Long productId, HttpSession session) {
        cart(session).remove(productId);
        return POS;
    }

    @PostMapping("/pos/sale/clear")
    public String clear(HttpSession session) {
        cart(session).clear();
        return POS;
    }

    @PostMapping("/pos/sale/checkout")
    public String checkout(@RequestParam Long customerId, @RequestParam String paymentMethod,
                           Principal principal, HttpSession session, RedirectAttributes flash) {
        var cart = cart(session);
        try {
            Long saleId = sales.checkout(principal.getName(), cart, customerId, paymentMethod);
            cart.clear();
            flash.addFlashAttribute("message", "Venta registrada.");
            return "redirect:/pos/sales/" + saleId;
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
            return POS;
        }
    }

    // ---------- historial y ticket ----------

    @GetMapping("/pos/sales")
    public String list(Model model) {
        model.addAttribute("sales", sales.recent(50));
        model.addAttribute("today", sales.today());
        model.addAttribute("payments", SaleService.PAYMENT_LABELS);
        return "sale/list";
    }

    @GetMapping("/pos/sales/{id}")
    public String ticket(@PathVariable Long id, Authentication authentication, Model model) {
        model.addAttribute("isAdmin", authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())));
        model.addAttribute("sale", sales.get(id));
        model.addAttribute("lines", sales.lines(id));
        model.addAttribute("payments", SaleService.PAYMENT_LABELS);
        return "sale/ticket";
    }

    /** Solo ADMIN (la ruta empieza con /admin). */
    @PostMapping("/admin/sales/{id}/cancel")
    public String cancel(@PathVariable Long id, Principal principal, RedirectAttributes flash) {
        try {
            sales.cancel(principal.getName(), id);
            flash.addFlashAttribute("message", "Venta cancelada y existencias devueltas.");
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/pos/sales/" + id;
    }

    // ---------- ayudas ----------

    private String backToPos(String q, Long categoryId) {
        StringBuilder url = new StringBuilder(POS);
        String sep = "?";
        if (q != null && !q.isBlank()) {
            url.append(sep).append("q=").append(java.net.URLEncoder.encode(q, java.nio.charset.StandardCharsets.UTF_8));
            sep = "&";
        }
        if (categoryId != null) {
            url.append(sep).append("categoryId=").append(categoryId);
        }
        return url.toString();
    }

    @SuppressWarnings("unchecked")
    private LinkedHashMap<Long, BigDecimal> cart(HttpSession session) {
        LinkedHashMap<Long, BigDecimal> cart = (LinkedHashMap<Long, BigDecimal>) session.getAttribute(CART);
        if (cart == null) {
            cart = new LinkedHashMap<>();
            session.setAttribute(CART, cart);
        }
        return cart;
    }
}
