import {test, expect} from '@playwright/test'

test('keeps Surfaces and text in SSE arrival order', async ({page}) => {
  const resultReads = new Map<string, number>()
  await page.route(url => url.pathname.startsWith('/api/results/result-surface-'), route => {
    const resultRef = new URL(route.request().url()).pathname.split('/').at(-1)!
    resultReads.set(resultRef, (resultReads.get(resultRef) ?? 0) + 1)
    return route.fulfill({json: {resultRef, specVersion: '1.1', data: [{city: resultRef}]}})
  })
  await page.route('**/api/agent', route => {
    const {threadId, runId} = route.request().postDataJSON()
    const messageId = runId + ':assistant'
    const surface = (surfaceId: string) => ({type: 'CUSTOM', name: 'ui.surface.create', value: {
      profile: 'ac.rich-ui', profileVersion: '1.0', surfaceId, dataRef: 'result-' + surfaceId,
      components: [{id: 'table', type: 'Table', props: {subType: 'standard',
        encoding: {columns: [{field: 'city', label: 'City'}]}}}],
    }})
    const events = [
      {type: 'RUN_STARTED', threadId, runId},
      surface('surface-first'),
      {type: 'TEXT_MESSAGE_START', messageId, role: 'assistant'},
      {type: 'TEXT_MESSAGE_CONTENT', messageId, delta: 'First text'},
      surface('surface-second'),
      ...Array.from({length: 24}, (_, index) => ({type: 'TEXT_MESSAGE_CONTENT', messageId,
        delta: index === 0 ? 'Last text' : ' continued'})),
      {type: 'TEXT_MESSAGE_END', messageId},
      {type: 'RUN_FINISHED', threadId, runId},
    ]
    return route.fulfill({contentType: 'text/event-stream',
      body: events.map(event => 'data: ' + JSON.stringify(event) + '\n\n').join('')})
  })

  await page.goto('/')
  await page.getByRole('textbox').fill('Show two demo surfaces')
  await page.getByRole('button', {name: '发送', exact: true}).click()
  const message = page.locator('.message.assistant').last()
  await expect(message.locator('.agent-ui-surface')).toHaveCount(2)
  await expect(message.locator('.agent-ui-surface td')).toHaveText(['result-surface-first', 'result-surface-second'])
  await expect(message.locator('.message-body > .agent-ui-surface, .message-body > .text-part').filter({hasText: /\S/}))
    .toHaveText([/result-surface-first/, 'First text', /result-surface-second/, 'Last text' + ' continued'.repeat(23)])
  await expect(message).toHaveAttribute('data-run-status', 'finished')
  expect(Object.fromEntries(resultReads)).toEqual({'result-surface-first': 1, 'result-surface-second': 1})
})

test('displays a cancelled run without marking it as success or failure', async ({page}) => {
  await page.route('**/api/agent', route => {
    const {threadId, runId} = route.request().postDataJSON()
    const messageId = 'fixture-assistant'
    const frames = [
      {type: 'RUN_STARTED', threadId, runId},
      {type: 'TEXT_MESSAGE_START', messageId, role: 'assistant'},
      {type: 'TEXT_MESSAGE_CONTENT', messageId, delta: 'Partial demo answer'},
      {type: 'TEXT_MESSAGE_END', messageId},
      {type: 'RUN_FINISHED', threadId, runId, outcome: {type: 'cancelled'}},
    ]
    return route.fulfill({contentType: 'text/event-stream',
      body: frames.map(frame => 'data: ' + JSON.stringify(frame) + '\n\n').join('')})
  })

  await page.goto('/')
  await page.getByRole('textbox').fill('Partial demo answer')
  await page.getByRole('button', {name: '发送', exact: true}).click()
  const reply = page.locator('.message.assistant').last()
  await expect(reply.locator('.text-part')).toHaveText('Partial demo answer')
  await expect(reply.locator('.text-part.failed')).toHaveCount(0)
  await expect(reply.locator('.cursor')).toHaveCount(0)
  await reply.getByRole('button', {name: '日志', exact: true}).click()
  const log = page.getByRole('dialog', {name: '执行日志'})
  await expect(log.getByText('本轮已取消', {exact: true})).toBeVisible()
  await expect(log.getByText('本轮执行结束', {exact: true})).toHaveCount(0)
})

test('legacy run log presents authorized result references and safe summaries', async ({page}) => {
  const canary = 'SYNTHETIC_PRIVATE_RESULT'
  const browserLogs: string[] = []
  page.on('console', message => browserLogs.push(message.text()))
  await page.route('**/api/agent', route => {
    const {threadId, runId} = route.request().postDataJSON()
    const toolCallId = 'log-tool'
    const frames = [
      {type: 'RUN_STARTED', threadId, runId},
      {type: 'TOOL_CALL_START', toolCallId, toolCallName: 'local_demo'},
      {type: 'TOOL_CALL_ARGS', toolCallId, delta: '{}'},
      {type: 'TOOL_CALL_END', toolCallId},
      {type: 'TOOL_CALL_RESULT', messageId: 'safe-tool-message', toolCallId, role: 'tool',
        content: JSON.stringify({kind: 'RICH_RESULT', summary: 'Authorized summary', resultRef: 'result_log_demo',
          rawData: {value: canary}})},
      {type: 'RUN_FINISHED', threadId, runId},
    ]
    return route.fulfill({contentType: 'text/event-stream',
      body: frames.map(frame => 'data: ' + JSON.stringify(frame) + '\n\n').join('')})
  })

  await page.goto('/')
  await page.getByRole('textbox').fill('Show the safe result log')
  await page.getByRole('button', {name: '发送', exact: true}).click()
  await page.locator('.message.assistant').last().getByRole('button', {name: '日志', exact: true}).click()
  const log = page.getByRole('dialog', {name: '执行日志'})
  const result = log.getByText('local_demo 返回', {exact: true})
  await expect(result).toBeVisible()
  await result.click()
  await expect(log.getByText('Authorized summary', {exact: false})).toBeVisible()
  await expect(log.getByText('result_log_demo', {exact: false})).toBeVisible()
  await expect(page.getByText(canary, {exact: false})).toHaveCount(0)
  expect(browserLogs.some(message => message.includes(canary))).toBe(false)
})
