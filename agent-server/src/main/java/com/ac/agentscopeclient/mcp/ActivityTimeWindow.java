package com.ac.agentscopeclient.mcp;

import java.time.Clock;
import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Parses supported user time expressions into inclusive bounds for the MCP activity tools. */
record ActivityTimeWindow(Instant start, Instant end) {
    private static final Pattern DATE = Pattern.compile(
            "(?<![\\d\\p{L}&&[^\\p{IsHan}]])\\d{4}-\\d{2}-\\d{2}"
                    + "(?:[Tt ]\\d{2}:\\d{2}(?::\\d{2}(?:\\.\\d{1,9})?)?(?:[Zz]|[+-]\\d{2}:?\\d{2})?)?(?![\\d:Tt])"
                    + "|\\d{4}年\\d{1,2}月\\d{1,2}[日号]");
    private static final Pattern RELATIVE = Pattern.compile(
            "(?:最近|过去|近)\\s*(\\d{1,3})\\s*天|最近一周|过去一周|前天|昨天|今天|昨日|今日|"
                    + "上(?:个星期|星期|周|个月|月)|本(?:星期|周|月)|去年|今年|\\b(?:yesterday|today|last week|this week|last month|this month)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern RANGE = Pattern.compile("\\s*(?:至|到|~|～|—|–|/|to|through|-)\\s*(?:(?:结束时间|截止时间|endTime)\\s*[:：=]?\\s*)?",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern START = Pattern.compile("(?:开始(?:时间|日期)?|起始(?:时间|日期)?|startTime|从|自)\\s*(?:[:：=]|为|是)?\\s*$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern END = Pattern.compile("(?:结束(?:时间|日期)?|截止(?:时间|日期)?|endTime|截至|到|至)\\s*(?:[:：=]|为|是)?\\s*$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern PARAMETER_SYNTAX = Pattern.compile(
            "(?i)开始时间|起始时间|结束时间|截止时间|startTime|endTime|北京时间|协调世界时|UTC|包含两个端点"
                    + "|(?-i:\\b[A-Z][A-Z0-9_]*-[A-Z0-9_-]+\\b)|\\b(?:to|through)\\b|[从自至到为是]");
    private static final Pattern PARAMETER_DELIMITERS = Pattern.compile("[\\s=:：,，、。()（）/~～—–-]*");

    record Bounds(Instant start, Instant end, boolean mentioned, boolean invalid) {
        ActivityTimeWindow window() {
            return !invalid && start != null && end != null && !start.isAfter(end)
                    ? new ActivityTimeWindow(start, end) : null;
        }

        Bounds completeWith(Bounds older) {
            if (invalid || start != null && end != null || older == null || older.invalid) return this;
            return new Bounds(start == null ? older.start : start, end == null ? older.end : end, mentioned, false);
        }
    }

    private record DatePart(int from, int to, Instant start, Instant end) {}

    static boolean explicitEndpoints(String text) {
        return text.contains("startTime") && text.contains("endTime");
    }

    static int firstTimeOffset(String text) {
        var dates = DATE.matcher(text);
        var relative = RELATIVE.matcher(text);
        int date = dates.find() ? dates.start() : text.length();
        int rel = relative.find() ? relative.start() : text.length();
        return Math.min(date, rel) == text.length() ? -1 : Math.min(date, rel);
    }

    /** A neighboring sentence or follow-up is usable only if it is a standalone time parameter. */
    static boolean parameterFragment(String text) {
        var dates = DATE.matcher(text);
        var relative = RELATIVE.matcher(text);
        if (!dates.find() && !relative.find()) return false;
        String remaining = DATE.matcher(text).replaceAll("");
        remaining = RELATIVE.matcher(remaining).replaceAll("");
        remaining = PARAMETER_SYNTAX.matcher(remaining).replaceAll("");
        return PARAMETER_DELIMITERS.matcher(remaining).matches();
    }

    static Bounds read(String text, ZoneId zone, Clock clock) {
        var dates = DATE.matcher(text);
        var relative = RELATIVE.matcher(text);
        List<DatePart> parts = new ArrayList<>(2);
        try {
            while (dates.find()) {
                if (parts.size() == 2) return invalid();
                parts.add(date(dates.group(), dates.start(), dates.end(), zone));
            }
            if (relative.find()) {
                if (!parts.isEmpty()) return invalid();
                String prefix = text.substring(0, relative.start());
                var window = relative(relative.group().toLowerCase(java.util.Locale.ROOT), relative.group(1), clock.instant().atZone(zone));
                if (relative.find()) return invalid();
                if (START.matcher(prefix).find()) return new Bounds(window.start, null, true, false);
                if (END.matcher(prefix).find()) return new Bounds(null, window.end, true, false);
                return new Bounds(window.start, window.end, true, false);
            }
            if (parts.isEmpty()) return new Bounds(null, null, false, false);
            DatePart first = parts.getFirst();
            String prefix = text.substring(0, first.from);
            if (parts.size() == 1) {
                if (START.matcher(prefix).find()) return new Bounds(first.start, null, true, false);
                if (END.matcher(prefix).find()) return new Bounds(null, first.end, true, false);
                return new Bounds(null, null, true, false);
            }
            DatePart last = parts.getLast();
            String between = text.substring(first.to, last.from).strip();
            boolean labelled = START.matcher(prefix).find() && END.matcher(between).find();
            if ((!labelled && !RANGE.matcher(between).matches()) || first.start.isAfter(last.end)) return invalid();
            return new Bounds(first.start, last.end, true, false);
        } catch (DateTimeException e) {
            return invalid();
        }
    }

    static Bounds supplement(String text, ZoneId zone, Bounds known) {
        if (known == null || known.invalid || (known.start == null) == (known.end == null)) return null;
        var token = DATE.matcher(text.strip().replaceFirst("[。！!]$", ""));
        if (!token.matches()) return null;
        try {
            DatePart date = date(token.group(), token.start(), token.end(), zone);
            return known.start == null ? new Bounds(date.start, known.end, true, false)
                    : new Bounds(known.start, date.end, true, false);
        } catch (DateTimeException e) {
            return invalid();
        }
    }

    private static Bounds invalid() {
        return new Bounds(null, null, true, true);
    }

    private static DatePart date(String token, int from, int to, ZoneId zone) {
        if (token.contains("年")) {
            String[] fields = token.split("[年月日号]");
            return day(from, to, LocalDate.of(Integer.parseInt(fields[0]),
                    Integer.parseInt(fields[1]), Integer.parseInt(fields[2])), zone);
        }
        if (token.length() == 10) return day(from, to, LocalDate.parse(token), zone);
        String iso = token.replace(' ', 'T').replaceFirst("([+-]\\d{2})(\\d{2})$", "$1:$2");
        Instant instant;
        try {
            instant = OffsetDateTime.parse(iso).toInstant();
        } catch (DateTimeException ignored) {
            var local = LocalDateTime.parse(iso);
            var offsets = zone.getRules().getValidOffsets(local);
            if (offsets.size() != 1) throw new DateTimeException("Ambiguous local time");
            instant = local.toInstant(offsets.getFirst());
        }
        return new DatePart(from, to, instant, instant);
    }

    private static DatePart day(int from, int to, LocalDate date, ZoneId zone) {
        return new DatePart(from, to, date.atStartOfDay(zone).toInstant(),
                date.plusDays(1).atStartOfDay(zone).toInstant().minusNanos(1));
    }

    private static ActivityTimeWindow relative(String expression, String days, ZonedDateTime now) {
        if (days != null) {
            int count = Integer.parseInt(days);
            if (count < 1) throw new DateTimeException("Empty relative window");
            return new ActivityTimeWindow(now.minusDays(count).toInstant(), now.toInstant());
        }
        LocalDate today = now.toLocalDate();
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate month = YearMonth.from(today).atDay(1);
        LocalDate year = today.withDayOfYear(1);
        return switch (expression) {
            case "今天", "今日", "today" -> period(today, today.plusDays(1), now.getZone());
            case "昨天", "昨日", "yesterday" -> period(today.minusDays(1), today, now.getZone());
            case "最近一周", "过去一周" -> new ActivityTimeWindow(now.minusWeeks(1).toInstant(), now.toInstant());
            case "前天" -> period(today.minusDays(2), today.minusDays(1), now.getZone());
            case "本周", "本星期", "this week" -> period(monday, monday.plusWeeks(1), now.getZone());
            case "上周", "上星期", "上个星期", "last week" -> period(monday.minusWeeks(1), monday, now.getZone());
            case "本月", "this month" -> period(month, month.plusMonths(1), now.getZone());
            case "上月", "上个月", "last month" -> period(month.minusMonths(1), month, now.getZone());
            case "今年" -> period(year, year.plusYears(1), now.getZone());
            case "去年" -> period(year.minusYears(1), year, now.getZone());
            default -> throw new DateTimeException("Unknown relative window");
        };
    }

    private static ActivityTimeWindow period(LocalDate start, LocalDate end, ZoneId zone) {
        return new ActivityTimeWindow(start.atStartOfDay(zone).toInstant(),
                end.atStartOfDay(zone).toInstant().minusNanos(1));
    }
}
