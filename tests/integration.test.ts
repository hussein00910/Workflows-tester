import { readdirSync, readFileSync } from 'node:fs'
import { join } from 'node:path'
import { describe, expect, it } from 'vitest'
import { runValidation } from '../src/validation/runValidation'

const FIXTURES_DIR = join(__dirname, 'fixtures')

describe('runValidation integration', () => {
  const fixtureFiles = readdirSync(FIXTURES_DIR).sort()

  it('has the expected fixture set', () => {
    expect(fixtureFiles).toEqual([
      'cyclic-no-exit.json',
      'dangling-connection.json',
      'disconnected-node.json',
      'duplicate-names.json',
      'malformed.txt',
      'missing-trigger.json',
      'valid-simple.json',
      'valid-with-loop.json',
    ])
  })

  for (const fileName of fixtureFiles) {
    it(`matches the expected verdict and issue ids for ${fileName}`, () => {
      const text = readFileSync(join(FIXTURES_DIR, fileName), 'utf-8')
      const report = runValidation(text)
      expect({ verdict: report.verdict, issueIds: report.issues.map((i) => i.id).sort() }).toMatchSnapshot()
    })
  }
})
