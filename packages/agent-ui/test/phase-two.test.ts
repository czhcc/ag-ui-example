import test from 'node:test'
import assert from 'node:assert/strict'
import {validateSurface} from '../src/core/presentation.ts'
import {agentFixture, custom, text} from './support/agent-fixture.ts'

const surface = (revision: number, dataRef: string) => ({
    profile: 'ac.rich-ui', profileVersion: '1.1', surfaceId: 'surface-1', revision, dataRef,
    components: [{id: 'metric-1', type: 'Metric', props: {
        subType: 'single', encoding: {label: 'label', value: 'value'}, options: {limit: 12},
    }}],
})

test('metric encoding rejects explicit null and accepts omitted optional fields', () => {
    const invalid = surface(1, 'result-1')
    Object.assign(invalid.components[0].props.encoding, {change: null})
    assert.equal(validateSurface(invalid)?.validationIssue?.code, 'INVALID_SURFACE')
    assert.equal(validateSurface(surface(1, 'result-2'))?.validationIssue, undefined)
})

test('only the creating run and next revision may update a surface', async () => {
    const {host} = agentFixture([
        [custom('ac.rich-ui.surface.create', surface(1, 'result-1')), custom('ui.surface.create', surface(1, 'duplicate')),
            custom('ac.rich-ui.surface.update', surface(2, 'result-2')), custom('ui.surface.update', surface(2, 'stale'))],
        [custom('ac.rich-ui.surface.update', surface(3, 'wrong-run'))],
    ])
    await host.send('one')
    assert.equal(host.surfaces.value.length, 1)
    assert.equal(host.surfaces.value[0].revision, 2)
    assert.equal(host.surfaces.value[0].dataRef, 'result-2')
    await host.send('two')
    assert.equal(host.surfaces.value[0].dataRef, 'result-2')
})

for (const surfaceFirst of [true, false]) {
    test(surfaceFirst ? 'keeps a pre-text surface in the assistant message' : 'keeps a surface after existing text', async () => {
        const [start, first, end] = text('first')
        const create = custom('ui.surface.create', surface(1, 'result-1'))
        const {host} = agentFixture([[
            ...(surfaceFirst ? [create] : []), start, first, ...(!surfaceFirst ? [create] : []),
            custom('ac.rich-ui.surface.create', {...surface(1, 'result-2'), surfaceId: 'surface-2'}),
            {...first, delta: 'last'}, end,
        ]])
        await host.send('question')
        const messages = host.richMessages.value.filter(m => m.role === 'assistant')
        assert.equal(messages.length, 1)
        assert.equal(messages[0].streaming, false)
        const parts = messages[0].parts.flatMap(part => part.kind === 'ui' ? [part.surfaceId]
            : part.kind === 'text' && part.text ? [part.text] : [])
        assert.deepEqual(parts, surfaceFirst ? ['surface-1', 'first', 'surface-2', 'last']
            : ['first', 'surface-1', 'surface-2', 'last'])
    })
}
