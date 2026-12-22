import test from 'node:test'
import assert from 'node:assert/strict'
import { categories, nearby } from '../src/api/kakaoMap.js'

const maps = { services: {
  Status: { OK: 'OK', ZERO_RESULT: 'ZERO_RESULT' },
  SortBy: { DISTANCE: 'distance' },
} }

for (const [code, name] of [['PM9', '약국'], ['HP8', '병의원']]) {
  test(name + ' 검색은 선택한 기준점에서 2km 이내 거리순으로 요청한다', async () => {
    assert.equal(categories[code], name)
    const center = {}
    const places = {
      categorySearch(category, done, options) {
        assert.equal(category, code)
        assert.deepEqual(options, { location: center, radius: 2000, sort: 'distance', size: 15 })
        done([{ id: 1 }], 'OK')
      },
    }
    assert.deepEqual(await nearby(maps, places, code, center), [{ id: 1 }])
  })
}

test('주변 검색 결과 없음과 API 오류를 구분한다', async () => {
  const respond = status => ({ categorySearch: (_, done) => done([], status) })
  assert.deepEqual(await nearby(maps, respond('ZERO_RESULT'), 'PM9', {}), [])
  await assert.rejects(nearby(maps, respond('ERROR'), 'HP8', {}), /Search failed/)
})
