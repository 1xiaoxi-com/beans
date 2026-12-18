<template>
  <div class="app-container" v-loading="loading">
    <el-tabs v-model="active">
      <el-tab-pane v-for="a in agreements" :key="a.code" :label="a.title" :name="a.code" />
    </el-tabs>
    <template v-if="current">
      <div class="meta">最后修改：{{ current.updateBy || '—' }} {{ current.updateTime || '' }}<span v-if="tips[current.code]"> · {{ tips[current.code] }}</span></div>
      <el-input v-model="drafts[current.code]" type="textarea" :rows="22" maxlength="20000" show-word-limit :disabled="!canEdit" />
      <div class="actions" v-if="canEdit">
        <el-button @click="drafts[current.code] = current.content">恢复</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </div>
    </template>
  </div>
</template>

<script setup name="CraftAgreement">
import { listAgreement, updateAgreement } from '@/api/craft/recharge'
import { checkPermi } from '@/utils/permission'

const { proxy } = getCurrentInstance()
const canEdit = checkPermi(['craft:agreement:edit'])
const loading = ref(false)
const saving = ref(false)
const agreements = ref([])
const drafts = reactive({})
const active = ref('USER')
const current = computed(() => agreements.value.find(a => a.code === active.value))
// PRD 7.5.1 / 10.1：储值协议必须写明的内容
const tips = {
  STORED: '充值前会员需勾选同意。必须写明：本金可申请提现、赠送金和返利金不可提现、提现规则、余额不可转让、门店停业时的处理',
  PRIVACY: '上线前还需在微信公众平台完成隐私协议配置',
  BOUNTY: '第四期悬赏功能上线后，发布悬赏前会员需勾选同意'
}

async function load() {
  loading.value = true
  try {
    agreements.value = (await listAgreement()).data
    agreements.value.forEach(a => { drafts[a.code] = a.content })
  } finally {
    loading.value = false
  }
}
async function save() {
  saving.value = true
  try {
    await updateAgreement(active.value, drafts[active.value])
    proxy.$modal.msgSuccess('保存成功')
    await load()
  } finally {
    saving.value = false
  }
}
load()
</script>

<style scoped>
.meta { margin-bottom: 12px; color: #909399; font-size: 12px; }
.actions { margin-top: 12px; text-align: right; }
</style>
