<template>
  <div class="app-container">
    <el-tabs v-model="mode">
      <el-tab-pane label="实时榜单" name="live" />
      <el-tab-pane label="历史存档" name="archive" />
    </el-tabs>

    <template v-if="mode === 'live'">
      <el-form :inline="true">
        <el-form-item label="榜单"><el-radio-group v-model="board" @change="loadLive"><el-radio-button value="TAKER">接单榜</el-radio-button><el-radio-button value="PUBLISHER">发布榜</el-radio-button></el-radio-group></el-form-item>
        <el-form-item label="周期"><el-radio-group v-model="periodType" @change="loadLive"><el-radio-button value="MONTH">本月</el-radio-button><el-radio-button value="QUARTER">本季</el-radio-button><el-radio-button value="ALL">总榜</el-radio-button></el-radio-group></el-form-item>
      </el-form>
      <rank-table :rows="live" :loading="loading" :board="board" />
    </template>

    <template v-else>
      <el-form :inline="true">
        <el-form-item label="周期">
          <el-select v-model="periodKey" placeholder="选择已结算的周期" style="width:160px" @change="loadArchive"><el-option v-for="p in periods" :key="p" :label="p" :value="p" /></el-select>
        </el-form-item>
        <el-form-item>
          <el-button icon="Refresh" @click="handleSettle" v-hasPermi="['craft:rank:reward']">补结算上一周期</el-button>
          <span class="sub">每月 1 日 0:05 自动结算上月月榜，季度首月同时结算上季季榜</span>
        </el-form-item>
      </el-form>
      <el-table v-loading="loading" :data="archived" empty-text="还没有结算的榜单">
        <el-table-column label="榜单" width="90"><template #default="s">{{ s.row.board === 'TAKER' ? '接单榜' : '发布榜' }}</template></el-table-column>
        <el-table-column label="名次" prop="rankNo" width="70" align="center" />
        <el-table-column label="会员" min-width="140"><template #default="s">{{ s.row.nickname || '微信用户' }}<div class="sub">{{ s.row.memberNo }}</div></template></el-table-column>
        <el-table-column label="经验值" prop="expValue" width="90" align="center" />
        <el-table-column label="完成数" prop="doneCount" width="90" align="center" />
        <el-table-column label="奖励积分" width="100" align="center"><template #default="s">{{ s.row.rewardPoints || '—' }}</template></el-table-column>
        <el-table-column label="奖励状态" width="200">
          <template #default="s">
            <el-tag :type="{ GRANTED: 'success', PENDING: 'warning', REVOKED: 'info', NONE: 'info' }[s.row.rewardStatus]" size="small">{{ { GRANTED: '已发放', PENDING: '待发放', REVOKED: '已撤回', NONE: '无奖励' }[s.row.rewardStatus] }}</el-tag>
            <div v-if="s.row.rewardBy" class="sub">{{ s.row.rewardBy }} {{ s.row.rewardTime }}</div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="110" align="center">
          <template #default="s">
            <el-button v-if="s.row.rewardStatus === 'PENDING'" link type="success" @click="handleGrant(s.row)" v-hasPermi="['craft:rank:reward']">发放</el-button>
            <el-button v-if="s.row.rewardStatus === 'GRANTED'" link type="danger" @click="handleRevoke(s.row)" v-hasPermi="['craft:rank:reward']">撤回</el-button>
          </template>
        </el-table-column>
      </el-table>
    </template>
  </div>
</template>

<script setup name="CraftBountyRank">
import { liveRank, rankPeriods, rankArchive, settleRank, grantRankReward, revokeRankReward } from '@/api/craft/bounty'
import RankTable from './RankTable.vue'

const { proxy } = getCurrentInstance()
const mode = ref('live')
const board = ref('TAKER')
const periodType = ref('MONTH')
const loading = ref(false)
const live = ref([])
const periods = ref([])
const periodKey = ref('')
const archived = ref([])

async function loadLive() { loading.value = true; try { live.value = (await liveRank(board.value, periodType.value)).data } finally { loading.value = false } }
async function loadPeriods() { periods.value = (await rankPeriods()).data; if (!periodKey.value && periods.value.length) { periodKey.value = periods.value[0]; loadArchive() } }
async function loadArchive() { if (!periodKey.value) return; loading.value = true; try { archived.value = (await rankArchive(periodKey.value)).data } finally { loading.value = false } }
watch(mode, m => { if (m === 'archive') loadPeriods() })
function handleSettle() {
  proxy.$modal.confirm('结算上月月榜和上季季榜（已结算的周期会跳过），并按设置发放奖励、授予荣誉称号。确定吗？').then(() => settleRank()).then(res => { proxy.$modal.msgSuccess(res.data ? `已结算，上榜 ${res.data} 人次` : '上一周期已结算过'); loadPeriods(); loadArchive() }).catch(() => {})
}
function handleGrant(row) { proxy.$modal.confirm(`发放 ${row.rewardPoints} 积分给「${row.nickname || '微信用户'}」？`).then(() => grantRankReward(row.archiveId)).then(() => { proxy.$modal.msgSuccess('已发放'); loadArchive() }).catch(() => {}) }
function handleRevoke(row) { proxy.$modal.confirm(`撤回已发放的 ${row.rewardPoints} 积分？积分不足时会扣为负数。`).then(() => revokeRankReward(row.archiveId)).then(() => { proxy.$modal.msgSuccess('已撤回'); loadArchive() }).catch(() => {}) }
loadLive()
</script>

<style scoped>
.sub { font-size: 12px; color: #909399; margin-left: 8px; }
</style>
