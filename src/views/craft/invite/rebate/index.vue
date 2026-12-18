<template>
  <div class="app-container">
    <el-form ref="queryRef" v-show="showSearch" :model="queryParams" :inline="true">
      <el-form-item label="邀请人会员号" prop="inviterNo"><el-input v-model="queryParams.inviterNo" clearable style="width:140px" @keyup.enter="handleQuery" /></el-form-item>
      <el-form-item label="被邀请人会员号" prop="inviteeNo"><el-input v-model="queryParams.inviteeNo" clearable style="width:140px" @keyup.enter="handleQuery" /></el-form-item>
      <el-form-item label="消费单号" prop="settleNo"><el-input v-model="queryParams.settleNo" clearable style="width:200px" @keyup.enter="handleQuery" /></el-form-item>
      <el-form-item label="类型" prop="rebateType">
        <el-select v-model="queryParams.rebateType" placeholder="全部" clearable style="width:120px"><el-option label="首次到店" value="FIRST" /><el-option label="持续返利" value="CONTINUE" /></el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="全部" clearable style="width:110px"><el-option v-for="s in STATUS" :key="s.value" :label="s.label" :value="s.value" /></el-select>
      </el-form-item>
      <el-form-item label="日期">
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="-" start-placeholder="开始日期" end-placeholder="结束日期" style="width:240px" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="list">
      <el-table-column label="时间" prop="createTime" width="170" />
      <el-table-column label="邀请人" min-width="120">
        <template #default="scope">{{ scope.row.inviterNickname || '微信用户' }}<div class="sub">{{ scope.row.inviterNo }}</div></template>
      </el-table-column>
      <el-table-column label="被邀请人" min-width="120">
        <template #default="scope">{{ scope.row.inviteeNickname || '微信用户' }}<div class="sub">{{ scope.row.inviteeNo }}</div></template>
      </el-table-column>
      <el-table-column label="消费单" prop="settleNo" width="190" />
      <el-table-column label="渠道" width="90" align="center"><template #default="scope">{{ channelLabel(scope.row.payChannel) }}</template></el-table-column>
      <el-table-column label="类型" width="100" align="center"><template #default="scope">{{ scope.row.rebateType === 'FIRST' ? '首次到店' : '持续返利' }}</template></el-table-column>
      <el-table-column label="计算" min-width="150">
        <template #default="scope">
          <template v-if="scope.row.rebateType === 'FIRST'">固定奖励<span v-if="scope.row.newcomerPoints"> · 新人礼 {{ scope.row.newcomerPoints }} 积分</span></template>
          <template v-else>¥{{ Number(scope.row.baseAmount).toFixed(2) }} × {{ Number(scope.row.rate) }}%</template>
        </template>
      </el-table-column>
      <el-table-column label="返利金" width="100" align="right"><template #default="scope">¥{{ Number(scope.row.amount).toFixed(2) }}</template></el-table-column>
      <el-table-column label="状态" width="90" align="center">
        <template #default="scope"><el-tag :type="statusMeta(scope.row.status).type" size="small">{{ statusMeta(scope.row.status).label }}</el-tag></template>
      </el-table-column>
      <el-table-column label="规则快照" min-width="160" show-overflow-tooltip><template #default="scope"><span class="sub">{{ snapshotText(scope.row.ruleSnapshot) }}</span></template></el-table-column>
    </el-table>

    <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
  </div>
</template>

<script setup name="CraftInviteRebate">
import { listRebate } from '@/api/craft/invite'
import { channelLabel } from '@/views/craft/settle/channel'

const { proxy } = getCurrentInstance()
const STATUS = [
  { value: 'GRANTED', label: '已发放', type: 'success' },
  { value: 'PENDING', label: '待审核', type: 'warning' },
  { value: 'REVOKED', label: '已冲回', type: 'info' },
  { value: 'VOIDED', label: '已作废', type: 'info' }
]
const loading = ref(false)
const showSearch = ref(true)
const total = ref(0)
const list = ref([])
const dateRange = ref([])
const queryParams = reactive({ pageNum: 1, pageSize: 10, inviterNo: undefined, inviteeNo: undefined, settleNo: undefined, rebateType: undefined, status: undefined })

function statusMeta(value) { return STATUS.find(s => s.value === value) || { label: value, type: 'info' } }
function snapshotText(json) {
  try {
    const s = JSON.parse(json)
    const parts = []
    if (s.firstReward !== undefined) parts.push(`首次奖励 ${s.firstReward} 元`)
    if (s.newcomerPoints !== undefined) parts.push(`新人礼 ${s.newcomerPoints} 积分`)
    if (s.rate !== undefined) parts.push(`比例 ${s.rate}%`)
    parts.push(`次数上限 ${s.maxTimes || '不限'}`, `天数上限 ${s.maxDays || '不限'}`)
    return parts.join('，')
  } catch { return json }
}
function getList() { loading.value = true; listRebate(proxy.addDateRange({ ...queryParams }, dateRange.value)).then(res => { list.value = res.rows; total.value = res.total }).finally(() => loading.value = false) }
function handleQuery() { queryParams.pageNum = 1; getList() }
function resetQuery() { dateRange.value = []; proxy.resetForm('queryRef'); handleQuery() }
getList()
</script>

<style scoped>
.sub { font-size: 12px; color: #909399; }
</style>
