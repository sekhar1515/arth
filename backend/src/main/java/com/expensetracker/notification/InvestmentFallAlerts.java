package com.expensetracker.notification;

import com.expensetracker.analytics.InrFormat;
import com.expensetracker.common.TimeConfig;
import com.expensetracker.networth.HoldingOwner;
import com.expensetracker.networth.NetWorthService;
import com.expensetracker.networth.PortfolioHistoryService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * "Your stocks are falling more than expected" alerts, checked hourly by {@link AlertScheduler} and deduped
 * per portfolio per market date and per holding per calendar day (in-app, plus e-mail when enabled).
 *
 * <p>Thresholds: a portfolio down {@value #PORTFOLIO_DAY_FALL_PCT}% or more on the latest NAV/close day, or
 * {@value #PORTFOLIO_3DAY_FALL_PCT}% or more over the last 3 recorded days (change in recorded unrealised gain; affected by holdings or cost-basis changes),
 * or any single holding down {@value #HOLDING_DAY_FALL_PCT}% or more versus its previous close/NAV.
 * Holding alerts repeat daily while the last available close remains below that threshold.
 */
@Component
public class InvestmentFallAlerts {
    static final BigDecimal PORTFOLIO_DAY_FALL_PCT = new BigDecimal("-2");
    static final BigDecimal PORTFOLIO_3DAY_FALL_PCT = new BigDecimal("-3");
    static final BigDecimal HOLDING_DAY_FALL_PCT = new BigDecimal("-5");

    public record Faller(String name, BigDecimal pct, BigDecimal change) {
    }

    /** Everything needed to render one alert; {@code date} is the latest market day behind the figures. */
    public record Alert(LocalDate date, BigDecimal dayChange, BigDecimal dayPct,
                        BigDecimal threeDayChange, BigDecimal threeDayPct, List<Faller> fallers) {
    }

    private final NetWorthService netWorth;
    private final PortfolioHistoryService history;
    private final NotificationService notifications;
    private final Clock clock;

    public InvestmentFallAlerts(NetWorthService netWorth, PortfolioHistoryService history,
                                NotificationService notifications, Clock clock) {
        this.netWorth = netWorth;
        this.history = history;
        this.notifications = notifications;
        this.clock = clock;
    }

    public int check(UUID userId) {
        int n = 0;
        for (HoldingOwner owner : HoldingOwner.values()) n += checkOwner(userId, owner);
        return n;
    }

    private int checkOwner(UUID userId, HoldingOwner owner) {
        NetWorthService.Summary s = netWorth.portfolio(userId, owner);
        if (s.holdingsCount() == 0) return 0;
        LocalDate today = TimeConfig.today(clock);

        List<NetWorthService.Item> items = s.assetGroups().stream().flatMap(g -> g.items().stream()).toList();
        LocalDate latestDay = items.stream().map(NetWorthService.Item::dayChangeOn)
                .filter(java.util.Objects::nonNull).max(Comparator.naturalOrder()).orElse(today);
        boolean parents = owner == HoldingOwner.PARENTS;
        String whose = parents ? "Your parents' investments" : "Your investments";
        String link = parents ? "/investments?owner=PARENTS" : "/investments";
        // Each holding has its own price date: never attribute an older close to the newest holding's date.
        int holdingAlerts = 0;
        for (NetWorthService.Item item : items) {
            if (!isHoldingFall(item)) continue;
            String title = item.name() + " fell " + pct(item.dayChangePct().abs()) + " at the latest close";
            String body = item.name() + " moved " + pct(item.dayChangePct())
                    + " compared with its previous available close or NAV. Latest price date: " + item.dayChangeOn()
                    + ". This is end-of-day data, not a live quote. You will get at most one alert per holding per day while this condition remains true.";
            if (notifications.notify(userId, NotificationService.Topic.INVESTMENT, "HOLDING_FALL", "WARNING",
                    title, body, link, "holding-fall:" + owner.name() + ":" + item.id() + ":" + today)) holdingAlerts++;
        }

        // Last 3 recorded days: a change in recorded unrealised gain, not a cash-flow-adjusted return.
        List<PortfolioHistoryService.Point> pts = new ArrayList<>(history.history(userId, owner, 1));
        PortfolioHistoryService.Point live = new PortfolioHistoryService.Point(today, s.holdingsValue(),
                s.investedInHoldings(), s.holdingsGain() == null ? BigDecimal.ZERO : s.holdingsGain());
        if (!pts.isEmpty() && pts.get(pts.size() - 1).date().equals(today)) pts.set(pts.size() - 1, live);
        else pts.add(live);
        BigDecimal threeChange = null, threePct = null;
        if (pts.size() >= 4) {
            var base = pts.get(pts.size() - 4);
            var last = pts.get(pts.size() - 1);
            threeChange = last.gain().subtract(base.gain()).setScale(2, RoundingMode.HALF_UP);
            threePct = base.value().signum() == 0 ? null
                    : threeChange.multiply(BigDecimal.valueOf(100)).divide(base.value(), 2, RoundingMode.HALF_UP);
        }

        // A portfolio total made from movements on different dates is not a single-day return.
        boolean sameDay = items.stream().filter(i -> "HOLDING".equals(i.kind()))
                .allMatch(i -> i.dayChangePct() != null && latestDay.equals(i.dayChangeOn()));
        Optional<Alert> alert = evaluate(latestDay, sameDay ? s.holdingsDayChange() : null,
                sameDay ? s.holdingsDayChangePct() : null, threeChange, threePct, List.of());
        if (alert.isEmpty()) return holdingAlerts;
        Alert a = alert.get();
        return holdingAlerts + (notifications.notify(userId, NotificationService.Topic.INVESTMENT, "INVESTMENT_FALL", "WARNING",
                title(whose, a), body(whose, a), link,
                "invest-fall:" + owner.name() + ":" + a.date()) ? 1 : 0);
    }

    static boolean isHoldingFall(NetWorthService.Item item) {
        return "HOLDING".equals(item.kind()) && item.dayChangeOn() != null && item.dayChangePct() != null
                && item.dayChangePct().compareTo(HOLDING_DAY_FALL_PCT) <= 0;
    }

    /** Pure threshold logic, unit-tested: an alert fires when any threshold is crossed. */
    static Optional<Alert> evaluate(LocalDate date, BigDecimal dayChange, BigDecimal dayPct,
                                    BigDecimal threeDayChange, BigDecimal threeDayPct, List<Faller> fallers) {
        boolean dayFall = dayPct != null && dayPct.compareTo(PORTFOLIO_DAY_FALL_PCT) <= 0;
        boolean threeFall = threeDayPct != null && threeDayPct.compareTo(PORTFOLIO_3DAY_FALL_PCT) <= 0;
        if (!dayFall && !threeFall && (fallers == null || fallers.isEmpty())) return Optional.empty();
        return Optional.of(new Alert(date, dayChange, dayPct, threeDayChange, threeDayPct,
                fallers == null ? List.of() : fallers));
    }

    private static String title(String whose, Alert a) {
        if (a.dayPct() != null && a.dayPct().compareTo(PORTFOLIO_DAY_FALL_PCT) <= 0)
            return whose + " fell " + pct(a.dayPct().abs()) + " on " + a.date();
        if (a.threeDayPct() != null && a.threeDayPct().compareTo(PORTFOLIO_3DAY_FALL_PCT) <= 0)
            return whose + ": recorded gain changed " + pct(a.threeDayPct()) + " over 3 recorded days";
        return "Some of " + whose.toLowerCase() + " fell sharply on " + a.date();
    }

    private static String body(String whose, Alert a) {
        StringBuilder b = new StringBuilder();
        if (a.dayChange() != null && a.dayPct() != null)
            b.append(whose).append(" moved ").append(signed(a.dayChange())).append(" (").append(pct(a.dayPct()))
                    .append(") on ").append(a.date()).append(", the latest market day. ");
        if (a.threeDayChange() != null && a.threeDayPct() != null
                && a.threeDayPct().compareTo(PORTFOLIO_3DAY_FALL_PCT) <= 0)
            b.append("Over the last 3 recorded days: ").append(signed(a.threeDayChange()))
                    .append(" (").append(pct(a.threeDayPct())).append("). Changes to holdings or cost basis can affect this figure. ");
        if (!a.fallers().isEmpty()) {
            b.append("Biggest fallers: ");
            for (int i = 0; i < a.fallers().size(); i++) {
                Faller f = a.fallers().get(i);
                if (i > 0) b.append(", ");
                b.append(f.name()).append(" ").append(pct(f.pct()));
                if (f.change() != null) b.append(" (").append(signed(f.change())).append(")");
            }
            b.append(". ");
        }
        b.append("Falls like this are part of investing; this alert is only so a bigger-than-usual drop doesn't go unnoticed.");
        return b.toString();
    }

    private static String pct(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP).toPlainString() + "%";
    }

    private static String signed(BigDecimal v) {
        return (v.signum() < 0 ? "−" : "+") + InrFormat.format(v.abs());
    }
}
