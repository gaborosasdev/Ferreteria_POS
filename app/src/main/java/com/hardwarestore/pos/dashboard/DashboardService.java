package com.hardwarestore.pos.dashboard;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hardwarestore.pos.dashboard.dto.AxisTick;
import com.hardwarestore.pos.dashboard.dto.ChartPoint;
import com.hardwarestore.pos.dashboard.dto.DashboardView;
import com.hardwarestore.pos.reports.dto.LowStockRow;
import com.hardwarestore.pos.reports.service.ReportService;

@Service
public class DashboardService {

    static final ZoneId MX = ZoneId.of("America/Mexico_City");
    static final Locale ES = Locale.forLanguageTag("es-MX");

    // Lienzo del SVG (viewBox 0 0 700 220)
    private static final double W = 700, H = 220, LEFT = 10, RIGHT = 16, TOP = 14, BOTTOM = 12;

    private final JdbcTemplate jdbc;
    private final ReportService reports;

    public DashboardService(JdbcTemplate jdbc, ReportService reports) {
        this.jdbc = jdbc;
        this.reports = reports;
    }

    @Transactional(readOnly = true)
    public DashboardView build() {
        LocalDate today = LocalDate.now(MX);

        // Ventas completadas por día (vista v_sales_daily, hora de la Ciudad de México)
        Map<LocalDate, BigDecimal> totals = new HashMap<>();
        Map<LocalDate, Long> counts = new HashMap<>();
        jdbc.query("SELECT day, sales, total FROM hardware_store.v_sales_daily WHERE day >= ?",
                (RowCallbackHandler) rs -> {
                    LocalDate d = rs.getObject("day", LocalDate.class);
                    totals.put(d, rs.getBigDecimal("total"));
                    counts.put(d, rs.getLong("sales"));
                },
                today.minusDays(13));

        BigDecimal todayTotal = totals.getOrDefault(today, BigDecimal.ZERO);
        BigDecimal yesterday = totals.getOrDefault(today.minusDays(1), BigDecimal.ZERO);

        // Semana = hoy y los 6 días anteriores; la anterior son los 7 días previos
        BigDecimal week = BigDecimal.ZERO;
        BigDecimal prevWeek = BigDecimal.ZERO;
        BigDecimal[] daily = new BigDecimal[7];
        LocalDate[] days = new LocalDate[7];
        for (int i = 0; i < 7; i++) {
            days[i] = today.minusDays(6 - i);
            daily[i] = totals.getOrDefault(days[i], BigDecimal.ZERO);
            week = week.add(daily[i]);
            prevWeek = prevWeek.add(totals.getOrDefault(days[i].minusDays(7), BigDecimal.ZERO));
        }

        long activeProducts = count("SELECT count(*) FROM hardware_store.product WHERE active");
        long customers = count("SELECT count(*) FROM hardware_store.customer");
        long newCustomers = count("SELECT count(*) FROM hardware_store.customer "
                + "WHERE (created_at AT TIME ZONE 'America/Mexico_City') >= date_trunc('month', now() AT TIME ZONE 'America/Mexico_City')");

        List<LowStockRow> low = reports.lowStock();

        // ----- gráfica -----
        BigDecimal max = BigDecimal.ZERO;
        for (BigDecimal v : daily) {
            max = max.max(v);
        }
        BigDecimal top = niceMax(max);
        double plotH = H - TOP - BOTTOM;
        double step = (W - LEFT - RIGHT) / 6.0;

        List<ChartPoint> points = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < 7; i++) {
            double x = LEFT + i * step;
            double y = TOP + (1 - daily[i].doubleValue() / top.doubleValue()) * plotH;
            line.append(i == 0 ? "M" : " L").append(fmt(x)).append(' ').append(fmt(y));
            String label = days[i].getDayOfWeek().getDisplayName(TextStyle.SHORT, ES).replace(".", "");
            points.add(new ChartPoint(capitalize(label) + " " + days[i].getDayOfMonth(), daily[i],
                    fmt(x), fmt(y), i == 6));
        }
        double baseY = H - BOTTOM;
        String area = line + " L" + fmt(LEFT + 6 * step) + " " + fmt(baseY) + " L" + fmt(LEFT) + " " + fmt(baseY) + " Z";

        List<AxisTick> ticks = List.of(
                new AxisTick(axisLabel(top), fmt(TOP)),
                new AxisTick(axisLabel(top.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP)), fmt(TOP + plotH / 2)),
                new AxisTick("$0", fmt(baseY)));

        return new DashboardView(todayTotal, counts.getOrDefault(today, 0L), delta(todayTotal, yesterday),
                activeProducts, customers, newCustomers,
                low.size(), low.stream().limit(4).toList(),
                week, delta(week, prevWeek), range(days[0], days[6]),
                points, ticks, line.toString(), area);
    }

    private long count(String sql) {
        Long n = jdbc.queryForObject(sql, Long.class);
        return n == null ? 0 : n;
    }

    /** Variación porcentual con un decimal; null si no hay periodo anterior. */
    private static BigDecimal delta(BigDecimal now, BigDecimal before) {
        if (before == null || before.signum() == 0) {
            return null;
        }
        return now.subtract(before).multiply(BigDecimal.valueOf(100)).divide(before, 1, RoundingMode.HALF_UP);
    }

    /** Techo "bonito" para el eje: 1, 2, 2.5, 5 o 10 por una potencia de diez. */
    private static BigDecimal niceMax(BigDecimal max) {
        if (max.signum() <= 0) {
            return BigDecimal.valueOf(1000);
        }
        double v = max.doubleValue();
        double mag = Math.pow(10, Math.floor(Math.log10(v)));
        for (double m : new double[] {1, 2, 2.5, 5, 10}) {
            if (m * mag >= v) {
                return BigDecimal.valueOf(m * mag).setScale(2, RoundingMode.HALF_UP);
            }
        }
        return BigDecimal.valueOf(10 * mag).setScale(2, RoundingMode.HALF_UP);
    }

    private static String axisLabel(BigDecimal v) {
        if (v.compareTo(BigDecimal.valueOf(1000)) >= 0) {
            BigDecimal k = v.divide(BigDecimal.valueOf(1000), 1, RoundingMode.HALF_UP).stripTrailingZeros();
            return "$" + k.toPlainString() + " mil";
        }
        return "$" + v.setScale(0, RoundingMode.HALF_UP).toPlainString();
    }

    private static String range(LocalDate a, LocalDate b) {
        String mb = b.getMonth().getDisplayName(TextStyle.FULL, ES);
        if (a.getMonth() == b.getMonth()) {
            return a.getDayOfMonth() + " – " + b.getDayOfMonth() + " de " + mb;
        }
        return a.getDayOfMonth() + " de " + a.getMonth().getDisplayName(TextStyle.FULL, ES)
                + " – " + b.getDayOfMonth() + " de " + mb;
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.1f", v);
    }

    private static String capitalize(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
