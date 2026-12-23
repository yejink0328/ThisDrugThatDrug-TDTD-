import { test } from 'node:test'
import assert from 'node:assert/strict'
import { prompts, useResultChat } from '../src/components/result/useResultChat.js'

const props = { currentMeds: [{ id: 'a' }], candidate: { id: 'b' }, symptom: '증상' }

test('설명과 추천 질문은 각 API를 사용하고 하나의 대화에 순서대로 남는다', async () => {
  const payloads = []
  const chat = useResultChat(props, {
    explainCombination: async (...args) => {
      assert.deepEqual(args, [props.currentMeds, props.candidate, props.symptom])
      return '설명'
    },
    askQuestion: async (meds, candidate, payload, symptom) => {
      assert.equal(symptom, props.symptom)
      payloads.push(payload)
      return { answer: '답변', remaining: 1, limit: 5 }
    },
  })
  for (const item of prompts) await chat.send(item)
  assert.deepEqual(payloads, ['why', 'careful', 'timing', 'ask'].map(questionId => ({ questionId })))
  assert.deepEqual(chat.turns.value.map(t => t.answer), ['설명', '답변', '답변', '답변', '답변'])
  assert.equal(chat.remaining.value, 1)
})

test('빈 질문과 100자 초과 및 응답 대기 중 중복 전송을 막는다', async () => {
  const chat = useResultChat(props, {
    askQuestion: async (_, __, payload) => ({ answer: payload.question, remaining: 0, limit: 1 }),
  })
  for (const text of ['  ', '가'.repeat(101)]) {
    chat.draft.value = text
    await chat.send()
  }
  chat.draft.value = ' 질문 '
  const pending = chat.send()
  assert.equal(chat.turns.value[0].label, '질문')
  assert.equal(chat.busy.value, true)
  await chat.send(prompts[1])
  await pending
  await chat.send(prompts[2])
  assert.equal(chat.turns.value.length, 1)
  assert.equal(chat.turns.value[0].answer, '질문')
})

test('질문 한도를 소진해도 설명은 요청할 수 있다', async () => {
  const chat = useResultChat(props, {
    askQuestion: async () => { throw { response: { status: 429 } } },
    explainCombination: async () => '설명',
  })
  await chat.send(prompts[1])
  assert.equal(chat.exhausted.value, true)
  await chat.send(prompts[0])
  assert.equal(chat.turns.value.at(-1).answer, '설명')
})

test('실패한 직접 질문을 복원하고 대기 중 새로 쓴 내용은 덮어쓰지 않는다', async () => {
  const chat = useResultChat(props, { askQuestion: async () => { throw new Error() } })
  chat.draft.value = '처음 질문'
  await chat.send()
  assert.equal(chat.draft.value, '처음 질문')
  const pending = chat.send()
  chat.draft.value = '다음 질문'
  await pending
  assert.equal(chat.draft.value, '다음 질문')
  assert.equal(chat.busy.value, false)
})
