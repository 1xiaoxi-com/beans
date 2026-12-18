<template>
  <div class="app-container">
    <el-form ref="queryRef" v-show="showSearch" :model="queryParams" :inline="true">
      <el-form-item label="邀请人会员号" prop="inviterNo"><el-input v-model="queryParams.inviterNo" clearable style="width:140px" @keyup.enter="handleQuery" /></el-form-item>
      <el-form-item label="被邀请人会员号" prop="inviteeNo"><el-input v-model="queryParams.inviteeNo" clearable style="width:140px" @keyup.enter="handleQuery" /></el-form-item>
      <el-form-item label="是否到店">
        <el-select v-model="arrived" placeholder="全部" clearable style="width:110px"><el-option label="已到店" value="1" /><el-option label="未到店" value="0" /></el-select>
      </el-form-item>
      <el-form-item label="风控状态" prop="riskStatus">
        <el-select v-model="queryParams.riskStatus" placeholder="全部" clearable style="width:130px"><el-option v-for="r in RISKS" :key="r.value" :label="r.label" :value="r.value" /></el-select>
      </el-form-item>
      <el-form-item label="绑定日期">
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="-" start-placeholder="开始日期" end-placeholder="结束日期" style="width:240px" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><span class="list-tip">只有一级邀请。疑似刷单的邀请关系，返利先记为「待审核」，审核通过后补发，作废后不再返利。</span></el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="list">
      <el-table-column label="邀请人" min-width="130">
        <template #default="scope">{{ scope.row.inviterNickname || '微信用户' }}<div class="sub">{{ scope.row.inviterNo }}</div></template>
      </el-table-column>
      <el-table-column label="被邀请人" min-width="130">
        <template #default="scope">{{ scope.row.inviteeNickname || '微信用户' }}<div class="sub">{{ scope.row.inviteeNo }}</div></template>
      </el-table-column>
      <el-table-column label="绑定时间" prop="bindTime" width="170" />
      <el-table-column label="首次到店" width="170"><template #default="scope">{{ scope.row.firstSettleTime || '未到店' }}</template></el-table-column>
      <el-table-column label="返利次数" prop="rebateTimes" width="90" align="center" />
      <el-table-column label="累计返利" width="100" align="right"><template #default="scope">¥{{ Number(scope.row.rebateTotal || 0).toFixed(2) }}</template></el-table-column>
      <el-table-column label="风控" min-width="200">
        <template #default="scope">
          <el-tag :type="riskMeta(scope.row.riskStatus).type" size="small">{{ riskMeta(scope.row.riskStatus).label }}</el-tag>
          <div v-if="scope.row.riskReason" class="sub">{{ scope.row.riskReason }}</div>
          <div v-if="scope.row.reviewBy" class="sub">{{ scope.row.reviewBy }} 于 {{ scope.row.reviewTime }} 审核{{ scope.row.reviewRemark ? '：' + scope.row.reviewRemark : '' }}</div>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="130" align="center" fixed="right">
        <template #default="scope">
          <template v-if="scope.row.riskStatus === 'SUSPECT'">
            <el-button link type="success" @click="handleReview(scope.row, true)" v-hasPermi="['craft:invite:review']">通过</el-button>
            <el-button link type="danger" @click="handleReview(scope.row, false)" v-hasPermi="['craft:invite:review']">作废</el-button>
          </template>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
  </div>
</template>

<script setup>
import { listInvite, reviewInvite } from '@/api/craft/invite'

const { proxy } = getCurrentInstance()
const props = defineProps({ riskStatus: { type: String, default: undefined } })
const RISKS = [
  { value: 'NORMAL', label: '正常', type: 'success' },
  { value: 'SUSPECT', label: '疑似刷单', type: 'danger' },
  { value: 'PASSED', label: '审核通过', type: 'primary' },
  { value: 'REJECTED', label: '已作废', type: 'info' }
]
const loading = ref(false)
const showSearch = ref(true)
const total = ref(0)
const list = ref([])
const dateRange = ref([])
const arrived = ref(undefined)
// 「疑似刷单」页复用本组件，默认只看待审核的关系
const queryParams = reactive({ pageNum: 1, pageSize: 10, inviterNo: undefined, inviteeNo: undefined, riskStatus: props.riskStatus })

function riskMeta(value) { return RISKS.find(r => r.value === value) || { label: value, type: 'info' } }
function getList() {
  loading.value = true
  const query = proxy.addDateRange({ ...queryParams }, dateRange.value)
  if (arrived.value) query['params[arrived]'] = arrived.value
  listInvite(query).then(res => { list.value = res.rows; total.value = res.total }).finally(() => loading.value = false)
}
function handleQuery() { queryParams.pageNum = 1; getList() }
function resetQuery() { dateRange.value = []; arrived.value = undefined; proxy.resetForm('queryRef'); queryParams.riskStatus = props.riskStatus; handleQuery() }
function handleReview(row, pass) {
  const name = `${row.inviterNickname || '微信用户'} → ${row.inviteeNickname || '微信用户'}`
  const action = pass
    ? proxy.$prompt(`审核通过后补发该关系下所有「待审核」返利和新人礼。${name}`, '审核通过', { inputPlaceholder: '备注（选填）', confirmButtonText: '通过并补发' })
    : proxy.$prompt(`作废后待审核返利全部作废，之后该被邀请人的消费不再产生返利。${name}`, '作废', { inputPlaceholder: '请填写作废原因', inputValidator: v => !!v?.trim() || '请填写作废原因', confirmButtonText: '确定作废', type: 'warning' })
  action.then(({ value }) => reviewInvite(row.inviteeId, pass, value?.trim() || undefined)).then(() => { proxy.$modal.msgSuccess('已处理'); getList() }).catch(() => {})
}
getList()
</script>

<style scoped>
.list-tip { line-height: 32px; color: #909399; font-size: 12px; }
.sub { font-size: 12px; color: #909399; }
</style>
