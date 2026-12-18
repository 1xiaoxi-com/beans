<template>
  <div class="member-picker">
    <div v-if="modelValue" class="member-card">
      <el-avatar :size="36" :src="avatarUrl" icon="UserFilled" />
      <div class="member-info">
        <strong>{{ modelValue.nickname || '微信用户' }}</strong>
        <span>{{ modelValue.memberNo }} · 余额 ¥{{ Number(modelValue.balance || 0).toFixed(2) }} · {{ modelValue.points }} 积分</span>
      </div>
      <el-button v-if="!readonly" link type="danger" @click="emit('update:modelValue', null)">移除</el-button>
    </div>
    <div v-else-if="!readonly" class="member-search">
      <el-input ref="inputRef" v-model="keyword" placeholder="扫会员码，或输入会员号 / 手机号" clearable @keyup.enter="search">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-button :loading="loading" @click="search">识别</el-button>
    </div>
    <div v-else class="member-empty">未关联会员（散客不发积分）</div>
  </div>
</template>

<script setup>
import { lookupMember } from '@/api/craft/member'

const props = defineProps({
  modelValue: { type: Object, default: null },
  readonly: { type: Boolean, default: false },
  /** 只在结算窗口里传：正在结算的台位。带上它，用会员码识别成功时后端会记一次只对该台位有效的扫码凭证 */
  settleSeatId: { type: Number, default: null }
})
const emit = defineEmits(['update:modelValue'])
const keyword = ref('')
const loading = ref(false)
const inputRef = ref()

const avatarUrl = computed(() => {
  const avatar = props.modelValue?.avatar
  if (!avatar) return ''
  return /^https?:/.test(avatar) ? avatar : import.meta.env.VITE_APP_BASE_API + avatar
})

/** 扫码枪输入会员码后自动回车；会员码只能使用一次，识别后清空输入框 */
async function search() {
  const value = keyword.value.trim()
  if (!value) return
  loading.value = true
  try {
    const res = await lookupMember(value, props.settleSeatId ?? undefined)
    emit('update:modelValue', res.data)
    keyword.value = ''
  } finally {
    loading.value = false
  }
}

function focus() { inputRef.value?.focus() }
defineExpose({ focus })
</script>

<style scoped>
.member-card { display: flex; align-items: center; gap: 10px; padding: 10px 12px; background: #f0f9eb; border: 1px solid #e1f3d8; border-radius: 8px; color: #303133; }
.member-info { flex: 1; display: flex; flex-direction: column; line-height: 20px; }
.member-info span { color: #909399; font-size: 12px; }
.member-search { display: flex; gap: 8px; }
.member-empty { color: #909399; font-size: 13px; }
</style>
