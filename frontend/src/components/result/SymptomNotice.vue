<script setup>
import { computed } from 'vue'
import { findRedFlag } from '@/utils/redFlags'
import AppIcon from '@/components/common/AppIcon.vue'

// 등록 화면에서 적은 증상에 진료가 먼저 필요할 수 있는 표현이 있을 때만 경고를 띄워요.
// 적은 내용 자체는 화면에 보여 주지 않아요. 이 안내는 AI와 상관없이 화면이 직접 띄워요.
const props = defineProps({
  symptom: { type: String, default: '' },
})

const text = computed(() => props.symptom.trim())
const flag = computed(() => findRedFlag(text.value))
</script>

<template>
  <section v-if="flag" class="panel symptom-notice" aria-label="진료 우선 안내">
    <div v-if="flag === 'urgent'" class="flag urgent" role="alert">
      <AppIcon name="danger" :size="22" aria-hidden="true" />
      <p>
        적어 주신 증상은 약을 더하기 전에 <strong>먼저 병원 진료</strong>를 받아 보는 게 좋아요.
        숨이 차거나 의식이 흐려지는 등 급한 상황이면 119에 연락하세요.
      </p>
    </div>
    <div v-else-if="flag === 'mental'" class="flag mental" role="alert">
      <AppIcon name="info" :size="22" aria-hidden="true" />
      <p>
        많이 힘드신 것 같아요. 혼자 견디기 어렵다면 자살예방상담전화 <strong>109</strong>(24시간)에 연락해 주세요.
        급한 위험이 있으면 119에 연락하세요.
      </p>
    </div>
  </section>
</template>

<style scoped>
.symptom-notice {
  padding: 0;
  background: transparent;
}
.flag {
  display: flex;
  gap: 10px;
  align-items: flex-start;
  padding: 14px 16px;
  border-radius: 12px;
  line-height: 1.6;
}
.flag.urgent {
  background: var(--danger-light);
  border: 1px solid var(--danger-border);
  color: var(--danger-text);
}
.flag.mental {
  background: var(--warning-light);
  border: 1px solid var(--warning-border);
  color: var(--warning-text);
}
</style>
