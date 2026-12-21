<template>
  <div class="app-container" v-loading="loading">
    <el-card shadow="never" class="mb16">
      <div class="bar">
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" start-placeholder="开始日期" end-placeholder="结束日期" :clearable="false" />
        <el-button type="primary" icon="Search" @click="load">查询</el-button>
        <el-button type="warning" plain icon="Download" @click="exportCsv">导出报表 CSV</el-button>
        <span class="tip">默认最近 30 天，按门店本地日期统计</span>
      </div>
    </el-card>

    <el-row :gutter="16" class="mb16">
      <el-col :span="6" v-for="c in cards" :key="c.label">
        <el-card shadow="never" class="stat">
          <div class="stat-label">{{ c.label }}</div>
          <div class="stat-value">{{ c.value }}</div>
          <div class="stat-sub">{{ c.sub }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="mb16">
      <el-col :span="6" v-for="c in profitCards" :key="c.label">
        <el-card shadow="never" class="stat">
          <div class="stat-label">{{ c.label }}</div>
          <div class="stat-value" :class="c.cls">{{ c.value }}</div>
          <div class="stat-sub">{{ c.sub }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="mb16">
      <template #header><strong>各渠道开台数与转化</strong></template>
      <el-table :data="summary" empty-text="所选时间段没有结算记录">
        <el-table-column label="支付渠道" min-width="120"><template #default="s">{{ CHANNEL[s.row.channel] || s.row.channel }}</template></el-table-column>
        <el-table-column label="开台数" prop="total" width="100" align="right" />
        <el-table-column label="关联会员" prop="memberCount" width="110" align="right" />
        <el-table-column label="团购客转会员率" width="150" align="right"><template #default="s">{{ percent(s.row.memberCount, s.row.total) }}</template></el-table-column>
        <el-table-column label="储值扣款金额" width="130" align="right"><template #default="s">{{ money(s.row.storedAmount) }}</template></el-table-column>
        <el-table-column label="套餐储值价合计" width="140" align="right"><template #default="s">{{ money(s.row.packageAmount) }}</template></el-table-column>
      </el-table>
    </el-card>

    <el-card shadow="never">
      <template #header><strong>按日明细</strong></template>
      <el-table :data="daily" empty-text="暂无数据" max-height="520">
        <el-table-column label="日期" prop="day" width="120" />
        <el-table-column label="渠道" width="120"><template #default="s">{{ CHANNEL[s.row.channel] || s.row.channel }}</template></el-table-column>
        <el-table-column label="开台数" prop="total" width="100" align="right" />
        <el-table-column label="关联会员" prop="memberCount" width="110" align="right" />
        <el-table-column label="团购客转会员率" width="150" align="right"><template #default="s">{{ percent(s.row.memberCount, s.row.total) }}</template></el-table-column>
        <el-table-column label="储值扣款金额" width="130" align="right"><template #default="s">{{ money(s.row.storedAmount) }}</template></el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup name="CraftStatsChannel">
import { getChannel } from '@/api/craft/stats'

const CHANNEL = { STORED: '储值', MEITUAN: '美团', DOUYIN: '抖音', ONSITE: '现场支付' }
const loading = ref(false)
const dateRange = ref(defaultRange())
const summary = ref([])
const daily = ref([])
const profit = ref({})

function defaultRange() {
  const end = new Date()
  const start = new Date(end.getTime() - 29 * 86400000)
  const fmt = d => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
  return [fmt(start), fmt(end)]
}
function money(v) { return '¥' + Number(v || 0).toFixed(2) }
function percent(part, total) { return total ? (Number(part || 0) / Number(total) * 100).toFixed(1) + '%' : '—' }

const cards = computed(() => {
  const total = summary.value.reduce((sum, r) => sum + Number(r.total || 0), 0)
  const members = summary.value.reduce((sum, r) => sum + Number(r.memberCount || 0), 0)
  const stored = summary.value.filter(r => r.channel === 'STORED').reduce((sum, r) => sum + Number(r.total || 0), 0)
  const storedAmount = summary.value.reduce((sum, r) => sum + Number(r.storedAmount || 0), 0)
  return [
    { label: '开台数', value: total, sub: '完成结算的单数' },
    { label: '关联会员比例', value: percent(members, total), sub: `关联会员 ${members} 单` },
    { label: '储值渠道占比', value: percent(stored, total), sub: '储值转化率' },
    { label: '储值扣款金额', value: money(storedAmount), sub: '余额实际扣款合计' }
  ]
})

const profitCards = computed(() => {
  const p = profit.value || {}
  const rechargeIn = Number(p.rechargeIn || 0)
  const cashDiffIn = Number(p.cashDiffIn || 0)
  const nonStoredRef = Number(p.nonStoredRef || 0)
  const withdrawOut = Number(p.withdrawOut || 0)
  const inboundExpense = Number(p.inboundExpense || 0)
  const netRevenue = rechargeIn + cashDiffIn + nonStoredRef - withdrawOut
  const grossProfit = netRevenue - inboundExpense
  return [
    { label: '净现金流入参考', value: money(netRevenue), sub: `充值 ${money(rechargeIn)} + 补差 ${money(cashDiffIn)} + 非储值 ${money(nonStoredRef)} − 提现 ${money(withdrawOut)}` },
    { label: '期间采购总支出', value: money(inboundExpense), sub: `手作 ${money(p.craftExpense)} · 美甲 ${money(p.nailExpense)}` },
    { label: '期间参考毛利', value: money(grossProfit), cls: grossProfit >= 0 ? 'ok' : 'bad', sub: '净现金流入 − 采购支出（不含房租人工）' },
    { label: '期间提现退款支出', value: money(withdrawOut), sub: '打款中与已完成提现合计' }
  ]
})

function load() {
  loading.value = true
  getChannel(dateRange.value[0], dateRange.value[1])
    .then(res => { summary.value = res.data.summary; daily.value = res.data.daily; profit.value = res.data.profit || {} })
    .finally(() => { loading.value = false })
}

function exportCsv() {
  const headers = ['日期', '支付渠道', '开台数', '关联会员数', '关联会员率', '储值扣款金额']
  const rows = daily.value.map(r => [r.day, CHANNEL[r.channel] || r.channel, r.total, r.memberCount, percent(r.memberCount, r.total), Number(r.storedAmount || 0).toFixed(2)])
  const csv = '\uFEFF' + [headers, ...rows].map(row => row.map(v => `"${String(v ?? '').replace(/"/g, '""')}"`).join(',')).join('\n')
  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `经营渠道与收支统计_${dateRange.value[0]}_${dateRange.value[1]}.csv`
  a.click()
  URL.revokeObjectURL(url)
}
load()
</script>

<style scoped>
.mb16 { margin-bottom: 16px; }
.bar { display: flex; align-items: center; gap: 12px; }
.tip { color: var(--el-text-color-secondary); font-size: 12px; }
.stat-label { color: var(--el-text-color-secondary); font-size: 13px; }
.stat-value { margin: 6px 0 4px; font-size: 24px; font-weight: 600; color: var(--el-text-color-primary); }
.stat-value.ok { color: #67c23a; }
.stat-value.bad { color: #f56c6c; }
.stat-sub { color: var(--el-text-color-placeholder); font-size: 12px; }
</style>
