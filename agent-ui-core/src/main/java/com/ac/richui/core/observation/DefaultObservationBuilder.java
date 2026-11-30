package com.ac.richui.core.observation;

import com.ac.mcp.contract.presentation.PresentationMode;
import com.ac.mcp.contract.presentation.ViewHint;
import com.ac.mcp.contract.result.McpResult;
import com.ac.richui.core.context.AccessSubject;
import com.ac.richui.core.context.RunScope;
import com.ac.richui.core.presentation.PresentationValidator;
import com.ac.richui.core.result.InMemoryResultStore;
import com.ac.richui.core.result.ResultReference;
import com.ac.richui.core.result.ResultStore;
import com.ac.richui.core.text.BoundedText;
import com.ac.richui.core.text.SensitiveTextSanitizer;
import com.ac.richui.core.text.TextSanitizer;
import com.ac.richui.core.tool.ToolIdentity;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/** Builds bounded observations without exposing the full stored result. */
public final class DefaultObservationBuilder implements ObservationBuilder {
    private static final Pattern MACHINE_REFERENCE = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._:-]{0,199}");
    private static final Pattern GENERATED_UUID = Pattern.compile(
            "result_[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    private static final String VIEW_HEADER = "可用展示视图（必须选择一个）:";
    private static final String RENDER = "必须调用一次 ui_render，使用上述 resultRef 和一个 viewId；不要只返回文字。";
    private static final SensitiveTextSanitizer REFERENCE_SANITIZER = new SensitiveTextSanitizer();

    private final ObservationPolicy policy;
    private final TextSanitizer sanitizer;

    public DefaultObservationBuilder() {
        this(ObservationPolicy.defaults(), new SensitiveTextSanitizer());
    }

    public DefaultObservationBuilder(ObservationPolicy policy, TextSanitizer sanitizer) {
        this.policy = Objects.requireNonNull(policy, "policy must not be null");
        this.sanitizer = Objects.requireNonNull(sanitizer, "sanitizer must not be null");
    }

    @Override
    public AgentObservation build(RunScope scope, ToolIdentity tool, ResultReference reference, McpResult<?> result) {
        Objects.requireNonNull(scope, "scope must not be null");
        Objects.requireNonNull(tool, "tool must not be null");
        return build(reference, result, false);
    }

    /** The processor calls this immediately after saving the result under this tool scope. */
    public AgentObservation buildFromStore(RunScope scope, ToolIdentity tool, ResultReference reference,
                                           ResultStore store) {
        var stored = store.get(reference, scope, AccessSubject.of(scope.tenantId(), scope.userId()));
        if (!stored.scope().equals(scope) || !stored.tool().equals(tool) || !stored.reference().equals(reference)) {
            throw unavailable();
        }
        boolean generated = store instanceof InMemoryResultStore inMemory && inMemory.usesUuidReferenceGenerator();
        return build(reference, stored.result(), generated);
    }

    private AgentObservation build(ResultReference reference, McpResult<?> result, boolean generated) {
        Objects.requireNonNull(result, "result must not be null");
        var lines = new ArrayList<String>();
        if (reference != null) {
            String value = reference.value();
            if (!MACHINE_REFERENCE.matcher(value).matches() || (generated
                    ? !GENERATED_UUID.matcher(value).matches()
                    : !value.equals(sanitizer.sanitize(value)) || !value.equals(REFERENCE_SANITIZER.sanitize(value)))) {
                throw unavailable();
            }
            lines.add("resultRef: " + value);
        }

        PresentationMode mode = result.presentation().mode();
        if (result.success() && (mode == PresentationMode.REQUIRED
                || mode == PresentationMode.RECOMMENDED && policy.maximumViews() > 0)) {
            appendViews(lines, reference, PresentationValidator.selectableViews(result));
        }
        String status = result.success() ? "工具执行成功。" : "工具返回业务失败。";
        if (!result.success() || lines.isEmpty()) {
            lines.addFirst(status);
        } else if (status.length() + 1 <= available(lines)) {
            lines.addFirst(status);
        }
        ensureFits(lines);

        if (result.success() && result.summary() != null) {
            var summary = result.summary();
            if (summary.count() != null) {
                appendWhole(lines, "返回结果行数: " + summary.count());
            }
            appendText(lines, "摘要: ", summary.description(), policy.maximumHighlightChars());
            summary.highlights().stream().limit(policy.maximumHighlights())
                    .forEach(value -> appendText(lines, "要点: ", value, policy.maximumHighlightChars()));
        } else if (!result.success() && result.error() != null) {
            var error = result.error();
            appendWhole(lines, "可重试: " + error.retryable());
            appendText(lines, "错误代码: ", error.code(), policy.maximumErrorChars());
            appendText(lines, "错误信息: ", error.message(), policy.maximumErrorChars());
        }
        return new AgentObservation(String.join("\n", lines));
    }

    private void appendViews(ArrayList<String> lines, ResultReference reference, List<ViewHint> views) {
        if (reference == null || policy.maximumViews() == 0 || views.isEmpty()) {
            throw unavailable();
        }
        lines.add(VIEW_HEADER);
        int firstView = lines.size();
        lines.add("viewId=" + views.getFirst().id());
        lines.add(RENDER);
        ensureFits(lines);

        var included = new ArrayList<ViewHint>();
        included.add(views.getFirst());
        for (var view : views.stream().limit(policy.maximumViews()).skip(1).toList()) {
            String id = "viewId=" + view.id();
            if (id.length() + 1 <= available(lines)) {
                lines.add(lines.size() - 1, id);
                included.add(view);
            }
        }
        for (int i = 0; i < included.size(); i++) {
            var view = included.get(i);
            String attributes = ", type=" + safe(view.type(), 40)
                    + ", subType=" + safe(view.subType(), 40) + ", title=" + safe(view.title(), 160);
            if (attributes.length() <= available(lines)) {
                lines.set(firstView + i, lines.get(firstView + i) + attributes);
            }
        }
    }

    private int available(ArrayList<String> lines) {
        return policy.maximumChars() - lines.stream().mapToInt(String::length).sum()
                - Math.max(0, lines.size() - 1);
    }

    private void ensureFits(ArrayList<String> lines) {
        if (available(lines) < 0) throw unavailable();
    }

    private void appendWhole(ArrayList<String> lines, String line) {
        if (line.length() + 1 <= available(lines)) lines.add(line);
    }

    private void appendText(ArrayList<String> lines, String label, String value, int maximum) {
        int space = available(lines) - label.length() - 1;
        if (space <= 0) return;
        String text = safe(value, Math.min(maximum, space));
        if (!text.isBlank()) lines.add(label + text);
    }

    private String safe(String value, int maximum) {
        return BoundedText.sanitizeAndLimit(value, sanitizer, maximum)
                .replaceAll("[\\p{Cntrl}\\p{Zl}\\p{Zp}]", " ")
                .replace("resultRef:", "resultRef：")
                .replace("viewId=", "viewId＝");
    }

    private IllegalArgumentException unavailable() {
        return new IllegalArgumentException("Result cannot be safely represented in an observation");
    }
}
