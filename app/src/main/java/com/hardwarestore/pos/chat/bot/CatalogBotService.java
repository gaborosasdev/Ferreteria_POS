package com.hardwarestore.pos.chat.bot;

import java.text.NumberFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.hardwarestore.pos.chat.entity.CatalogProduct;
import com.hardwarestore.pos.chat.repository.CatalogProductRepository;

@Service
public class CatalogBotService implements BotService {

    private static final List<String> HANDOFF_WORDS =
            List.of("vendedor", "asesor", "humano", "persona", "agente", "hablar con alguien");

    // Palabras comunes que no sirven para buscar productos
    private static final Set<String> STOP_WORDS = Set.of(
            "hola", "buen", "buenas", "buenos", "dias", "tardes", "noches", "tienen", "tiene", "tengan",
            "para", "como", "cuanto", "cuesta", "cuestan", "precio", "precios", "quiero", "necesito",
            "busco", "favor", "gracias", "esta", "estan", "hay", "con", "por", "que", "una", "unos", "unas");

    private final CatalogProductRepository catalog;

    public CatalogBotService(CatalogProductRepository catalog) {
        this.catalog = catalog;
    }

    @Override
    public BotReply reply(Long conversationId, String customerText) {
        String text = customerText.toLowerCase(Locale.ROOT);

        for (String word : HANDOFF_WORDS) {
            if (text.contains(word)) {
                return new BotReply(
                        "Con gusto. Te comunico con un vendedor; en cuanto esté disponible te responderá aquí mismo.",
                        true, Map.of("action", "handoff"));
            }
        }

        Set<CatalogProduct> found = java.util.Arrays.stream(text.split("[^\\p{L}\\p{N}]+"))
                .filter(w -> w.length() >= 4 && !STOP_WORDS.contains(w))
                .flatMap(w -> catalog
                        .findTop5ByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCase(w, w).stream())
                .collect(Collectors.toCollection(java.util.LinkedHashSet::new));

        if (found.isEmpty()) {
            return new BotReply(
                    "No encontré ese producto en el catálogo. Prueba con otro nombre (por ejemplo: taladro, cable, pintura) "
                            + "o escribe \"vendedor\" para hablar con una persona.",
                    false, Map.of("tool", "search_product", "results", 0));
        }

        NumberFormat money = NumberFormat.getCurrencyInstance(Locale.of("es", "MX"));
        StringBuilder sb = new StringBuilder("Esto encontré:\n");
        List<String> skus = new java.util.ArrayList<>();
        for (CatalogProduct p : found.stream().limit(5).toList()) {
            sb.append("• ").append(p.getName()).append(" — ").append(money.format(p.getPrice()))
              .append(p.isAvailable()
                      ? " (" + p.getStock().stripTrailingZeros().toPlainString() + " " + unitLabel(p.getUnit()) + " disponibles)"
                      : " (agotado)")
              .append('\n');
            skus.add(p.getSku());
        }
        sb.append("¿Quieres consultar algo más o hablar con un vendedor?");

        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("tool", "search_product");
        meta.put("product_skus", skus);
                return new BotReply(sb.toString(), false, meta);
    }

    private String unitLabel(String unit) {
        return switch (unit) {
            case "piece" -> "piezas";
            case "meter" -> "metros";
            case "kg" -> "kg";
            default -> unit;
        };
    }
}
