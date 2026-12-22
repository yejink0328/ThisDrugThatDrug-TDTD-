import axios from 'axios'

const client = axios.create({
  baseURL: '/api/saved-combinations',
  withCredentials: true,
  timeout: 10000,
})

function mapRecord(record) {
  return {
    ...record,
    id: String(record.id),
    medicines: record.medicines.map(({ drugId, name, ingredient }) => ({
      id: drugId, name, ingredient,
    })),
  }
}

export async function getSavedCombinations() {
  const { data } = await client.get('')
  return data.map(mapRecord)
}
// 로그인 회원이 저장한 약 조합 단건 조회
export async function getSavedCombination(id) {
  const { data } = await client.get(
    `/${encodeURIComponent(id)}`,
  )

  return mapRecord(data)
}

export async function createSavedCombination(body) {
  const { data } = await client.post('', body)
  return mapRecord(data)
}

export async function deleteSavedCombination(id) {
  await client.delete(`/${encodeURIComponent(id)}`)
}
