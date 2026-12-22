let loading

export function loadMaps(key) {
  if (window.kakao?.maps?.services) return Promise.resolve(window.kakao.maps)
  if (loading) return loading
  loading = new Promise((resolve, reject) => {
    const script = document.createElement('script')
    const timer = setTimeout(fail, 15000)
    function fail() {
      clearTimeout(timer)
      script.remove()
      reject(new Error('Kakao Maps unavailable'))
    }
    script.onerror = fail
    script.onload = () => {
      if (!window.kakao?.maps?.load) return fail()
      window.kakao.maps.load(() => {
        if (!window.kakao.maps.services) return fail()
        clearTimeout(timer)
        resolve(window.kakao.maps)
      })
    }
    script.src = 'https://dapi.kakao.com/v2/maps/sdk.js?' +
      new URLSearchParams({ appkey: key, libraries: 'services', autoload: 'false' })
    document.head.append(script)
  }).catch(error => {
    loading = null
    throw error
  })
  return loading
}

export const categories = { PM9: '약국', HP8: '병의원' }

export function nearby(maps, places, category, location) {
  return new Promise((resolve, reject) => {
    places.categorySearch(category, (items, status) => {
      if (status === maps.services.Status.ZERO_RESULT) return resolve([])
      if (status !== maps.services.Status.OK) return reject(new Error('Search failed'))
      resolve(items)
    }, { location, radius: 2000, sort: maps.services.SortBy.DISTANCE, size: 15 })
  })
}
