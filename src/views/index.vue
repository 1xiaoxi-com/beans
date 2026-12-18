<template>
  <div class="app-container workbench" v-loading="loading">
    <div class="head">
      <div>
        <h2>{{ storeName }}</h2>
        <p class="date">今天 {{ today }} · 点击卡片进入对应页面</p>
      </div>
      <el-button icon="Refresh" @click="load">刷新</el-button>
    </div>

    <div class="section-title">今日经营</div>
    <div class="cards">
      <div v-for="c in todayCards" :key="c.label" class="card" :class="[c.tone, { clickable: canJump(c) }]" @click="goCard(c)">
        <div class="label">{{ c.label }}</div>
        <div class="value">{{ c.value }}</div>
        <div class="sub">{{ c.sub }}</div>
      </div>
    </div>

    <div class="section-title">待处理</div>
    <div class="cards">
      <div v-for="c in todoCards" :key="c.label" class="card todo" :class="{ hot: c.count > 0, [c.tone]: true, clickable: canJump(c) }" @click="goCard(c)">
        <div class="label">{{ c.label }}</div>
        <div class="value">{{ c.count }}</div>
        <div class="sub">{{ c.sub }}</div>
      </div>
    </div>

    <div class="section-title" v-if="visibleLinks.length">快捷入口</div>
    <div class="links" v-if="visibleLinks.length">
      <el-button v-for="l in visibleLinks" :key="l.path" plain @click="go(l.path)">{{ l.label }}</el-button>
    </div>
  </div>
</template>

<script setup name="Index">
import { getWorkbench } from '@/api/craft/stats'
import { checkPermi } from '@/utils/permission'

const router = useRouter()
const loading = ref(false)
const data = ref({})

const storeName = computed(() => data.value.storeName || '燃尽了豆')
const today = computed(() => data.value.date || '')
const todayCards = computed(() => [
  { label: '今日开台数', value: data.value.todaySessions || 0, sub: '今日新开台位', tone: 'blue', path: '/store/session', perm: 'craft:table:list' },
  { label: '今日储值扣款', value: money(data.value.todayStoredAmount), sub: '储值渠道结算扣余额', tone: 'green', path: '/store/settle', perm: 'craft:settle:list' },
  { label: '今日发放积分', value: data.value.todayPoints || 0, sub: '今日结算发放积分', tone: 'orange', path: '/members/points', perm: 'craft:member:points' },
  { label: '待领取兑换', value: data.value.pendingExchange || 0, sub: '会员还没到店领取', tone: 'purple', path: '/exchange/order', perm: 'craft:exchange:list' }
])
const todoCards = computed(() => [
  { label: '待审核悬赏', count: data.value.pendingBounty || 0, sub: '发布后等待审核', path: '/bounty/review', perm: 'craft:bounty:list', tone: 'hot' },
  { label: '待验收寄存', count: data.value.pendingDeposit || 0, sub: '成品已寄存到店', path: '/bounty/deposit', perm: 'craft:bounty:deposit', tone: 'hot' },
  { label: '待处理申诉', count: data.value.openAppeal || 0, sub: '需要仲裁', path: '/bounty/appeal', perm: 'craft:bounty:list', tone: 'danger' }
])
const links = [
  { label: '开台管理', path: '/store/table', perm: 'craft:table:list' },
  { label: '消费单', path: '/store/settle', perm: 'craft:settle:list' },
  { label: '会员列表', path: '/members/member', perm: 'craft:member:list' },
  { label: '提现申请', path: '/members/withdraw', perm: 'craft:withdraw:list' },
  { label: '兑换商品', path: '/exchange/goods', perm: 'craft:exchange:list' },
  { label: '经营数据', path: '/stats/channel', perm: 'craft:stats:view' }
]
const visibleLinks = computed(() => links.filter(l => !l.perm || checkPermi([l.perm])))

function money(v) { return '¥' + Number(v || 0).toFixed(2) }
function canJump(item) { return Boolean(item.path && (!item.perm || checkPermi([item.perm]))) }
function goCard(item) { if (canJump(item)) go(item.path) }
function go(path) { router.push(path) }

function load() {
  loading.value = true
  getWorkbench().then(res => { data.value = res.data || {} }).finally(() => { loading.value = false })
}
load()
</script>

<style scoped>
.workbench { max-width: 1080px; }
.head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 20px; }
.head h2 { margin: 0 0 4px; font-size: 20px; color: var(--el-text-color-primary); }
.date { margin: 0; color: var(--el-text-color-secondary); font-size: 13px; }
.section-title { margin: 8px 0 12px; font-weight: 600; color: var(--el-text-color-regular); }
.cards { display: grid; grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); gap: 16px; margin-bottom: 24px; }
.card { padding: 18px 20px; background: var(--el-bg-color-overlay); border: 1px solid var(--el-border-color-light); border-radius: 10px; transition: box-shadow .2s, transform .2s; }
.card.clickable { cursor: pointer; }
.card.clickable:hover { box-shadow: 0 6px 18px rgba(0, 0, 0, .08); transform: translateY(-2px); }
.card.todo.hot { border-color: #f5a623; }
.label { color: var(--el-text-color-secondary); font-size: 13px; }
.value { margin: 8px 0 4px; font-size: 26px; font-weight: 600; color: var(--el-text-color-primary); }
.sub { color: var(--el-text-color-placeholder); font-size: 12px; }
.card.blue .value { color: #409eff; }
.card.green .value { color: #67c23a; }
.card.orange .value { color: #e6a23c; }
.card.purple .value { color: #8e5ce6; }
.card.danger.hot .value { color: #f56c6c; }
.card.hot .value { color: #e6a23c; }
.links { display: flex; flex-wrap: wrap; gap: 10px; }
</style>
