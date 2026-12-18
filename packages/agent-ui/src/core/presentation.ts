import type {SafeToolResult, SurfaceComponent, SurfaceValidationIssue, UiSurface} from './types.ts'

const PROFILE = 'ac.rich-ui'
const PROFILE_VERSION = '1.0'
const PROFILE_VERSION_NEXT = '1.1'
const MAX_COMPONENTS = 10

export function validateSurface(value: unknown, threadId?: string, runId?: string): UiSurface | null {
    if (!isObject(value)) return null
    const surfaceId = stringValue(value.surfaceId)
    if (!surfaceId) return null
    const profile = stringValue(value.profile) ?? ''
    const profileVersion = stringValue(value.profileVersion) ?? ''
    const dataRef = stringValue(value.dataRef) ?? ''
    const componentValues = Array.isArray(value.components) ? value.components : []
    const surfaceKeysValid = hasOnlyKeys(value, ['profile', 'profileVersion', 'surfaceId', 'dataRef', 'components', 'revision'])
    const components = componentValues.slice(0, MAX_COMPONENTS)
        .map(parseComponent).filter((item): item is SurfaceComponent => item !== null)
    let issue: SurfaceValidationIssue | undefined
    if (profile !== PROFILE) {
        issue = {code: 'UNKNOWN_PROFILE', message: `Unsupported UI profile: ${profile || 'missing'}`}
    } else if (profileVersion !== PROFILE_VERSION && profileVersion !== PROFILE_VERSION_NEXT) {
        issue = {
            code: 'UNSUPPORTED_PROFILE_VERSION',
            message: `Unsupported ${PROFILE} version: ${profileVersion || 'missing'}`,
        }
    } else if (!surfaceKeysValid || !validId(surfaceId) || !validId(dataRef) || components.length === 0
        || components.length !== componentValues.length
        || (profileVersion === PROFILE_VERSION_NEXT
            && (!Number.isInteger(value.revision) || (value.revision as number) < 1))
        || (profileVersion === PROFILE_VERSION && hasOwn(value, 'revision'))
        || components.some((component) => !validKnownComponent(component, profileVersion))) {
        issue = {code: 'INVALID_SURFACE', message: 'The UI surface does not match the ac.rich-ui schema'}
    }
    return {
        profile,
        profileVersion,
        surfaceId,
        dataRef,
        components,
        revision: profileVersion === PROFILE_VERSION_NEXT ? value.revision as number : undefined,
        threadId,
        runId,
        validationIssue: issue,
    }
}

export function safeToolResult(content: string | undefined): SafeToolResult {
    if (!content) return {}
    try {
        const parsed: unknown = JSON.parse(content)
        if (!isObject(parsed)) return {summary: 'Tool completed'}
        return {
            kind: stringValue(parsed.kind),
            summary: bounded(stringValue(parsed.summary) ?? 'Tool completed', 2_000),
            resultRef: bounded(stringValue(parsed.resultRef) ?? '', 512) || undefined,
        }
    } catch {
        // Native tool output can contain sensitive/full data. Never retain it in the UI state.
        return {summary: 'Tool completed'}
    }
}

function parseComponent(value: unknown): SurfaceComponent | null {
    if (!isObject(value)) return null
    const id = stringValue(value.id)
    const type = stringValue(value.type)
    if (!hasOnlyKeys(value, ['id', 'type', 'props'])
        || !validId(id) || !validId(type) || !isObject(value.props)) return null
    return {id, type, props: {...value.props}}
}

function validKnownComponent(component: SurfaceComponent, version: string): boolean {
    const {type, props} = component
    if (!['Chart', 'Table', 'Timeline', 'RelationGraph'].includes(type)) {
        if (version !== PROFILE_VERSION_NEXT) return false
        return validPhaseTwoComponent(component)
    }
    if (!hasOnlyKeys(props, ['subType', 'title', 'description', 'encoding', 'options', 'drillDown'])
        || !optionalString(props.title, 200)
        || !optionalString(props.description, 2_000)
        || !isObject(props.encoding)
        || !validDrillDown(props.drillDown)) return false

    if (type === 'Chart') {
        return typeof props.subType === 'string'
            && ['bar', 'line', 'area', 'pie', 'scatter'].includes(props.subType)
            && validFieldMap(props.encoding, ['category', 'value'], ['category', 'value'])
            && validOptions(props.options, {
                orientation: ['vertical', 'horizontal'], order: ['none', 'asc', 'desc'],
                limit: [1, 1_000], showLegend: 'boolean', showLabels: 'boolean',
            })
    }
    if (type === 'Table') {
        const columns = props.encoding.columns
        return (props.subType === undefined || props.subType === 'standard')
            && hasOnlyKeys(props.encoding, ['columns'])
            && (columns === undefined || (Array.isArray(columns) && columns.length >= 1 && columns.length <= 50
                && columns.every((column) => isObject(column)
                    && hasOnlyKeys(column, ['field', 'label'])
                    && validField(column.field) && validString(column.label, 100))))
            && validOptions(props.options, {limit: [1, 1_000], sort: 'field', order: ['asc', 'desc']})
    }
    if (type === 'Timeline') {
        return props.subType === 'vertical'
            && validFieldMap(props.encoding, ['time', 'title', 'description', 'group'], ['time', 'title'])
            && validOptions(props.options, {limit: [1, 500], order: ['asc', 'desc'], group: 'boolean'})
    }
    return props.subType === 'network'
        && validFieldMap(props.encoding, ['source', 'target', 'label', 'sourceLabel'], ['source', 'target'])
        && validOptions(props.options, {limit: [1, 1_000], showLabels: 'boolean'})
}

function validPhaseTwoComponent(component: SurfaceComponent): boolean {
    const {type, props} = component
    if (!hasOnlyKeys(props, ['subType', 'title', 'description', 'encoding', 'options', 'drillDown'])
        || !optionalString(props.title, 200) || !optionalString(props.description, 2_000)
        || !isObject(props.encoding) || !validDrillDown(props.drillDown)) return false
    const shapes: Record<string, {subType: string; allowed: string[]; required: string[];
        limit: number; flag?: string}> = {
        Metric: {subType: 'single', allowed: ['label', 'value', 'unit', 'change'], required: ['label', 'value'], limit: 12, flag: 'showChange'},
        EntityCard: {subType: 'standard', allowed: ['id', 'name', 'kind', 'summary'], required: ['id', 'name'], limit: 50, flag: 'showSummary'},
        Tree: {subType: 'hierarchy', allowed: ['id', 'parentId', 'label', 'hasChildren'], required: ['id', 'parentId', 'label'], limit: 500},
        Heatmap: {subType: 'matrix', allowed: ['x', 'y', 'value'], required: ['x', 'y', 'value'], limit: 1000, flag: 'showLabels'},
        RelationshipPath: {subType: 'ordered', allowed: ['step', 'source', 'target', 'label'], required: ['step', 'source', 'target'], limit: 30, flag: 'showLabels'},
        EvidenceChain: {subType: 'ordered', allowed: ['step', 'id', 'title', 'source', 'summary', 'evidenceRef'], required: ['step', 'id', 'title', 'source'], limit: 50, flag: 'showSource'},
    }
    const shape = shapes[type]
    if (!shape || props.subType !== shape.subType
        || !validFieldMap(props.encoding, shape.allowed, shape.required)) return false
    const rules: Record<string, OptionRule> = {limit: [1, shape.limit]}
    if (shape.flag) rules[shape.flag] = 'boolean'
    return validOptions(props.options, rules)
}

type OptionRule = readonly string[] | readonly [number, number] | 'boolean' | 'field'

function validOptions(value: unknown, rules: Record<string, OptionRule>): boolean {
    if (value === undefined) return true
    if (!isObject(value) || !hasOnlyKeys(value, Object.keys(rules))) return false
    return Object.entries(value).every(([key, item]) => {
        const rule = rules[key]
        if (rule === 'boolean') return typeof item === 'boolean'
        if (rule === 'field') return validField(item)
        if (typeof rule[0] === 'number') {
            const [minimum, maximum] = rule as readonly [number, number]
            return typeof item === 'number' && Number.isInteger(item) && item >= minimum && item <= maximum
        }
        return typeof item === 'string' && (rule as readonly string[]).includes(item)
    })
}

function validFieldMap(
    value: Record<string, unknown>,
    allowed: string[],
    required: string[],
): boolean {
    return hasOnlyKeys(value, allowed)
        && required.every((key) => validField(value[key]))
        && Object.values(value).every((item) => validField(item))
}

function validDrillDown(value: unknown): boolean {
    if (value === undefined) return true
    return isObject(value)
        && hasOnlyKeys(value, ['enabled', 'dimension', 'label', 'promptTemplate'])
        && value.enabled === true
        && validField(value.dimension)
        && optionalString(value.label, 100)
        && validString(value.promptTemplate, 2_000)
}

function hasOnlyKeys(value: Record<string, unknown>, allowed: string[]): boolean {
    return Object.keys(value).every((key) => allowed.includes(key))
}

function hasOwn(value: Record<string, unknown>, key: string): boolean {
    return Object.prototype.hasOwnProperty.call(value, key)
}

function validId(value: unknown): value is string { return validString(value, 200) }
function validField(value: unknown): value is string { return validString(value, 200) }
function validString(value: unknown, max: number): value is string {
    return typeof value === 'string' && value.length >= 1 && value.length <= max
}
function optionalString(value: unknown, max: number): boolean {
    return value === undefined || (typeof value === 'string' && value.length <= max)
}

function bounded(value: string, limit: number) { return value.length <= limit ? value : value.slice(0, limit) }
function stringValue(value: unknown) { return typeof value === 'string' ? value : undefined }
function isObject(value: unknown): value is Record<string, unknown> {
    return value !== null && typeof value === 'object' && !Array.isArray(value)
}

export function updateSurface(current: UiSurface, patch: Record<string, unknown>): UiSurface | null {
    if (!hasOnlyKeys(patch, ['profile', 'profileVersion', 'surfaceId', 'dataRef', 'components', 'revision'])
        || patch.profile !== current.profile || patch.profileVersion !== current.profileVersion
        || (!hasOwn(patch, 'dataRef') && !hasOwn(patch, 'components'))
        || (current.profileVersion === PROFILE_VERSION_NEXT && patch.revision !== (current.revision ?? 0) + 1)) return null
    const updated = validateSurface({
        profile: current.profile, profileVersion: current.profileVersion, surfaceId: current.surfaceId,
        dataRef: hasOwn(patch, 'dataRef') ? patch.dataRef : current.dataRef,
        components: hasOwn(patch, 'components') ? patch.components : current.components,
        ...(current.profileVersion === PROFILE_VERSION_NEXT ? {revision: patch.revision} : {}),
    }, current.threadId, current.runId)
    return updated?.validationIssue ? null : updated
}
