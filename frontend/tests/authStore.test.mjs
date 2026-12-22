import { test } from 'node:test'
import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { createPinia, setActivePinia } from 'pinia'

const url = source => 'data:text/javascript;base64,' + Buffer.from(source).toString('base64')
const api = url(`
  export const logout = () => globalThis.logoutRequest()
  export const getLoginMember = () => ({ memberId: 1 })
  export const updateDisplayName = () => ({ memberId: 1 })
  export const withdrawAccount = async () => 202
`)
const source = await readFile(new URL('../src/stores/useAuthStore.js', import.meta.url), 'utf8')
const { useAuthStore } = await import(url(source
  .replace("'vue'", JSON.stringify(import.meta.resolve('vue')))
  .replace("'pinia'", JSON.stringify(import.meta.resolve('pinia')))
  .replace("'@/api/authApi'", JSON.stringify(api))))

function fresh() {
  setActivePinia(createPinia())
  return useAuthStore()
}

test('로그아웃 실패 후 새로고침해도 회원 정보 복원을 막고 재시도한다', async () => {
  const data = new Map()
  globalThis.window = { localStorage: {
    getItem: key => data.get(key), setItem: (key, value) => data.set(key, value),
    removeItem: key => data.delete(key),
  } }
  globalThis.logoutRequest = async () => { throw new Error('offline') }
  const auth = fresh()
  await auth.refresh()
  await assert.rejects(auth.signOut(), /offline/)
  assert.equal(auth.member, null)
  const restored = fresh()
  await assert.rejects(restored.refresh(), /offline/)
  assert.equal(restored.member, null)
  assert.equal(restored.logoutRequired, true)
  globalThis.logoutRequest = async () => {}
  await restored.signOut()
  assert.equal(data.size, 0)
  assert.equal(restored.logoutRequired, false)
})

test('로그아웃 중 늦게 도착한 수정 응답을 무시하고 중복 요청을 막는다', async () => {
  let calls = 0
  globalThis.logoutRequest = async () => { calls++ }
  const auth = fresh()
  await auth.refresh()
  await Promise.all([auth.saveDisplayName('test'), auth.signOut(), auth.signOut()])
  assert.equal(calls, 1)
  assert.equal(auth.member, null)
})

test('탈퇴 접수와 완료를 구분하고 계정 표시를 지운다', async () => {
  const auth = fresh()
  await auth.refresh()
  assert.equal(await auth.withdraw(), 202)
  assert.equal(auth.member, null)
})
