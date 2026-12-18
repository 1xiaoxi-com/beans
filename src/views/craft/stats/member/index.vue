<template>
  <div class="app-container" v-loading="loading">
    <el-card shadow="never" class="mb16">
      <div class="bar">
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" start-placeholder="开始日期" end-placeholder="结束日期" :clearable="false" />
        <el-button type="primary" icon="Search" @click="load">查询</el-button>
        <span class="tip">期末余额取结束日期当天各会员最后一次流水，本金作为门店负债参考</span>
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
      <el-col :span="12">
        <el-card shadow="never">
          <template #header><strong>每日新增会员</strong></template>
          <el-table :data="daily" empty-text="所选时间段没有新增会员" max-height="360">
            <el-table-column label="日期" prop="day" width="120" />
            <el-table-column label="新增会员" prop="total" align="right" />
          </el-table>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="never">
          <template #header><strong>注册来源分布</strong></template>
          <el-table :data="sources" empty-text="暂无数据" max-height="360">
            <el-table-column label="来源" min-width="140"><template #default="s">{{ SOURCE[s.row.source] || s.row.source }}</template></el-table-column>
            <el-table-column label="人数" prop="total" width="100" align="right" />
            <el-table-column label="占比" width="100" align="right"><template #default="s">{{ percent(s.row.total, sourceTotal) }}</template></el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never">
      <template #header><strong>储值与消费</strong></template>
      <el-table :data="rows">
        <el-table-column label="项目" prop="label" min-width="180" />
        <el-table-column label="数值" prop="value" min-width="160" align="right" />
        <el-table-column label="说明" prop="tip" min-width="260" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup name="CraftStatsMember">
import { getMemberStats } from '@/api/craft/stats'

const SOURCE = { INVITE: '邀请', STORE_QR: '门店物料', SHARE: '分享卡片', DIRECT: '直接进入' }
const loading = ref(false)
const dateRange = ref(defaultRange())
const daily = ref([])
const sources = ref([])
const recharge = ref({})
const consume = ref({})
const withdraw = ref({})
const balanceEnd = ref({})

function defaultRange() {
  const end = new Date()
  const start = new Date(end.getTime() - 29 * 86400000)
  const fmt = d => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
  return [fmt(start), fmt(end)]
}
function money(v) { return '¥' + Number(v || 0).toFixed(2) }
function percent(part, total) { return total ? (Number(part || 0) / Number(total) * 100).toFixed(1) + '%' : '—' }
const sourceTotal = computed(() => sources.value.reduce((sum, r) => sum + Number(r.total || 0), 0))
const newMembers = computed(() => daily.value.reduce((sum, r) => sum + Number(r.total || 0), 0))

const cards = computed(() => [
  { label: '新增会员', value: newMembers.value, sub: '所选时间段注册' },
  { label: '充值金额', value: money(recharge.value.amount), sub: `${recharge.value.orders || 0} 笔，赠送 ${money(recharge.value.gift)}` },
  { label: '余额消费金额', value: money(consume.value.amount), sub: `储值渠道结算 ${consume.value.orders || 0} 单` },
  { label: '提现金额', value: money(withdraw.value.amount), sub: `${withdraw.value.orders || 0} 笔，已完成 ${withdraw.value.completed || 0} 笔` }
])

const rows = computed(() => [
  { label: '期末本金余额', value: money(balanceEnd.value.principal), tip: '会员可提现部分，门店负债参考' },
  { label: '期末赠送金余额', value: money(balanceEnd.value.gift), tip: '不可提现，只能消费' },
  { label: '期末返利金余额', value: money(balanceEnd.value.rebate), tip: '不可提现，只能消费；冲回时可能为负' },
  { label: '期末余额合计', value: money(Number(balanceEnd.value.principal || 0) + Number(balanceEnd.value.gift || 0) + Number(balanceEnd.value.rebate || 0)), tip: '本金 + 赠送金 + 返利金' },
  { label: '积分发放与消耗', value: `发放 ${recharge.value.giftPoints || 0} · 结算 ${consume.value.points || 0}`, tip: '充值与结算发放的积分，消耗见「返利与积分统计」' }
])

function load() {
  loading.value = true
  getMemberStats(dateRange.value[0], dateRange.value[1])
    .then(res => {
      daily.value = res.data.daily
      sources.value = res.data.sources
      recharge.value = res.data.recharge || {}
      consume.value = res.data.consume || {}
      withdraw.value = res.data.withdraw || {}
      balanceEnd.value = res.data.balanceEnd || {}
    })
    .finally(() => { loading.value = false })
}
load()
</script>

<style scoped>
.mb16 { margin-bottom: 16px; }
.bar { display: flex; align-items: center; gap: 12px; }
.tip { color: var(--el-text-color-secondary); font-size: 12px; }
.stat-label { color: var(--el-text-color-secondary); font-size: 13px; }
.stat-value { margin: 6px 0 4px; font-size: 24px; font-weight: 600; color: var(--el-text-color-primary); }
.stat-sub { color: var(--el-text-color-placeholder); font-size: 12px; }
</style>
