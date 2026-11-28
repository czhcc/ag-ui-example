package com.ac.agentscopeclient.mcp;

import com.ac.agui.protocol.AgUiRunAgentInput;
import com.ac.richui.core.context.RunScope;
import com.ac.runtime.agentscope.AgentScopeRunPolicy;
import com.agui.community.core.message.Message;
import com.agui.community.core.message.UserMessage;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/** Authorizes date-filtered MCP queries from user input or a confirmed, same-thread window. */
@Component
final class ActivityTimePolicy implements AgentScopeRunPolicy {
    private static final Set<String> DATED_TOOLS = Set.of("kg_activity_statistics", "kg_list_activity");
    private static final Set<String> OVERVIEW_TOOLS = Set.of("kg_activity_heatmap", "kg_activity_metrics");
    private static final Pattern PERSON = Pattern.compile("(?i)\\bperson-[a-z0-9]+(?:-[a-z0-9]+)*\\b");
    private static final Pattern ACTIVITY = Pattern.compile("活动|\\bactivit(?:y|ies)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern OTHER_ACTIVITY = Pattern.compile("交易活动|账户活动|资金活动|account activity|trading activity",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern UTC_LABEL = Pattern.compile("\\bUTC\\b|协调世界时", Pattern.CASE_INSENSITIVE);
    private static final Pattern QUERY = Pattern.compile("查|统计|次数|分布|明细|时间线|筛选|展示|分析|记录|去了|有哪|多少|列表|列出|分组"
            + "|\\b(?:query|find|list|stats|statistics|counts?|show|details|records?|timeline|summari[sz]e)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern REUSE = Pattern.compile("(?:沿用|继续用|使用|按|同一|同样|复用|就按).{0,10}(?:上次|之前|刚才|此图|原来|同一)?.{0,6}(?:时间范围|时间窗|起止时间)"
            + "|(?:上次|之前|刚才|此图)的?(?:时间范围|时间窗|起止时间)|(?:same|previous) (?:time |date )?(?:range|window)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern TIME_WORDS = Pattern.compile("时间范围|时间窗|起止时间|起始时间|开始时间|结束时间|截止时间|"
            + "\\b(?:starttime|endtime|time range|date range)\\b|\\d{4}年|\\d{4}-\\d{1,2}", Pattern.CASE_INSENSITIVE);
    private static final Pattern OVERVIEW = Pattern.compile("热力图|指标卡|活动概览|活动概况|heatmap|activity overview",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern DRILL_DOWN = Pattern.compile("^展开.{1,30}的活动明细[。！!]?$");
    private static final Pattern NOT_A_SELECTION = Pattern.compile(
            "例如|举例|假设|不要使用|不要查|不要用|不能用|未经|for example|do not use", Pattern.CASE_INSENSITIVE);
    private static final String ASK = "请提供活动查询的开始时间和结束时间。";
    private static final int MAX_THREADS = 1024;
    private static final Duration SESSION_TTL = Duration.ofMinutes(30);

    private final Clock clock;
    private final Map<ThreadKey, Session> threads = new LinkedHashMap<>();

    ActivityTimePolicy() {
        this(Clock.systemUTC());
    }

    ActivityTimePolicy(Clock clock) {
        this.clock = clock;
    }

    @Override
    public synchronized Prepared prepare(AgUiRunAgentInput input, RunScope scope) {
        if (input.messages().isEmpty() || !(input.messages().getLast() instanceof UserMessage user)) {
            return ready(input, null, Set.of());
        }
        var key = new ThreadKey(scope.tenantId(), scope.userId(), scope.threadId());
        Instant now = clock.instant();
        threads.values().removeIf(session -> !session.until().isAfter(now));
        Session previous = threads.get(key);
        String text = user.content().strip();
        String lower = text.toLowerCase(Locale.ROOT);
        var bounds = readBounds(input, text);
        boolean namedDatedTool = DATED_TOOLS.stream().anyMatch(lower::contains);
        boolean hasTimeCondition = bounds.mentioned() || TIME_WORDS.matcher(text).find();
        boolean asksReuse = !bounds.mentioned() && REUSE.matcher(text).find() && !NOT_A_SELECTION.matcher(text).find();
        var overviewTools = overviewTools(lower, text);
        boolean activity = namedDatedTool || ACTIVITY.matcher(text).find() && !OTHER_ACTIVITY.matcher(text).find();
        boolean explicitlyRanged = namedDatedTool || activity && (hasTimeCondition || asksReuse);
        boolean unfiltered = !explicitlyRanged && !overviewTools.isEmpty();
        boolean dated = explicitlyRanged || activity && !unfiltered && QUERY.matcher(text).find();
        boolean drillDown = DRILL_DOWN.matcher(text).matches();
        Pending pending = previous == null ? null : previous.pending();
        String person = identifyPerson(text);
        boolean followup = pending != null && !dated && !unfiltered
                && (bounds.mentioned() || asksReuse) && samePerson(person, pending.person());
        if (!dated && !followup && !drillDown) {
            threads.remove(key);
            if (unfiltered) return ready(input, null, overviewTools);
            String requestedPerson = person;
            return new Prepared(input, null, guard(null, Set.of(), () -> rememberBlockedTurn(key, now, text, requestedPerson)));
        }

        String intent = followup ? pending.intent() : text;
        if (followup && person == null) person = pending.person();
        if (followup && !bounds.invalid()) {
            var supplemented = ActivityTimeWindow.supplement(text, zone(input, text), pending.bounds());
            if (supplemented != null) bounds = supplemented;
            else if (bounds.start() != null || bounds.end() != null) bounds = bounds.completeWith(pending.bounds());
        }
        var verified = bounds.window();
        if (verified == null && (asksReuse || drillDown) && previous != null
                && samePerson(person, previous.person())) {
            verified = previous.window();
            if (person == null) person = previous.person();
        }
        if (verified == null) {
            var waiting = new Pending(intent, person, bounds);
            save(key, new Session(now.plus(SESSION_TTL), waiting,
                    previous == null ? null : previous.window(), previous == null ? null : previous.person()));
            return new Prepared(input, clarification(bounds), guard(null, Set.of()));
        }

        save(key, new Session(now.plus(SESSION_TTL), null, verified, person));
        // Preserve the current user message and provide its confirmed interpretation to the agent.
        // On a clarification turn, restore the original task even if the client sent only the new message.
        String prompt = (followup ? "原活动查询请求：" + intent + "\n补充条件：" + text : text)
                + "\n已确认的活动查询起止时间（含端点）："
                + verified.start() + " 至 " + verified.end()
                + (person == null ? "" : "，人员 " + person) + "。";
        return ready(replaceLastUser(input, user, prompt), verified, Set.of());
    }

    private static ActivityTimeWindow.Bounds readBounds(AgUiRunAgentInput input, String text, Clock clock) {
        try {
            if (NOT_A_SELECTION.matcher(text).find()) return new ActivityTimeWindow.Bounds(null, null, true, true);
            return ActivityTimeWindow.read(text, zone(input, text), clock);
        } catch (DateTimeException e) {
            return new ActivityTimeWindow.Bounds(null, null, true, true);
        }
    }

    private static ZoneId zone(AgUiRunAgentInput input, String text) {
        Object requested = input.trustedForwardedProps().get("timeZone");
        boolean utc = UTC_LABEL.matcher(text).find();
        boolean beijing = text.contains("北京时间");
        if (utc && beijing) throw new DateTimeException("Conflicting timezone labels");
        if (beijing) return ZoneId.of("Asia/Shanghai");
        return requested == null || utc ? ZoneOffset.UTC : ZoneId.of(requested.toString());
    }

    private ActivityTimeWindow.Bounds readBounds(AgUiRunAgentInput input, String text) {
        return readBounds(input, text, clock);
    }

    private static Set<String> overviewTools(String lower, String text) {
        if (lower.contains("kg_activity_heatmap") || lower.contains("kg_activity_metrics")) {
            return OVERVIEW_TOOLS.stream().filter(lower::contains).collect(java.util.stream.Collectors.toUnmodifiableSet());
        }
        if (!OVERVIEW.matcher(text).find() || !ACTIVITY.matcher(text).find()) return Set.of();
        return lower.contains("热力图") || lower.contains("heatmap") ? Set.of("kg_activity_heatmap") : Set.of("kg_activity_metrics");
    }

    private static McpGuard guard(ActivityTimeWindow window, Set<String> overviewTools) {
        return guard(window, overviewTools, () -> {});
    }

    private static McpGuard guard(ActivityTimeWindow window, Set<String> overviewTools, Runnable onBlocked) {
        return (server, tool, schema, arguments) -> {
            if (OVERVIEW_TOOLS.contains(tool) && !overviewTools.contains(tool) || DATED_TOOLS.contains(tool) && window == null) {
                onBlocked.run();
                throw new ClarificationRequired(ASK);
            }
            if (!DATED_TOOLS.contains(tool)) return arguments;

            Map<String, Object> verified = arguments == null ? new LinkedHashMap<>() : new LinkedHashMap<>(arguments);
            boolean named = schema.get("properties") instanceof Map<?, ?> properties && properties.containsKey("startTime");
            verified.remove(named ? "arg1" : "startTime");
            verified.remove(named ? "arg2" : "endTime");
            verified.put(named ? "startTime" : "arg1", window.start().toString());
            verified.put(named ? "endTime" : "arg2", window.end().toString());
            return verified;
        };
    }

    private static String identifyPerson(String text) {
        var people = PERSON.matcher(text);
        if (!people.find()) return null;
        String id = people.group();
        while (people.find()) {
            if (!id.equalsIgnoreCase(people.group())) return null;
        }
        return id.toLowerCase(Locale.ROOT);
    }

    private static boolean samePerson(String current, String previous) {
        return current == null || current.equals(previous);
    }

    private static Prepared ready(AgUiRunAgentInput input, ActivityTimeWindow window, Set<String> overviewTools) {
        return new Prepared(input, null, guard(window, overviewTools));
    }

    private static AgUiRunAgentInput replaceLastUser(AgUiRunAgentInput input, UserMessage user, String prompt) {
        var messages = new ArrayList<Message>(input.messages());
        messages.set(messages.size() - 1, new UserMessage(user.id(), prompt, user.name()));
        return new AgUiRunAgentInput(input.threadId(), input.runId(), input.parentRunId(), input.state(),
                messages, input.tools(), input.context(), input.forwardedProps(), input.resume());
    }

    private static String clarification(ActivityTimeWindow.Bounds bounds) {
        if (bounds.start() != null && bounds.end() == null) return "请提供活动查询的结束时间。";
        if (bounds.end() != null && bounds.start() == null) return "请提供活动查询的开始时间。";
        return ASK;
    }

    private synchronized void rememberBlockedTurn(ThreadKey key, Instant preparedAt, String intent, String person) {
        Instant until = preparedAt.plus(SESSION_TTL);
        if (until.isAfter(clock.instant()) && !threads.containsKey(key)) {
            save(key, new Session(until,
                    new Pending(intent, person, new ActivityTimeWindow.Bounds(null, null, false, false)), null, null));
        }
    }

    private void save(ThreadKey key, Session session) {
        threads.remove(key);
        if (threads.size() == MAX_THREADS) threads.remove(threads.keySet().iterator().next());
        threads.put(key, session);
    }

    private record ThreadKey(String tenantId, String userId, String threadId) {}
    private record Session(Instant until, Pending pending, ActivityTimeWindow window, String person) {}
    private record Pending(String intent, String person, ActivityTimeWindow.Bounds bounds) {}
}
