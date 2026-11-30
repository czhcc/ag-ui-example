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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/** Binds activity-tool authorization to the current user's task in the trusted run scope. */
@Component
final class ActivityTimePolicy implements AgentScopeRunPolicy {
    private static final String KNOWLEDGE_SERVER = "knowledge";
    private static final Set<String> ACTIVITY_TOOLS = Set.of("kg_activity_statistics", "kg_list_activity",
            "kg_activity_heatmap", "kg_activity_metrics");
    private static final Pattern PERSON = Pattern.compile("(?i)\\bperson-[a-z0-9]+(?:-[a-z0-9]+)*\\b");
    private static final Pattern ACTIVITY = Pattern.compile("活动|\\bactivit(?:y|ies)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern OTHER_ACTIVITY = Pattern.compile("交易活动|账户活动|资金活动|account activity|trading activity",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern QUERY = Pattern.compile(
            "查|统计|明细|时间线|筛选|展示|分析|活动记录|去了|有哪|多少|列表|列出"
                    + "|\\b(?:query|find|list|stats|statistics|counts?|show|details|records?|timeline|summari[sz]e)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern DETAILS = Pattern.compile("明细|时间线|列表|活动记录|\\b(?:details|timeline|list|records?)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern HEATMAP = Pattern.compile("热力图|heatmap", Pattern.CASE_INSENSITIVE);
    private static final Pattern METRICS = Pattern.compile("指标卡|活动概览|活动概况|activity overview", Pattern.CASE_INSENSITIVE);
    private static final Pattern UTC_LABEL = Pattern.compile("\\bUTC\\b|协调世界时", Pattern.CASE_INSENSITIVE);
    private static final Pattern REUSE = Pattern.compile("(?:沿用|继续用|复用|使用|按).{0,10}(?:上次|之前|刚才|此图|原来|同一).{0,6}(?:时间范围|时间窗|起止时间)"
            + "|(?:same|previous) (?:time |date )?(?:range|window)", Pattern.CASE_INSENSITIVE);
    private static final Pattern DRILL_CITY = Pattern.compile("深入分析\\s+" + PERSON.pattern()
            + "\\s+在\\s+([^，。；,;\\r\\n]{1,60}?)\\s+的活动情况");
    private static final Pattern SENTENCE_BOUNDARY = Pattern.compile("[。！？；;!?]|\\.(?=\\s|$)");
    private static final String PERSON_ASK = "请明确活动查询的人员 ID。";
    private static final String TASK_ASK = "请明确要办理的活动查询及其起止时间。";
    private static final String TIME_ASK = "请提供活动查询的开始时间和结束时间。";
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
        var key = new ThreadKey(scope.tenantId(), scope.userId(), scope.threadId());
        Instant now = clock.instant();
        threads.values().removeIf(session -> !session.until.isAfter(now));
        Session previous = threads.get(key);
        var session = new Session(now.plus(SESSION_TTL));
        save(key, session);
        McpGuard guard = (server, tool, schema, args) -> authorize(key, session, server, tool, schema, args);

        if (input.messages().isEmpty() || !(input.messages().getLast() instanceof UserMessage user)) {
            return new Prepared(input, null, guard);
        }
        String text = user.content().strip();
        var request = currentTask(text);
        Pending pending = previous == null ? null : previous.pending;
        boolean supplement = request == null && pending != null;
        if (supplement && !PERSON.matcher(text).find() && ActivityTimeWindow.parameterFragment(text)) {
            request = new Request(pending.task, text, false);
        } else if (supplement && pending.task.person == null && PERSON.matcher(text).matches()) {
            Task task = pending.task;
            request = new Request(new Task(identifyPerson(text), task.purpose, task.city, task.intent), "", false);
        }
        if (request == null) {
            return new Prepared(input, null, guard);
        }
        if (request.ambiguous) {
            return new Prepared(input, TASK_ASK, guard);
        }
        Task task = request.task;
        String timeText = request.timeText;
        ZoneId zone;
        try {
            zone = zone(input, timeText, supplement && pending.zoneConfirmed ? pending.zone : null);
        } catch (DateTimeException error) {
            return new Prepared(input, TIME_ASK, guard);
        }

        var bounds = ActivityTimeWindow.read(timeText, zone, clock);
        if (supplement && !bounds.invalid()) {
            var endpoint = ActivityTimeWindow.supplement(timeText, zone, pending.bounds);
            bounds = endpoint == null ? bounds.completeWith(pending.bounds) : endpoint;
        }
        boolean zoneConfirmed = supplement && pending.zoneConfirmed
                || UTC_LABEL.matcher(timeText).find() || timeText.contains("北京时间")
                || bounds.start() != null || bounds.end() != null;
        if (task.person == null) {
            session.pending = new Pending(task, bounds, zone, zoneConfirmed);
            return new Prepared(input, bounds.mentioned() ? PERSON_ASK : PERSON_ASK + TIME_ASK, guard);
        }
        if (!task.purpose.dated) {
            if (bounds.mentioned() || REUSE.matcher(timeText).find()) {
                return new Prepared(input, TASK_ASK, guard);
            }
            session.confirmed = new Authorization(task, null, zone);
            return new Prepared(input, null, guard);
        }

        var window = bounds.window();
        if (window == null && !bounds.mentioned() && REUSE.matcher(timeText).find()
                && pending == null && previous != null && previous.confirmed != null) {
            var old = previous.confirmed;
            if (task.person.equals(old.task.person) && task.purpose.compatibleWith(old.task.purpose)) {
                window = old.window;
                zone = old.zone;
            }
        }
        if (window == null) {
            session.pending = new Pending(task, bounds, zone, zoneConfirmed);
            return new Prepared(input, clarification(bounds), guard);
        }

        session.confirmed = new Authorization(task, window, zone);
        String prompt = (supplement ? "原活动查询请求：" + task.intent + "\n补充条件：" + text : text)
                + "\n已确认的活动查询起止时间（含端点）："
                + window.start() + " 至 " + window.end() + "，人员 " + task.person + "。";
        return new Prepared(replaceLastUser(input, user, prompt), null, guard);
    }

    private static Request currentTask(String text) {
        var clauses = SENTENCE_BOUNDARY.splitAsStream(text).map(String::strip).filter(s -> !s.isEmpty()).toList();
        Task task = null;
        int taskIndex = -1;
        String continuation = "";
        for (int i = 0; i < clauses.size(); i++) {
            String clause = clauses.get(i);
            Purpose purpose = purpose(clause);
            if (purpose == null) continue;
            String person = identifyPerson(clause);
            if (task != null && person == null && clause.contains("ui_render")
                    && ActivityTimeWindow.firstTimeOffset(clause) < 0) continue;
            if (task != null && i == taskIndex + 1 && purpose == task.purpose && person == null
                    && clause.contains(purpose.tool) && ActivityTimeWindow.explicitEndpoints(clause)
                    && ActivityTimeWindow.firstTimeOffset(clauses.get(taskIndex)) < 0) {
                continuation = clause;
                continue;
            }
            if (task != null && (task.purpose != purpose || !Objects.equals(task.person, person)
                    || ActivityTimeWindow.firstTimeOffset(clause) >= 0)) {
                return new Request(null, "", true);
            }
            if (task == null) {
                var city = DRILL_CITY.matcher(clause);
                task = new Task(person, purpose, city.find() ? city.group(1).strip() : null, text);
                taskIndex = i;
            }
        }
        if (task == null) return null;
        if (task.purpose == Purpose.STATISTICS && taskIndex + 1 < clauses.size()
                && !clauses.get(taskIndex).toLowerCase(Locale.ROOT).contains(Purpose.STATISTICS.tool)) {
            String presentation = clauses.get(taskIndex + 1);
            if (purpose(presentation) == null) {
                if (HEATMAP.matcher(presentation).find()) {
                    task = new Task(task.person, Purpose.HEATMAP, null, task.intent);
                } else if (METRICS.matcher(presentation).find()) {
                    task = new Task(task.person, Purpose.METRICS, null, task.intent);
                }
            }
        }

        String anchor = clauses.get(taskIndex);
        int firstDate = ActivityTimeWindow.firstTimeOffset(anchor);
        var person = PERSON.matcher(anchor);
        if (firstDate >= 0 && person.find() && firstDate < person.start()
                && !anchor.substring(0, firstDate).matches("\\s*(?:请)?(?:查(?:询)?\\s*)?(?:从|自|在)?\\s*")) {
            return new Request(null, "", true);
        }
        StringBuilder attached = new StringBuilder(anchor);
        if (!continuation.isEmpty()) attached.append(' ').append(continuation);
        int next = taskIndex + (continuation.isEmpty() ? 1 : 2);
        for (int i = next; i < clauses.size(); i++) {
            String clause = clauses.get(i);
            if (!ActivityTimeWindow.parameterFragment(clause) && !REUSE.matcher(clause).lookingAt()) break;
            attached.append(' ').append(clause);
        }
        if (taskIndex > 0 && ActivityTimeWindow.parameterFragment(clauses.get(taskIndex - 1))) {
            attached.insert(0, clauses.get(taskIndex - 1) + " ");
        }
        return new Request(task, attached.toString(), false);
    }

    private static Purpose purpose(String clause) {
        String lower = clause.toLowerCase(Locale.ROOT);
        var explicitlyNamed = java.util.Arrays.stream(Purpose.values()).filter(p -> lower.contains(p.tool)).toList();
        if (explicitlyNamed.size() == 1) return explicitlyNamed.getFirst();
        if (explicitlyNamed.size() > 1) return null;
        if (!ACTIVITY.matcher(clause).find() || OTHER_ACTIVITY.matcher(clause).find()) return null;
        if (DETAILS.matcher(clause).find()) return Purpose.DETAILS;
        if (HEATMAP.matcher(clause).find()) return Purpose.HEATMAP;
        if (METRICS.matcher(clause).find()) return Purpose.METRICS;
        return QUERY.matcher(clause).find() ? Purpose.STATISTICS : null;
    }

    private synchronized Map<String, Object> authorize(ThreadKey key, Session session, String server, String tool,
                                                       Map<String, Object> schema, Map<String, Object> arguments) {
        if (!ACTIVITY_TOOLS.contains(tool)) return arguments;
        Authorization authorization = session.confirmed;
        if (threads.get(key) != session || !session.until.isAfter(clock.instant()) || authorization == null
                || !KNOWLEDGE_SERVER.equals(server) || !authorization.task.purpose.tool.equals(tool)
                || schema == null || !(schema.get("properties") instanceof Map<?, ?> properties) || arguments == null) {
            throw new ClarificationRequired(TIME_ASK);
        }
        Task task = authorization.task;
        String personKey = property(properties, "personId", "arg0");
        if (!task.person.equals(arguments.get(personKey))) {
            throw new ClarificationRequired(PERSON_ASK);
        }
        if (!task.purpose.dated) return Map.of(personKey, task.person);

        var result = new LinkedHashMap<String, Object>();
        result.put(personKey, task.person);
        result.put(property(properties, "startTime", "arg1"), authorization.window.start().toString());
        result.put(property(properties, "endTime", "arg2"), authorization.window.end().toString());
        if (task.purpose == Purpose.DETAILS) {
            String cityKey = property(properties, "city", "arg3");
            Object proposed = arguments.get(cityKey);
            if (task.city != null && !task.city.equals(proposed)
                    || task.city == null && proposed != null && !"".equals(proposed)) {
                throw new ClarificationRequired("请明确活动明细要筛选的城市。");
            }
            // The positional MCP adapter expects the optional city slot, with an empty value for no filter.
            result.put(cityKey, task.city == null ? "" : task.city);
        }
        return result;
    }

    private static String property(Map<?, ?> properties, String named, String positional) {
        boolean hasNamed = properties.containsKey(named);
        if (hasNamed == properties.containsKey(positional)) throw new ClarificationRequired(TASK_ASK);
        return hasNamed ? named : positional;
    }

    private static ZoneId zone(AgUiRunAgentInput input, String text, ZoneId previousZone) {
        Object requested = input.trustedForwardedProps().get("timeZone");
        boolean utc = UTC_LABEL.matcher(text).find();
        boolean beijing = text.contains("北京时间");
        if (utc && beijing) throw new DateTimeException("Conflicting timezone labels");
        ZoneId explicit = beijing ? ZoneId.of("Asia/Shanghai") : utc ? ZoneOffset.UTC : null;
        if (previousZone != null) {
            if (explicit != null && !explicit.equals(previousZone)) throw new DateTimeException("Conflicting pending timezone");
            return previousZone;
        }
        if (explicit != null) return explicit;
        return requested == null ? ZoneOffset.UTC : ZoneId.of(requested.toString());
    }

    private static String identifyPerson(String text) {
        var people = PERSON.matcher(text);
        if (!people.find()) return null;
        String id = people.group().toLowerCase(Locale.ROOT);
        while (people.find()) {
            if (!id.equalsIgnoreCase(people.group())) return null;
        }
        return id;
    }

    private static AgUiRunAgentInput replaceLastUser(AgUiRunAgentInput input, UserMessage user, String prompt) {
        var messages = new ArrayList<Message>(input.messages());
        messages.set(messages.size() - 1, new UserMessage(user.id(), prompt, user.name()));
        return new AgUiRunAgentInput(input.threadId(), input.runId(), input.parentRunId(), input.state(),
                messages, input.tools(), input.context(), input.forwardedProps(), input.resume());
    }

    private static String clarification(ActivityTimeWindow.Bounds bounds) {
        if (!bounds.invalid() && bounds.start() != null && bounds.end() == null) return "请提供活动查询的结束时间。";
        if (!bounds.invalid() && bounds.end() != null && bounds.start() == null) return "请提供活动查询的开始时间。";
        return TIME_ASK;
    }

    private void save(ThreadKey key, Session session) {
        threads.remove(key);
        if (threads.size() == MAX_THREADS) threads.remove(threads.keySet().iterator().next());
        threads.put(key, session);
    }

    private enum Purpose {
        STATISTICS("kg_activity_statistics", true), DETAILS("kg_list_activity", true),
        HEATMAP("kg_activity_heatmap", false), METRICS("kg_activity_metrics", false);

        private final String tool;
        private final boolean dated;

        Purpose(String tool, boolean dated) {
            this.tool = tool;
            this.dated = dated;
        }

        boolean compatibleWith(Purpose previous) {
            return this == previous && dated || this == DETAILS && previous == STATISTICS;
        }
    }

    private record ThreadKey(String tenantId, String userId, String threadId) {}
    private record Task(String person, Purpose purpose, String city, String intent) {}
    private record Request(Task task, String timeText, boolean ambiguous) {}
    private record Pending(Task task, ActivityTimeWindow.Bounds bounds, ZoneId zone, boolean zoneConfirmed) {}
    private record Authorization(Task task, ActivityTimeWindow window, ZoneId zone) {}

    /** Identity of this entry is the version checked by the run's tool callbacks. */
    private static final class Session {
        private final Instant until;
        private Pending pending;
        private Authorization confirmed;

        private Session(Instant until) {
            this.until = until;
        }
    }
}
