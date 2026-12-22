import { beforeEach, test } from 'node:test'
import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { reactive } from 'vue'
import { createPinia, setActivePinia } from 'pinia'

// 네트워크와 인증만 대체하고 실제 Pinia 스토어의 계정 전환 동작을 검사합니다.
const moduleUrl = text => `data:text/javascript;base64,${Buffer.from(text).toString('base64')}`
const authUrl = moduleUrl('export const useAuthStore = () => globalThis.savedTest.auth')
const apiUrl = moduleUrl(`
  export const getSavedCombinations = () => globalThis.savedTest.list()
  export const createSavedCombination = body => globalThis.savedTest.save(body)
  export const deleteSavedCombination = id => globalThis.savedTest.remove(id)
`)
let source = await readFile(new URL('../src/stores/useSavedStore.js', import.meta.url), 'utf8')
for (const [from, to] of [
  ['pinia', import.meta.resolve('pinia')], ['vue', import.meta.resolve('vue')],
  ['@/stores/useAuthStore', authUrl], ['@/api/savedApi', apiUrl],
]) source = source.replace(`'${from}'`, JSON.stringify(to))
const { useSavedStore } = await import(moduleUrl(source))
const settle = () => new Promise(resolve => setImmediate(resolve))
const deferred = () => {
  let resolve
  const promise = new Promise(done => { resolve = done })
  return { promise, resolve }
}

beforeEach(() => {
  setActivePinia(createPinia())
  globalThis.savedTest = {
    auth: reactive({ member: null, get isLoggedIn() { return this.member !== null } }),
    list: async () => [], save: async () => {}, remove: async () => {},
  }
})

test('비회원 저장을 API 호출 전에 차단한다', async () => {
  savedTest.save = () => assert.fail('비회원 저장 요청')
  const store = useSavedStore()
  assert.equal(await store.addRecord([{ id: 'drug' }]), 'unauthorized')
  assert.deepEqual(store.records, [])
})

test('A 로그아웃 후 B 계정에는 B의 기록만 보인다', async () => {
  const store = useSavedStore()
  savedTest.list = async () => [{ id: 'A-record' }]
  savedTest.auth.member = { memberId: 1 }
  await settle()
  assert.equal(store.records[0].id, 'A-record')
  savedTest.auth.member = null
  assert.deepEqual(store.records, [])
  savedTest.list = async () => [{ id: 'B-record' }]
  savedTest.auth.member = { memberId: 2 }
  await settle()
  assert.equal(store.records[0].id, 'B-record')
})

test('계정 변경 뒤 도착한 이전 계정의 목록 응답을 무시한다', async () => {
  const pending = deferred()
  const store = useSavedStore()
  savedTest.list = () => pending.promise
  savedTest.auth.member = { memberId: 1 }
  savedTest.list = async () => [{ id: 'B-record' }]
  savedTest.auth.member = { memberId: 2 }
  await settle()
  pending.resolve([{ id: 'A-record' }])
  await settle()
  assert.equal(store.records[0].id, 'B-record')
})

test('이전 계정의 저장 완료 응답을 새 계정에 반영하지 않는다', async () => {
  const pending = deferred()
  const store = useSavedStore()
  savedTest.auth.member = { memberId: 1 }
  await settle()
  savedTest.save = () => pending.promise
  const saving = store.addRecord([{ id: 'drug' }])
  savedTest.auth.member = { memberId: 2 }
  pending.resolve({ id: 'A-record' })
  assert.equal(await saving, 'cancelled')
  assert.deepEqual(store.records, [])
})

test('세션 만료 시 목록과 로그인 상태를 비운다', async () => {
  const store = useSavedStore()
  savedTest.auth.member = { memberId: 1 }
  await settle()
  store.records = [{ id: 'old' }]
  savedTest.save = async () => { throw { response: { status: 401 } } }
  assert.equal(await store.addRecord([{ id: 'drug' }]), 'unauthorized')
  assert.equal(savedTest.auth.member, null)
  assert.deepEqual(store.records, [])
})
test('신규 조합 저장 시 added를 반환한다', async () => {
  const store = useSavedStore()

  savedTest.auth.member = { memberId: 1 }
  await settle()

  savedTest.save = async () => ({
    id: '1',
    alreadySaved: false,
  })

  const result = await store.addRecord([{ id: 'drug' }], '아침약')

  assert.equal(result, 'added')
})

test('기존 조합 재저장 시 alreadySaved를 반환한다', async () => {
  const store = useSavedStore()

  savedTest.auth.member = { memberId: 1 }
  await settle()

  savedTest.save = async () => ({
    id: '1',
    alreadySaved: true,
  })

  const result = await store.addRecord([{ id: 'drug' }], '아침약')

  assert.equal(result, 'alreadySaved')
})

test('저장 이름 중복을 구분한다', async () => {
  const store = useSavedStore()

  savedTest.auth.member = { memberId: 1 }
  await settle()

  savedTest.save = async () => {
    throw {
      response: {
        status: 409,
        data: { code: 'NAME' },
      },
    }
  }

  const result = await store.addRecord([{ id: 'drug' }], '아침약')

  assert.equal(result, 'duplicateName')
})

test('약 구성 중복을 구분한다', async () => {
  const store = useSavedStore()

  savedTest.auth.member = { memberId: 1 }
  await settle()

  savedTest.save = async () => {
    throw {
      response: {
        status: 409,
        data: { code: 'COMPOSITION' },
      },
    }
  }

  const result = await store.addRecord([{ id: 'drug' }], '저녁약')

  assert.equal(result, 'duplicateComposition')
})
test('삭제에 성공하면 해당 저장 조합만 제거한다', async () => {
  const store = useSavedStore()

  savedTest.list = async () => [
    { id: '1' },
    { id: '2' },
  ]

  savedTest.auth.member = { memberId: 1 }
  await settle()

  savedTest.remove = async id => {
    assert.equal(id, '1')
  }

  savedTest.list = async () => [
    { id: '2' },
  ]

  const result = await store.removeRecord('1')

  assert.equal(result, true)
  assert.equal(store.records.length, 1)
  assert.equal(store.records[0].id, '2')
})

test('삭제에 실패하면 기존 저장 목록을 유지한다', async () => {
  const store = useSavedStore()

  savedTest.list = async () => [
    { id: '1' },
    { id: '2' },
  ]

  savedTest.auth.member = { memberId: 1 }
  await settle()

  savedTest.remove = async () => {
    throw {
      response: { status: 500 },
    }
  }

  await assert.rejects(
    () => store.removeRecord('1'),
  )

  assert.equal(store.records.length, 2)
  assert.equal(store.records[0].id, '1')
})

test('삭제 성공 후 목록 조회가 실패해도 삭제한 카드는 복원되지 않는다', async () => {
  const store = useSavedStore()

  savedTest.list = async () => [
    { id: '1' },
    { id: '2' },
  ]

  savedTest.auth.member = { memberId: 1 }
  await settle()

  savedTest.remove = async () => {}

  savedTest.list = async () => {
    throw {
      response: { status: 500 },
    }
  }

  const result = await store.removeRecord('1')

  assert.equal(result, true)
  assert.equal(store.failed, true)
  assert.equal(store.records.length, 1)
  assert.equal(store.records[0].id, '2')
})

test('삭제 요청 중 계정이 변경되면 새 회원의 기록을 유지한다', async () => {
  const pending = deferred()
  const store = useSavedStore()

  savedTest.list = async () => [
    { id: 'A-record' },
  ]

  savedTest.auth.member = { memberId: 1 }
  await settle()

  savedTest.remove = () => pending.promise

  const deleting = store.removeRecord('A-record')

  savedTest.list = async () => [
    { id: 'B-record' },
  ]

  savedTest.auth.member = { memberId: 2 }
  await settle()

  pending.resolve()

  assert.equal(await deleting, false)
  assert.equal(store.records.length, 1)
  assert.equal(store.records[0].id, 'B-record')
})