<script setup>
defineProps({
  name: {
    type: String,
    required: true,
  },

  size: {
    type: Number,
    default: 24,
  },

  strokeWidth: {
    type: Number,
    default: 1.8,
  },
})
</script>

<template>
  <svg
    class="icon"
    xmlns="http://www.w3.org/2000/svg"
    viewBox="0 0 24 24"
    fill="none"
    stroke="currentColor"
    stroke-linecap="round"
    stroke-linejoin="round"
    aria-hidden="true"
    focusable="false"
    :style="{
      width: `${size}px`,
      height: `${size}px`,
      strokeWidth: strokeWidth,
    }"
  >
    <!-- 검색 -->
    <template v-if="name === 'search'">
      <circle cx="10.5" cy="10.5" r="7" />
      <path d="m16 16 5 5" />
    </template>

    <!-- 닫기 / 삭제 -->
    <template v-else-if="name === 'close'">
      <path d="M6 6l12 12" />
      <path d="M18 6 6 18" />
    </template>

    <!-- 메뉴 -->
    <template v-else-if="name === 'menu'">
      <path d="M4 6h16" />
      <path d="M4 12h16" />
      <path d="M4 18h16" />
    </template>

    <!-- 알약 -->
    <template v-else-if="name === 'pill'">
      <path
        d="
          M4.5 11.5
          11.5 4.5
          a5.657 5.657 0 0 1 8 8
          l-7 7
          a5.657 5.657 0 0 1-8-8
          Z
        "
      />
      <path d="m8 8 8 8" />
    </template>

    <!-- 북마크 -->
    <template v-else-if="name === 'bookmark'">
      <path
        d="
          M5 5
          a2 2 0 0 1 2-2
          h10
          a2 2 0 0 1 2 2
          v16
          l-7-5-7 5
          Z
        "
      />
    </template>

    <!-- 회원 -->
    <template v-else-if="name === 'user'">
      <circle cx="12" cy="8" r="4" />
      <path d="M4.5 21a7.5 7.5 0 0 1 15 0" />
    </template>

    <!-- 오른쪽 화살표 -->
    <template v-else-if="name === 'arrow-right'">
      <path d="M4 12h16" />
      <path d="m13 5 7 7-7 7" />
    </template>

    <!-- 왼쪽 화살표 -->
    <template v-else-if="name === 'arrow-left'">
      <path d="M20 12H4" />
      <path d="m11 5-7 7 7 7" />
    </template>

    <!-- 아래 방향 -->
    <template v-else-if="name === 'chevron-down'">
      <path d="m6 9 6 6 6-6" />
    </template>

    <!-- 위 방향 -->
    <template v-else-if="name === 'chevron-up'">
      <path d="m6 15 6-6 6 6" />
    </template>

    <!-- 추가 -->
    <template v-else-if="name === 'plus'">
      <path d="M12 5v14" />
      <path d="M5 12h14" />
    </template>

    <!-- 정보 -->
    <template v-else-if="name === 'info'">
      <circle cx="12" cy="12" r="9" />
      <path d="M12 11v5" />
      <path d="M12 7.5v.1" />
    </template>

    <!-- 주의 -->
    <template v-else-if="name === 'warning'">
      <path
        d="
          M10.3 4.5
          a2 2 0 0 1 3.4 0
          l8 14
          a1.8 1.8 0 0 1-1.6 2.5
          H3.9
          a1.8 1.8 0 0 1-1.6-2.5
          Z
        "
      />
      <path d="M12 9v4.5" />
      <path d="M12 17v.1" />
    </template>

    <!-- 위험 -->
    <template v-else-if="name === 'danger'">
      <circle cx="12" cy="12" r="9" />
      <path d="M12 7v6" />
      <path d="M12 16.5v.1" />
    </template>

    <!-- 체크 -->
    <template v-else-if="name === 'check'">
      <path d="m5 12 4 4L19 6" />
    </template>

    <!-- 원형 체크 -->
    <template v-else-if="name === 'check-circle'">
      <circle cx="12" cy="12" r="9" />
      <path d="m8 12 3 3 5-6" />
    </template>

    <!-- 다시 시도 -->
    <template v-else-if="name === 'refresh'">
      <path d="M20 7v5h-5" />
      <path d="M4 17v-5h5" />
      <path d="M5 8a8 8 0 0 1 14-1l1 5" />
      <path d="M19 16a8 8 0 0 1-14 1l-1-5" />
    </template>

    <!-- 로그아웃 -->
    <template v-else-if="name === 'logout'">
      <path
        d="
          M10 4H5
          a2 2 0 0 0-2 2
          v12
          a2 2 0 0 0 2 2
          h5
        "
      />
      <path d="M9 12h12" />
      <path d="m16 7 5 5-5 5" />
    </template>
  </svg>
</template>