<template>
  <div class="app-container">
    <el-form ref="queryRef" v-show="showSearch" :model="queryParams" :inline="true">
      <el-form-item label="会员号" prop="memberNo"><el-input v-model="queryParams.memberNo" placeholder="如 D0000001" clearable style="width:140px" @keyup.enter="handleQuery" /></el-form-item>
      <el-form-item label="类型" prop="bizType">
        <el-select v-model="queryParams.bizType" placeholder="全部" clearable style="width:140px"><el-option v-for="t in types" :key="t.value" :label="t.label" :value="t.value" /></el-select>
      </el-form-item>
      <el-form-item label="业务单号" prop="bizNo"><el-input v-model="queryParams.bizNo" clearable style="width:200px" @keyup.enter="handleQuery" /></el-form-item>
      <el-form-item label="时间">
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="-" start-placeholder="开始日期" end-placeholder="结束日期" style="width:240px" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="warning" plain icon="Download" @click="handleExport" v-hasPermi="['craft:member:export']">导出</el-button></el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="list">
      <el-table-column label="时间" prop="createTime" width="170" />
      <el-table-column label="会员" min-width="130">
        <template #default="scope">{{ scope.row.memberNickname || '微信用户' }}<div class="sub">{{ scope.row.memberNo }}</div></template>
      </el-table-column>
      <el-table-column label="类型" prop="title" min-width="180" show-overflow-tooltip />
      <template v-if="kind === 'balance'">
        <el-table-column label="本金" width="100" align="right"><template #default="scope"><change :value="scope.row.changePrincipal" money /></template></el-table-column>
        <el-table-column label="赠送金" width="100" align="right"><template #default="scope"><change :value="scope.row.changeGift" money /></template></el-table-column>
        <el-table-column label="返利金" width="100" align="right"><template #default="scope"><change :value="scope.row.changeRebate" money /></template></el-table-column>
        <el-table-column label="变动后（本金 / 赠送 / 返利）" width="210" align="right">
          <template #default="scope">{{ money(scope.row.principalAfter) }} / {{ money(scope.row.giftAfter) }} / {{ money(scope.row.rebateAfter) }}</template>
        </el-table-column>
      </template>
      <template v-else>
        <el-table-column label="积分变动" width="100" align="right"><template #default="scope"><change :value="scope.row.changeAvailable" /></template></el-table-column>
        <el-table-column label="变动后可用" prop="availableAfter" width="110" align="right" />
      </template>
      <el-table-column label="业务单号" prop="bizNo" width="190" />
      <el-table-column label="操作人" prop="operator" width="90" align="center" />
      <el-table-column label="备注" prop="remark" min-width="140" show-overflow-tooltip />
    </el-table>

    <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
  </div>
</template>

<script setup>
import { h } from 'vue'
import { listMemberBalance, listMemberPoints } from '@/api/craft/member'

const props = defineProps({ kind: { type: String, required: true } })
const { proxy } = getCurrentInstance()

const TYPES = {
  balance: [
    { value: 'SETTLE', label: '储值结算' }, { value: 'SETTLE_REVOKE', label: '撤销退回' },
    { value: 'REBATE', label: '返利到账' }, { value: 'REBATE_REVOKE', label: '返利冲回' }, { value: 'ADJUST', label: '后台调整' }, { value: 'WITHDRAW', label: '本金提现' }
  ],
  points: [
    { value: 'SETTLE', label: '开台结算' }, { value: 'SETTLE_REVOKE', label: '撤销结算' },
    { value: 'NEWCOMER', label: '新人礼' }, { value: 'NEWCOMER_REVOKE', label: '新人礼冲回' }, { value: 'ADJUST', label: '后台调整' }, { value: 'WITHDRAW', label: '提现扣回' }
  ]
}
const types = TYPES[props.kind]
const loading = ref(false)
const showSearch = ref(true)
const total = ref(0)
const list = ref([])
const dateRange = ref([])
const queryParams = reactive({ pageNum: 1, pageSize: 10, memberNo: undefined, bizType: undefined, bizNo: undefined })

/** 变动值：正数绿色带 +，负数红色，0 显示 — */
const change = (p) => {
  const n = Number(p.value || 0)
  if (!n) return h('span', { class: 'sub' }, '—')
  const text = (n > 0 ? '+' : '') + (p.money !== undefined && p.money !== false ? n.toFixed(2) : n)
  return h('span', { class: n > 0 ? 'plus' : 'minus' }, text)
}
change.props = ['value', 'money']

function money(value) { return Number(value || 0).toFixed(2) }
function getList() {
  loading.value = true
  const api = props.kind === 'balance' ? listMemberBalance : listMemberPoints
  api(proxy.addDateRange({ ...queryParams }, dateRange.value)).then(res => { list.value = res.rows; total.value = res.total }).finally(() => loading.value = false)
}
function handleQuery() { queryParams.pageNum = 1; getList() }
function resetQuery() { dateRange.value = []; proxy.resetForm('queryRef'); handleQuery() }
function handleExport() {
  const name = props.kind === 'balance' ? '余额流水' : '积分流水'
  proxy.download(`craft/member/${props.kind}/export`, proxy.addDateRange({ ...queryParams }, dateRange.value), `${name}_${new Date().getTime()}.xlsx`)
}
getList()
</script>

<style scoped>
.sub { font-size: 12px; color: #909399; }
.plus { color: #67c23a; }
.minus { color: #f56c6c; }
</style>
