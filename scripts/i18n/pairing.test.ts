import assert from 'node:assert/strict'
import { spawnSync } from 'node:child_process'
import { existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { dirname, join, resolve } from 'node:path'
import { test } from 'node:test'
import { fileURLToPath } from 'node:url'

const CLI = resolve(dirname(fileURLToPath(import.meta.url)), 'verify-translation-pairing.ts')

const ALPHA_EN = [
  '# Alpha',
  '',
  'English | [中文](a.zh.md)',
  '',
  'Intro paragraph about alpha.',
  '',
  '## Usage',
  '',
  '- one',
  '- two',
  '',
  '| key | value |',
  '| --- | --- |',
  '| `launch` | sets the speed |',
  '',
  '```bash',
  'echo hi',
  '```',
  '',
  'See [the beta page](b.md).',
  '',
].join('\n')

const ALPHA_ZH = [
  '# 甲',
  '',
  '[English](a.md) | 中文',
  '',
  '关于甲的引言。',
  '',
  '## 用法',
  '',
  '- 一',
  '- 二',
  '',
  '| 键 | 值 |',
  '| --- | --- |',
  '| `launch` | 设置速度 |',
  '',
  '```bash',
  'echo hi',
  '```',
  '',
  '见 [乙页](b.zh.md)。',
  '',
].join('\n')

const BETA_EN = ['# Beta', '', 'English | [中文](b.zh.md)', '', 'Beta body.', ''].join('\n')
const BETA_ZH = ['# 乙', '', '[English](b.md) | 中文', '', '乙正文。', ''].join('\n')

interface Repo {
  root: string
  run: (...args: string[]) => { code: number; out: string; err: string }
  read: (path: string) => string
  write: (path: string, text: string) => void
  git: (...args: string[]) => { code: number; out: string; err: string }
}

function makeRepo(files: Record<string, string>, excluded: { path: string; reason: string }[] = []): Repo {
  const root = mkdtempSync(join(tmpdir(), 'i18n-gate-'))
  put(root, 'scripts/i18n/manifest.json', `${JSON.stringify({ excluded }, null, 2)}\n`)
  for (const [path, text] of Object.entries(files)) put(root, path, text)

  const run = (...args: string[]) => {
    const result = spawnSync(process.execPath, [CLI, ...args], { cwd: root, encoding: 'utf8' })
    return { code: result.status ?? -1, out: result.stdout, err: result.stderr }
  }
  const git = (...args: string[]) => {
    const result = spawnSync('git', args, { cwd: root, encoding: 'utf8' })
    return { code: result.status ?? -1, out: result.stdout, err: result.stderr }
  }
  return {
    root,
    run,
    git,
    read: (path: string) => readFileSync(join(root, path), 'utf8'),
    write: (path: string, text: string) => put(root, path, text),
  }
}

function put(root: string, path: string, text: string): void {
  const full = join(root, path)
  mkdirSync(dirname(full), { recursive: true })
  writeFileSync(full, text)
}

function pairRepo(extra: Record<string, string> = {}, excluded: { path: string; reason: string }[] = []): Repo {
  const repo = makeRepo(
    {
      'docs/a.md': ALPHA_EN,
      'docs/a.zh.md': ALPHA_ZH,
      'docs/b.md': BETA_EN,
      'docs/b.zh.md': BETA_ZH,
      ...extra,
    },
    excluded,
  )
  const written = repo.run('--write', 'docs/a', 'docs/b')
  assert.equal(written.code, 0, written.err)
  return repo
}

test('a source without a counterpart fails the corpus run and is reported as missing', () => {
  const repo = pairRepo()
  rmSync(join(repo.root, 'docs/a.zh.md'))
  const result = repo.run()
  assert.equal(result.code, 1)
  assert.match(result.err, /docs\/a\.md: incomplete pair — missing docs\/a\.zh\.md/)
})

test('a half pair is caught from the surviving record', () => {
  const repo = pairRepo()
  rmSync(join(repo.root, 'docs/a.md'))
  const result = repo.run()
  assert.equal(result.code, 1)
  assert.match(result.err, /incomplete pair — missing docs\/a\.md/)
})

test('editing one side fails and names the section and the edited side', () => {
  const repo = pairRepo()
  repo.write('docs/a.zh.md', ALPHA_ZH.replace('见 [乙页](b.zh.md)。', '见乙页 [b.zh.md](b.zh.md)。'))
  const result = repo.run()
  assert.equal(result.code, 1)
  assert.match(result.err, /out of sync — section \/alpha\/usage changed since confirmation \(zh\)/)
  assert.match(result.err, /bring the other side along, then re-record/)
})

test('two branches editing different sections merge their records without a conflict', () => {
  const repo = pairRepo()
  repo.git('init', '-b', 'main')
  repo.git('config', 'user.email', 'gate@example.com')
  repo.git('config', 'user.name', 'gate')
  repo.git('add', '-A')
  assert.equal(repo.git('commit', '-m', 'base').code, 0)

  repo.git('checkout', '-b', 'left')
  repo.write('docs/a.zh.md', repo.read('docs/a.zh.md').replace('关于甲的引言。', '关于甲的引言，已更新。'))
  assert.equal(repo.run('--write', 'docs/a').code, 0)
  repo.git('add', '-A')
  assert.equal(repo.git('commit', '-m', 'intro').code, 0)

  repo.git('checkout', 'main')
  repo.git('checkout', '-b', 'right')
  repo.write('docs/a.zh.md', repo.read('docs/a.zh.md').replace('- 二', '- 两'))
  assert.equal(repo.run('--write', 'docs/a').code, 0)
  repo.git('add', '-A')
  assert.equal(repo.git('commit', '-m', 'usage').code, 0)

  repo.git('checkout', 'main')
  repo.git('merge', '--no-edit', 'left')
  const merged = repo.git('merge', '--no-edit', 'right')
  assert.equal(merged.code, 0, `${merged.out}\n${merged.err}`)
  assert.equal(repo.run().code, 0)
})

test('a link with the wrong locale fails with the line and the expected target', () => {
  const repo = pairRepo()
  repo.write('docs/a.zh.md', ALPHA_ZH.replace('[乙页](b.zh.md)', '[乙页](b.md)'))
  const result = repo.run()
  assert.equal(result.code, 1)
  assert.match(result.err, /docs\/a\.zh\.md:20: link target "b\.md" uses the wrong locale; expected "b\.zh\.md"/)
})

test('fixing only the link locale leaves the recorded hashes untouched', () => {
  const repo = pairRepo()
  const record = repo.read('docs/a.i18n.yaml')
  repo.write('docs/a.zh.md', ALPHA_ZH.replace('[乙页](b.zh.md)', '[乙页](b.md)'))
  repo.write('docs/a.zh.md', ALPHA_ZH.replace('[乙页](b.zh.md)', '[乙页](b.zh.md)'))
  assert.equal(repo.run().code, 0)
  assert.equal(repo.read('docs/a.i18n.yaml'), record)
})

test('a record with correct hashes but a non-canonical shape fails', () => {
  const repo = pairRepo()
  const record = repo.read('docs/a.i18n.yaml')
  repo.write('docs/a.i18n.yaml', record.replace('\n/alpha:', '\n\n/alpha:'))
  const result = repo.run()
  assert.equal(result.code, 1)
  assert.match(result.err, /non-canonical record/)
})

test('generated regions must match outside localized link paths', () => {
  const en = `${ALPHA_EN}\n${'<!-- BEGIN GENERATED demo -->'}\n| id | link |\n| --- | --- |\n| a | [beta](b.md) |\n${'<!-- END GENERATED demo -->'}\n`
  const zh = `${ALPHA_ZH}\n${'<!-- BEGIN GENERATED demo -->'}\n| id | link |\n| --- | --- |\n| a | [beta](b.zh.md) |\n${'<!-- END GENERATED demo -->'}\n`
  const repo = pairRepo({ 'docs/a.md': en, 'docs/a.zh.md': zh })
  assert.equal(repo.run().code, 0, repo.run().err)

  repo.write('docs/a.zh.md', zh.replace('| a |', '| b |'))
  const result = repo.run()
  assert.equal(result.code, 1)
  assert.match(result.err, /generated region "demo" differs from docs\/a\.md/)
})

test('malformed generated-region markers are rejected, never repaired', () => {
  const repo = pairRepo()
  repo.write('docs/a.md', `${ALPHA_EN}\n<!-- BEGIN GENERATED demo -->\nno end\n`)
  repo.write('docs/a.zh.md', `${ALPHA_ZH}\n<!-- BEGIN GENERATED demo -->\n没有结尾\n`)
  const result = repo.run()
  assert.equal(result.code, 1)
  assert.match(result.err, /has no END marker/)
})

test('an excluded document that gains a counterpart fails', () => {
  const repo = pairRepo(
    { 'docs/frozen.md': '# Frozen\n', 'docs/frozen.zh.md': '# 冻结\n' },
    [{ path: 'docs/frozen.md', reason: 'frozen snapshot' }],
  )
  const result = repo.run()
  assert.equal(result.code, 1)
  assert.match(result.err, /docs\/frozen\.zh\.md: excluded document must not carry a counterpart/)
})

test('an excluded document without a counterpart is not a violation', () => {
  const repo = pairRepo({ 'docs/frozen.md': '# Frozen\n' }, [{ path: 'docs/frozen.md', reason: 'frozen snapshot' }])
  assert.equal(repo.run().code, 0, repo.run().err)
})

test('the language switcher is required right after the H1 and is the only cross-locale link', () => {
  const missing = pairRepo()
  missing.write('docs/a.zh.md', ALPHA_ZH.replace('[English](a.md) | 中文\n\n', ''))
  const missingResult = missing.run()
  assert.equal(missingResult.code, 1)
  assert.match(missingResult.err, /missing language switcher after the H1; expected "\[English\]\(a\.md\) \| 中文"/)

  const wrong = pairRepo()
  wrong.write('docs/a.zh.md', ALPHA_ZH.replace('[English](a.md)', '[English](b.md)'))
  assert.match(wrong.run().err, /language switcher reads "\[English\]\(b\.md\) \| 中文"/)

  const second = pairRepo()
  second.write('docs/a.zh.md', ALPHA_ZH.replace('见 [乙页](b.zh.md)。', '见 [乙页](b.zh.md) 与 [英文甲](a.md)。'))
  assert.match(second.run().err, /only legal cross-locale link; found 2/)
})

test('a link whose target is missing is reported on the side that authored it', () => {
  const enSide = pairRepo()
  enSide.write('docs/a.md', ALPHA_EN.replace('See [the beta page](b.md).', 'See [the beta page](gone.md).'))
  assert.match(enSide.run().err, /docs\/a\.md:\d+: link target "gone\.md" does not exist/)

  const zhSide = pairRepo()
  zhSide.write('docs/a.zh.md', ALPHA_ZH.replace('见 [乙页](b.zh.md)。', '见 [乙页](gone.zh.md)。'))
  assert.match(zhSide.run().err, /docs\/a\.zh\.md:\d+: link target "gone\.zh\.md" does not exist/)
})

test('a link count mismatch names the side that carries more links', () => {
  const fewerInZh = pairRepo()
  fewerInZh.write('docs/a.zh.md', ALPHA_ZH.replace('见 [乙页](b.zh.md)。', '见乙页。'))
  const fewerResult = fewerInZh.run()
  assert.equal(fewerResult.code, 1)
  assert.match(
    fewerResult.err,
    /link target count differs: docs\/a\.md has 1, docs\/a\.zh\.md has 0; docs\/a\.md has 1 more/,
  )

  const moreInZh = pairRepo()
  moreInZh.write('docs/a.zh.md', ALPHA_ZH.replace('见 [乙页](b.zh.md)。', '见 [乙页](b.zh.md) 与 [乙页](b.zh.md)。'))
  const moreResult = moreInZh.run()
  assert.equal(moreResult.code, 1)
  assert.match(
    moreResult.err,
    /link target count differs: docs\/a\.zh\.md has 2, docs\/a\.md has 1; docs\/a\.zh\.md has 1 more/,
  )
})

test('a heading count mismatch names both sides', () => {
  const repo = pairRepo()
  repo.write('docs/a.zh.md', ALPHA_ZH.replace('## 用法', '## 用法\n\n### 多出来的一节'))
  const result = repo.run()
  assert.equal(result.code, 1)
  assert.match(result.err, /heading count 3 differs from docs\/a\.md \(2\)/)
})

test('--list never fails and still reports the missing pairs', () => {
  const repo = pairRepo()
  rmSync(join(repo.root, 'docs/b.zh.md'))
  const result = repo.run('--list')
  assert.equal(result.code, 0)
  assert.match(result.out, /missing\s+docs\/b\.md/)
  // Deleting the counterpart leaves docs/a.zh.md's link to it dead.
  assert.match(result.out, /link-target\s+docs\/a\.md/)
})

test('misuse exits 2: unknown pair, excluded pair, --write without counterparts', () => {
  const repo = pairRepo({ 'docs/frozen.md': '# Frozen\n' }, [{ path: 'docs/frozen.md', reason: 'frozen' }])
  assert.equal(repo.run('docs/missing').code, 2)
  assert.equal(repo.run('--write', 'docs/frozen').code, 2)

  rmSync(join(repo.root, 'docs/a.zh.md'))
  const incomplete = repo.run('--write', 'docs/a')
  assert.equal(incomplete.code, 2)
  assert.equal(existsSync(join(repo.root, 'docs/a.i18n.yaml')), true)
})

test('re-recording an unchanged pair writes nothing', () => {
  const repo = pairRepo()
  const before = repo.read('docs/a.i18n.yaml')
  const result = repo.run('--write', 'docs/a')
  assert.equal(result.code, 0)
  assert.match(result.out, /unchanged\s+docs\/a\.i18n\.yaml/)
  assert.equal(repo.read('docs/a.i18n.yaml'), before)
})

test('a named run says it never substitutes for the corpus-wide check', () => {
  const repo = pairRepo()
  const result = repo.run('docs/a')
  assert.equal(result.code, 0)
  assert.match(result.out, /1 named pair\(s\) checked; a named run never substitutes for the corpus-wide check/)
})
