<script setup>
import { useToastStore } from '@/stores/useToastStore'
import AppIcon from '@/components/common/AppIcon.vue'

const toast = useToastStore()
</script>

<template>
  <Teleport :to="toast.host">
    <div
      class="toast"
      :class="{ on: toast.visible }"
      role="status"
      aria-live="polite"
      aria-atomic="true"
    >
      <span class="toast-icon" aria-hidden="true">
        <AppIcon name="info" :size="20" />
      </span>

      <span class="toast-message">
        {{ toast.message }}
      </span>
    </div>
  </Teleport>
</template>

<style scoped>
.toast {
  position: fixed;
  left: 50%;
  bottom: calc(30px + env(safe-area-inset-bottom));

  z-index: var(--z-toast);

  display: flex;
  align-items: center;
  justify-content: center;

  gap: 11px;

  width: max-content;
  max-width: min(480px, calc(100% - 32px));
  min-height: 52px;

  padding: 14px 22px;

  border: 1px solid rgb(255 255 255 / 10%);
  border-radius: 18px;

  background: #222b49;

  color: var(--white);

  box-shadow: 0 12px 32px rgb(20 27 53 / 20%);

  opacity: 0;

  transform: translate(-50%, 24px);

  pointer-events: none;

  transition:
    opacity .2s ease,
    transform .25s ease;
}

.toast.on {
  opacity: 1;

  transform: translate(-50%, 0);
}

.toast-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;

  flex-shrink: 0;

  color: #d4d9ff;
}

.toast-message {
  min-width: 0;

  font-size: 15px;
  font-weight: var(--weight-medium);
  line-height: 1.6;

  word-break: keep-all;
  overflow-wrap: anywhere;
}

@media (max-width: 767px) {
  .toast {
    bottom: calc(20px + env(safe-area-inset-bottom));

    min-height: 48px;

    padding: 13px 18px;

    border-radius: 16px;
  }

  .toast-message {
    font-size: 14px;
  }
}
</style>