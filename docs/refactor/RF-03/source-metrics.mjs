// Run from the repository root with Node.js and Git. Reads Git blobs only.
import {execFileSync} from 'node:child_process'
import assert from 'node:assert/strict'

const refs = {
  original: '2f0c2816d8834f36e895d6e330c3223337b95d10',
  RF01: '421220c276f1a04c9307533bf5101b47977462aa',
  RF02: 'b4bd2f57c01e049d8666e58c3fa24093caf631a8',
  RF03: '2110290b2c153d174b04212a56c812df367da465'
}
const git = (args,input) => execFileSync('git',args,{input,maxBuffer:64*1024*1024})
const ui = /^(?:(?:frontend|packages\/agent-ui|apps\/(?:fund-flow-app|mcp-app-sandbox))\/src\/.*\.(?:vue|ts|tsx|js|jsx|mjs|css|scss|less|html)|(?:frontend|apps\/fund-flow-app)\/index\.html|apps\/mcp-app-sandbox\/(?:proxy\.html|server\.mjs))$/
const tests = /^(?:packages\/agent-ui\/test|tests\/mcp-apps)\/(?!.*\.config\.).*\.(?:tsx?|vue|m?js)$/
const core = 'packages/agent-ui/src/core/'
const stats = {}
for (const [stage,sha] of Object.entries(refs)) {
  assert.equal(git(['rev-parse','--verify',sha+'^{commit}']).toString().trim(),sha)
  const files = git(['ls-tree','-r','-z',sha]).toString().split('\0').filter(Boolean)
    .map(row => row.split('\t')).filter(([,f]) => ui.test(f)||tests.test(f)||/\/src\/(?:main|test)\/java\/.*\.java$|(?:^|\/)pom\.xml$|^tests\/ag-ui-interop\/.*\.mjs$|^(?:packages\/agent-ui|tests\/ag-ui-interop)\/package\.json$/.test(f))
  const pack = git(['cat-file','--batch'],files.map(([meta])=>meta.split(' ')[2]+'\n').join(''))
  const blobs = new Map()
  let offset = 0
  for (const [meta,f] of files) {
    const end = pack.indexOf(10,offset)
    const [oid,kind,n] = pack.toString('utf8',offset,end).split(' ')
    assert.equal(kind,'blob')
    assert.equal(oid,meta.split(' ')[2])
    offset = end+1+Number(n)
    blobs.set(f,pack.subarray(end+1,offset++))
  }
  const measure = pred => {
    const a = {files:0, lines:0, bytes:0}
    for (const [f,b] of blobs) if (pred(f)) {
      a.files++
      a.bytes += b.length
      for (const c of b) if (c===10) a.lines++
      if (b.length && b.at(-1)!==10) a.lines++
    }
    return a
  }
  const source = f => blobs.get(f)?.toString() ?? ''
  const main = [...blobs.keys()].filter(f=>f.includes('/src/main/java/'))
  const count = name => main.filter(f=>f.endsWith('/'+name+'.java')).length
  const versions = Object.fromEntries([...source('pom.xml').matchAll(/<([\w.-]+\.version)>([^<]+)<\//g)].map(m=>[m[1],m[2]]))
  const official = f => Object.fromEntries(Object.entries(JSON.parse(source(f)||'{}').dependencies??{}).filter(([k])=>k.startsWith('@ag-ui/')||['zod','rxjs'].includes(k)))
  const mapper = count('AgentScopeAgUiEventMapper'), translator = count('AgUiEventTranslator')
  assert.equal(mapper,translator)
  assert.equal(mapper,count('StandardRuntimeEvent'))
  stats[stage] = {
    sha, modules:[...source('pom.xml').matchAll(/<module>([^<]+)<\/module>/g)].map(m=>m[1]),
    java:measure(f=>f.includes('/src/main/java/')&&f.endsWith('.java')),
    javaTest:measure(f=>f.includes('/src/test/java/')&&f.endsWith('.java')),
    frontend:measure(f=>ui.test(f)),vue:measure(f=>ui.test(f)&&f.endsWith('.vue')),
    ts:measure(f=>ui.test(f)&&/\.tsx?$/.test(f)),sdk:measure(f=>ui.test(f)&&f.startsWith('packages/agent-ui/src/')),
    frontendTest:measure(f=>tests.test(f)),interop:measure(f=>/^tests\/ag-ui-interop\/.*\.mjs$/.test(f)),
    app:measure(f=>f==='frontend/src/App.vue'),
    coreFiles:Object.fromEntries([...blobs.keys()].filter(f=>f.startsWith(core)).map(f=>[f.slice(core.length),measure(x=>x===f)])),
    request:count('AgUiRunAgentInput'), wrapper:count('StandardRuntimeEvent'),
    parser:Number(/\bclass AgUiSseParser\b/.test(source(core+'stream.ts'))),
    reducer:Number(/\bfunction reduceAgentUiEvent\b/.test(source(core+'reducer.ts'))),
    // Known chain in these four trees only. Native adapter and serialization excluded.
    secondaryConversions:mapper+translator,
    versions, sdkDeps:official('packages/agent-ui/package.json'),interopDeps:official('tests/ag-ui-interop/package.json')
  }
}
console.log(JSON.stringify(stats,null,2))
