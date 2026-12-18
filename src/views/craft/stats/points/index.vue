<template>
  <div class="app-container" v-loading="loading">
    <el-card shadow="never" class="mb16">
      <div class="bar">
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" start-placeholder="开始日期" end-placeholder="结束日期" :clearable="false" />
        <el-button type="primary" icon="Search" @click="load">查询</el-button>
        <span class="tip">积分永久有效，期末未使用积分会持续累积</span>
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

    <el-card shadow="never" class="mb16">
      <template #header><strong>积分变动（按类型）</strong></template>
      <el-table :data="byType" empty-text="所选时间段没有积分变动">
        <el-table-column label="类型" min-width="220"><template #default="s">{{ BIZ[s.row.bizType] || s.row.bizType }}<div class="sub">{{ s.row.title }}</div></template></el-table-column>
        <el-table-column label="可用积分变动" width="130" align="right"><template #default="s"><span :class="s.row.availableChange < 0 ? 'minus' : 'plus'">{{ signed(s.row.availableChange) }}</span></template></el-table-column>
        <el-table-column label="冻结积分变动" width="130" align="right"><template #default="s">{{ s.row.frozenChange || 0 }}</template></el-table-column>
        <el-table-column label="笔数" prop="total" width="90" align="right" />
      </el-table>
    </el-card>

    <el-row :gutter="16">
      <el-col :span="12">
        <el-card shadow="never">
          <template #header><strong>邀请返利</strong></template>
          <el-table :data="inviteRows">
            <el-table-column label="项目" prop="label" min-width="160" />
            <el-table-column label="数值" prop="value" align="right" />
          </el-table>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="never">
          <template #header><strong>拼豆悬赏</strong></template>
          <el-table :data="bountyRows">
            <el-table-column label="项目" prop="label" min-width="160" />
            <el-table-column label="数值" prop="value" align="right" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup name="CraftStatsPoints">
import { getPointsStats } from '@/api/craft/stats'

const BIZ = {
  SETTLE: '到店结算发放', SETTLE_REVOKE: '撤销结算冲回', NEWCOMER: '新人礼', NEWCOMER_REVOKE: '新人礼冲回',
  ADJUST: '后台调整', WITHDRAW: '提现扣回', BOUNTY_FREEZE: '发布悬赏冻结', BOUNTY_UNFREEZE: '悬赏积分退回',
  BOUNTY_PAY: '悬赏结算', BOUNTY_INCOME: '完成悬赏收入', RANK_REWARD: '榜单奖励', RANK_REVOKE: '榜单奖励撤回',
  EXCHANGE: '兑换商品', EXCHANGE_REFUND: '兑换退回'
}
const loading = ref(false)
const dateRange = ref(defaultRange())
const byType = ref([])
const pointsEnd = ref({})
const invite = ref({})
const bounty = ref({})

function defaultRange() {
  const end = new Date()
  const start = new Date(end.getTime() - 29 * 86400000)
  const fmt = d => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
  return [fmt(start), fmt(end)]
}
function signed(v) { const n = Number(v || 0); return (n > 0 ? '+' : '') + n }
function money(v) { return '¥' + Number(v || 0).toFixed(2) }

const issued = computed(() => byType.value.filter(r => Number(r.availableChange) > 0).reduce((sum, r) => sum + Number(r.availableChange), 0))
const consumed = computed(() => -byType.value.filter(r => Number(r.availableChange) < 0).reduce((sum, r) => sum + Number(r.availableChange), 0))

const cards = computed(() => [
  { label: '发放积分', value: issued.value, sub: '结算、新人礼、悬赏、榜单、调整增加' },
  { label: '消耗积分', value: consumed.value, sub: '兑换、悬赏冻结、提现扣回、调整减少' },
  { label: '期末可用积分', value: pointsEnd.value.available || 0, sub: '全部会员合计' },
  { label: '期末冻结积分', value: pointsEnd.value.frozen || 0, sub: '发布中悬赏的奖励积分' }
])

const inviteRows = computed(() => [
  { label: '邀请注册数', value: invite.value.inviteCount || 0 },
  { label: '到店转化数', value: invite.value.convertedCount || 0 },
  { label: '返利发放金额', value: money(invite.value.rebateAmount) },
  { label: '新人礼发放积分', value: invite.value.newcomerPoints || 0 }
])

const bountyRows = computed(() => {
  const take = Number(bounty.value.takeCount || 0)
  const appeal = Number(bounty.value.appealCount || 0)
  return [
    { label: '发布数', value: bounty.value.publishCount || 0 },
    { label: '完成数', value: bounty.value.doneCount || 0 },
    { label: '平均完成时长', value: bounty.value.avgMinutes ? `${bounty.value.avgMinutes} 分钟` : '—' },
    { label: '申诉率', value: take ? (appeal / take * 100).toFixed(1) + '%' : '—' },
    { label: '接单数 / 申诉数', value: `${take} / ${appeal}` }
  ]
})

function load() {
  loading.value = true
  getPointsStats(dateRange.value[0], dateRange.value[1])
    .then(res => {
      byType.value = res.data.byType
      pointsEnd.value = res.data.pointsEnd || {}
      invite.value = res.data.invite || {}
      bounty.value = res.data.bounty || {}
    })
    .finally(() => { loading.value = false })
}
load()
</script>

<style scoped>
.mb16 { margin-bottom: 16px; }
.bar { display: flex; align-items: center; gap: 12px; }
.tip { color: var(--el-text-color-secondary); font-size: 12px; }
.sub { font-size: 12px; color: var(--el-text-color-secondary); }
.plus { color: #67c23a; }
.minus { color: #f56c6c; }
.stat-label { color: var(--el-text-color-secondary); font-size: 13px; }
.stat-value { margin: 6px 0 4px; font-size: 24px; font-weight: 600; color: var(--el-text-color-primary); }
.stat-sub { color: var(--el-text-color-placeholder); font-size: 12px; }
</style>
