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

export async function createSavedCombination(body) {
  const { data } = await client.post('', body)
  return mapRecord(data)
}

export async function deleteSavedCombination(id) {
  await client.delete(`/${encodeURIComponent(id)}`)
}
