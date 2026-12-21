<template>
  <div class="app-container" v-loading="loading">
    <el-alert title="规则修改后立即生效，只影响之后发生的结算；历史消费单不重算。" type="info" :closable="false" show-icon class="mb8" />
    <el-card v-for="group in groups" :key="group.name" shadow="never" class="rule-card">
      <template #header><strong>{{ group.name }}</strong></template>
      <el-form label-width="180px">
        <el-form-item v-for="rule in group.rules" :key="rule.key" :label="rule.name">
          <el-input-number v-if="rule.type === 'int'" v-model="values[rule.key]" :min="rule.min" :max="rule.max" :precision="0" :disabled="!canEdit" />
          <el-input-number v-else-if="rule.type === 'money' || rule.type === 'rate'" v-model="values[rule.key]" :min="rule.min" :max="rule.max" :precision="2" :step="1" :disabled="!canEdit" />
          <el-input v-else-if="rule.type === 'subscribe'" v-model="values[rule.key]" type="textarea" :rows="2" :disabled="!canEdit" placeholder='留空不发送；示例：{"templateId":"模板ID","data":{"thing1":"变量名"}}' style="max-width:560px" />
          <image-upload v-else-if="rule.type === 'image'" v-model="values[rule.key]" :limit="1" :disabled="!canEdit" />
          <el-input v-else v-model="values[rule.key]" :disabled="!canEdit" style="max-width:420px" />
          <div v-if="rule.remark" class="form-tip">{{ rule.remark }}</div>
        </el-form-item>
      </el-form>
    </el-card>
    <div class="actions" v-if="canEdit">
      <el-button @click="load">重置</el-button>
      <el-button type="primary" :loading="saving" @click="save">保存</el-button>
    </div>
  </div>
</template>

<script setup name="CraftRule">
import { listRule, updateRule } from '@/api/craft/rule'
import { checkPermi } from '@/utils/permission'

const { proxy } = getCurrentInstance()
const canEdit = checkPermi(['craft:rule:edit'])
const loading = ref(false)
const saving = ref(false)
const rules = ref([])
const values = reactive({})

const groups = computed(() => {
  const map = new Map()
  rules.value.forEach(rule => {
    if (!map.has(rule.group)) map.set(rule.group, { name: rule.group, rules: [] })
    map.get(rule.group).rules.push(rule)
  })
  return [...map.values()]
})

async function load() {
  loading.value = true
  try {
    const res = await listRule()
    rules.value = res.data
    res.data.forEach(rule => { values[rule.key] = ['int', 'money', 'rate'].includes(rule.type) ? Number(rule.value) : rule.value })
  } finally {
    loading.value = false
  }
}

async function save() {
  const changed = {}
  rules.value.forEach(rule => {
    const value = values[rule.key] == null ? '' : String(values[rule.key])
    const same = ['int', 'money', 'rate'].includes(rule.type) ? Number(value) === Number(rule.value) : value === rule.value
    if (!same) changed[rule.key] = value
  })
  if (!Object.keys(changed).length) return proxy.$modal.msgWarning('没有修改')
  saving.value = true
  try {
    await updateRule(changed)
    proxy.$modal.msgSuccess('保存成功')
    await load()
  } finally {
    saving.value = false
  }
}

load()
</script>

<style scoped>
.rule-card { margin-bottom: 16px; }
.form-tip { width: 100%; color: #909399; font-size: 12px; line-height: 18px; }
.actions { text-align: right; }
</style>
