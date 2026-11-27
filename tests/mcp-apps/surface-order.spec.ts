import {test, expect} from '@playwright/test'

test('keeps Surfaces and text in SSE arrival order', async ({page}) => {
  await page.route(url => url.pathname.startsWith('/api/results/result-surface-'), route => {
    const resultRef = new URL(route.request().url()).pathname.split('/').at(-1)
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
      {type: 'TEXT_MESSAGE_CONTENT', messageId, delta: 'Last text'},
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
    .toHaveText([/result-surface-first/, 'First text', /result-surface-second/, 'Last text'])
})
