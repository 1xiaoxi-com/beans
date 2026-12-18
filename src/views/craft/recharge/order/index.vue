<template>
  <div class="app-container">
    <el-alert title="在线充值将在微信支付商户号开通后上线，届时会员充值成功的订单显示在这里。" type="info" :closable="false" show-icon class="mb8" />
    <el-form ref="queryRef" v-show="showSearch" :model="queryParams" :inline="true">
      <el-form-item label="订单号" prop="orderNo"><el-input v-model="queryParams.orderNo" clearable style="width:200px" @keyup.enter="handleQuery" /></el-form-item>
      <el-form-item label="会员号" prop="memberNo"><el-input v-model="queryParams.memberNo" clearable style="width:140px" @keyup.enter="handleQuery" /></el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="全部" clearable style="width:120px"><el-option v-for="s in STATUS" :key="s.value" :label="s.label" :value="s.value" /></el-select>
      </el-form-item>
      <el-form-item label="下单日期">
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="-" start-placeholder="开始日期" end-placeholder="结束日期" style="width:240px" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8"><right-toolbar v-model:showSearch="showSearch" @queryTable="getList" /></el-row>

    <el-table v-loading="loading" :data="list">
      <el-table-column label="订单号" prop="orderNo" width="200" />
      <el-table-column label="会员" min-width="130"><template #default="scope">{{ scope.row.memberNickname || '微信用户' }}<div class="sub">{{ scope.row.memberNo }}</div></template></el-table-column>
      <el-table-column label="实付" width="100" align="right"><template #default="scope">¥{{ money(scope.row.amount) }}</template></el-table-column>
      <el-table-column label="赠送" width="140"><template #default="scope">¥{{ money(scope.row.giftAmount) }} · {{ scope.row.giftPoints }} 积分</template></el-table-column>
      <el-table-column label="状态" width="90" align="center"><template #default="scope"><el-tag :type="statusMeta(scope.row.status).type" size="small">{{ statusMeta(scope.row.status).label }}</el-tag></template></el-table-column>
      <el-table-column label="微信支付单号" prop="transactionId" min-width="200" />
      <el-table-column label="支付时间" prop="payTime" width="170" />
      <el-table-column label="已提现退款" width="140"><template #default="scope">{{ Number(scope.row.refundedAmount) ? `¥${money(scope.row.refundedAmount)} · 扣回 ${scope.row.clawedPoints} 积分` : '—' }}</template></el-table-column>
    </el-table>
    <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
  </div>
</template>

<script setup name="CraftRechargeOrder">
import { listRechargeOrder } from '@/api/craft/recharge'

const { proxy } = getCurrentInstance()
const STATUS = [{ value: 'PENDING', label: '待支付', type: 'warning' }, { value: 'PAID', label: '已支付', type: 'success' }, { value: 'CLOSED', label: '已关闭', type: 'info' }]
const loading = ref(false)
const showSearch = ref(true)
const total = ref(0)
const list = ref([])
const dateRange = ref([])
const queryParams = reactive({ pageNum: 1, pageSize: 10, orderNo: undefined, memberNo: undefined, status: undefined })

function money(value) { return Number(value || 0).toFixed(2) }
function statusMeta(value) { return STATUS.find(s => s.value === value) || { label: value, type: 'info' } }
function getList() { loading.value = true; listRechargeOrder(proxy.addDateRange({ ...queryParams }, dateRange.value)).then(res => { list.value = res.rows; total.value = res.total }).finally(() => loading.value = false) }
function handleQuery() { queryParams.pageNum = 1; getList() }
function resetQuery() { dateRange.value = []; proxy.resetForm('queryRef'); handleQuery() }
getList()
</script>

<style scoped>
.sub { font-size: 12px; color: #909399; }
</style>
