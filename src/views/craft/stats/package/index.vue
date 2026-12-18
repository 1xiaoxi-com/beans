<template>
  <div class="app-container" v-loading="loading">
    <el-card shadow="never" class="mb16">
      <div class="bar">
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" start-placeholder="开始日期" end-placeholder="结束日期" :clearable="false" />
        <el-button type="primary" icon="Search" @click="load">查询</el-button>
        <span class="tip">用于调整套餐时长档位和宽限时长（PRD 8.7）</span>
      </div>
    </el-card>

    <el-card shadow="never" class="mb16">
      <template #header><strong>套餐匹配次数与改选</strong></template>
      <el-table :data="packages" empty-text="所选时间段没有结算记录">
        <el-table-column label="套餐" prop="packageName" min-width="180" />
        <el-table-column label="业务" width="100"><template #default="s">{{ s.row.bizType === 'NAIL' ? '美甲' : '拼豆' }}</template></el-table-column>
        <el-table-column label="匹配次数" prop="matchCount" width="110" align="right" />
        <el-table-column label="改选次数" prop="changedCount" width="110" align="right" />
        <el-table-column label="改选率" width="110" align="right"><template #default="s">{{ percent(s.row.changedCount, s.row.matchCount) }}</template></el-table-column>
      </el-table>
    </el-card>

    <el-card shadow="never">
      <template #header><strong>改选原因分布</strong></template>
      <el-table :data="reasons" empty-text="所选时间段没有改选记录">
        <el-table-column label="原因" prop="reason" min-width="260" />
        <el-table-column label="次数" prop="total" width="100" align="right" />
        <el-table-column label="占比" width="100" align="right"><template #default="s">{{ percent(s.row.total, reasonTotal) }}</template></el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup name="CraftStatsPackage">
import { getPackageMatch } from '@/api/craft/stats'

const loading = ref(false)
const packages = ref([])
const reasons = ref([])
const dateRange = ref(defaultRange())

function defaultRange() {
  const end = new Date()
  const start = new Date(end.getTime() - 29 * 86400000)
  const fmt = d => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
  return [fmt(start), fmt(end)]
}
function percent(part, total) { return total ? (Number(part || 0) / Number(total) * 100).toFixed(1) + '%' : '—' }
const reasonTotal = computed(() => reasons.value.reduce((sum, r) => sum + Number(r.total || 0), 0))

function load() {
  loading.value = true
  getPackageMatch(dateRange.value[0], dateRange.value[1])
    .then(res => { packages.value = res.data.packages; reasons.value = res.data.reasons })
    .finally(() => { loading.value = false })
}
load()
</script>

<style scoped>
.mb16 { margin-bottom: 16px; }
.bar { display: flex; align-items: center; gap: 12px; }
.tip { color: var(--el-text-color-secondary); font-size: 12px; }
</style>
