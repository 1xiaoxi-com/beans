<template>
  <div class="app-container">
    <el-form ref="queryRef" v-show="showSearch" :model="queryParams" :inline="true">
      <el-form-item label="提现单号" prop="withdrawNo"><el-input v-model="queryParams.withdrawNo" clearable style="width:200px" @keyup.enter="handleQuery" /></el-form-item>
      <el-form-item label="会员号" prop="memberNo"><el-input v-model="queryParams.memberNo" clearable style="width:140px" @keyup.enter="handleQuery" /></el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="全部" clearable style="width:120px"><el-option v-for="s in STATUS" :key="s.value" :label="s.label" :value="s.value" /></el-select>
      </el-form-item>
      <el-form-item label="申请日期">
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="-" start-placeholder="开始日期" end-placeholder="结束日期" style="width:240px" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="warning" plain icon="Download" @click="handleExport" v-hasPermi="['craft:withdraw:list']">导出 Excel</el-button>
      </el-col>
      <el-col :span="1.5"><span class="list-tip">审核期间本金与赠送金暂不可消费、暂不可充值。审核通过后按充值订单从新到旧分摊，1 年内的订单自动发起微信原路退款；退款失败可重试，或改为线下转账后登记</span></el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="list">
      <el-table-column type="expand">
        <template #default="scope">
          <div class="items">
            <el-table :data="scope.row.items" size="small" empty-text="审核通过后生成退款明细">
              <el-table-column label="充值订单" min-width="170"><template #default="i">{{ i.row.orderNo || '无订单（后台录入的本金）' }}</template></el-table-column>
              <el-table-column label="分摊金额" width="100" align="right"><template #default="i">¥{{ money(i.row.amount) }}</template></el-table-column>
              <el-table-column label="扣回积分" prop="clawedPoints" width="90" align="center" />
              <el-table-column label="方式" width="110" align="center"><template #default="i">{{ i.row.method === 'WECHAT' ? '微信原路退回' : '线下转账' }}</template></el-table-column>
              <el-table-column label="状态" width="90" align="center">
                <template #default="i"><el-tag :type="i.row.status === 'SUCCESS' ? 'success' : i.row.status === 'FAILED' ? 'danger' : i.row.status === 'PROCESSING' ? 'primary' : 'warning'" size="small">{{ { PENDING: '待处理', PROCESSING: '退款中', SUCCESS: '已到账', FAILED: '失败' }[i.row.status] }}</el-tag></template>
              </el-table-column>
              <el-table-column label="转账方式 / 凭证" min-width="200"><template #default="i">{{ [i.row.transferMethod, i.row.voucher, i.row.refundNo && `退款单 ${i.row.refundNo}`, i.row.failReason && `失败：${i.row.failReason}`].filter(Boolean).join(' · ') || '—' }}</template></el-table-column>
              <el-table-column label="处理" width="170"><template #default="i">{{ i.row.handleBy ? `${i.row.handleBy} ${i.row.handleTime}` : '—' }}</template></el-table-column>
              <el-table-column label="操作" width="150" align="center">
                <template #default="i">
                  <el-button v-if="scope.row.status === 'PAYING' && i.row.method === 'WECHAT' && i.row.status === 'FAILED'" link type="warning" @click="handleRetry(i.row)" v-hasPermi="['craft:withdraw:pay']">重试退款</el-button>
                  <el-button v-if="scope.row.status === 'PAYING' && i.row.status !== 'SUCCESS' && i.row.status !== 'PROCESSING'" link type="primary" @click="handleOffline(i.row)" v-hasPermi="['craft:withdraw:pay']">登记到账</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="提现单号" prop="withdrawNo" width="190" />
      <el-table-column label="会员" min-width="130"><template #default="scope">{{ scope.row.memberNickname || '微信用户' }}<div class="sub">{{ [scope.row.memberNo, scope.row.memberPhone].filter(Boolean).join(' · ') }}</div></template></el-table-column>
      <el-table-column label="提现金额" width="110" align="right"><template #default="scope"><strong>¥{{ money(scope.row.amount) }}</strong></template></el-table-column>
      <el-table-column label="计算明细" min-width="240">
        <template #default="scope">
          <div class="sub">本金 ¥{{ money(scope.row.principal) }}<template v-if="Number(scope.row.giftUsed) > 0"> − 历史已用赠送金 ¥{{ money(scope.row.giftUsed) }}</template><template v-if="Number(scope.row.rebateDebt) > 0"> − 返利金欠额 ¥{{ money(scope.row.rebateDebt) }}</template></div>
          <div class="sub">清零赠送金 ¥{{ money(scope.row.giftForfeit) }}<template v-if="!['PENDING', 'REJECTED', 'CANCELLED'].includes(scope.row.status)"> · 扣回积分 {{ scope.row.clawedPoints }}</template></div>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90" align="center"><template #default="scope"><el-tag :type="statusMeta(scope.row.status).type" size="small">{{ statusMeta(scope.row.status).label }}</el-tag></template></el-table-column>
      <el-table-column label="申请时间" prop="applyTime" width="170" />
      <el-table-column label="审核" width="190">
        <template #default="scope">
          <template v-if="scope.row.reviewBy">{{ scope.row.reviewBy }} {{ scope.row.reviewTime }}</template>
          <div v-if="scope.row.rejectReason" class="sub">驳回：{{ scope.row.rejectReason }}</div>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="130" align="center" fixed="right">
        <template #default="scope">
          <template v-if="scope.row.status === 'PENDING'">
            <el-button link type="success" @click="handleApprove(scope.row)" v-hasPermi="['craft:withdraw:review']">通过</el-button>
            <el-button link type="danger" @click="handleReject(scope.row)" v-hasPermi="['craft:withdraw:review']">驳回</el-button>
          </template>
        </template>
      </el-table-column>
    </el-table>
    <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />

    <el-dialog v-model="offlineVisible" title="登记线下转账" width="460px" append-to-body>
      <el-form label-width="90px">
        <el-form-item label="金额"><strong>¥{{ money(offlineItem?.amount) }}</strong></el-form-item>
        <el-form-item label="转账方式" required>
          <el-select v-model="offlineForm.transferMethod" filterable allow-create default-first-option style="width:100%">
            <el-option v-for="m in ['微信转账', '支付宝转账', '银行转账', '现金']" :key="m" :label="m" :value="m" />
          </el-select>
        </el-form-item>
        <el-form-item label="到账凭证"><el-input v-model="offlineForm.voucher" type="textarea" :rows="2" maxlength="255" placeholder="转账单号或备注" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="offlineVisible = false">取消</el-button><el-button type="primary" :loading="submitting" @click="submitOffline">确认已到账</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup name="CraftWithdraw">
import { listWithdraw, approveWithdraw, rejectWithdraw, offlineWithdrawItem, retryWithdrawRefund } from '@/api/craft/recharge'

const { proxy } = getCurrentInstance()
const STATUS = [
  { value: 'PENDING', label: '待审核', type: 'warning' },
  { value: 'PAYING', label: '打款中', type: 'primary' },
  { value: 'COMPLETED', label: '已完成', type: 'success' },
  { value: 'REJECTED', label: '已驳回', type: 'info' },
  { value: 'CANCELLED', label: '已撤回', type: 'info' }
]
const loading = ref(false)
const submitting = ref(false)
const showSearch = ref(true)
const total = ref(0)
const list = ref([])
const dateRange = ref([])
const queryParams = reactive({ pageNum: 1, pageSize: 10, withdrawNo: undefined, memberNo: undefined, status: undefined })
const offlineVisible = ref(false)
const offlineItem = ref(null)
const offlineForm = reactive({ transferMethod: '微信转账', voucher: '' })

function money(value) { return Number(value || 0).toFixed(2) }
function statusMeta(value) { return STATUS.find(s => s.value === value) || { label: value, type: 'info' } }
function getList() { loading.value = true; listWithdraw(proxy.addDateRange({ ...queryParams }, dateRange.value)).then(res => { list.value = res.rows; total.value = res.total }).finally(() => loading.value = false) }
function handleQuery() { queryParams.pageNum = 1; getList() }
function resetQuery() { dateRange.value = []; proxy.resetForm('queryRef'); handleQuery() }
function handleExport() {
  proxy.download('craft/withdraw/export', proxy.addDateRange({ ...queryParams }, dateRange.value), `提现申请_${new Date().getTime()}.xlsx`)
}
function handleApprove(row) {
  proxy.$modal.confirm(`确定通过 ${row.memberNickname || '微信用户'} 的提现申请吗？通过后会扣除本金、清零剩余赠送金，并按比例扣回充值赠送积分，不可撤销。审核时按会员最新余额重新计算提现金额。`)
    .then(() => approveWithdraw(row.withdrawId)).then(() => { proxy.$modal.msgSuccess('已通过，微信原路退款已发起；线下转账的明细请展开登记'); getList() }).catch(() => {})
}
function handleReject(row) {
  proxy.$prompt('驳回后解冻申请金额，会员可继续消费。', '驳回提现', { inputPlaceholder: '请填写驳回原因', inputValidator: v => !!v?.trim() || '请填写驳回原因', type: 'warning' })
    .then(({ value }) => rejectWithdraw(row.withdrawId, value.trim())).then(() => { proxy.$modal.msgSuccess('已驳回'); getList() }).catch(() => {})
}
function handleRetry(item) {
  proxy.$modal.confirm(`确定对 ¥${money(item.amount)} 重新发起微信原路退款吗？`)
    .then(() => retryWithdrawRefund(item.itemId)).then(() => { proxy.$modal.msgSuccess('已重新发起退款'); getList() }).catch(() => {})
}
function handleOffline(item) { offlineItem.value = item; Object.assign(offlineForm, { transferMethod: '微信转账', voucher: '' }); offlineVisible.value = true }
async function submitOffline() {
  if (!offlineForm.transferMethod?.trim()) return proxy.$modal.msgWarning('请填写转账方式')
  submitting.value = true
  try {
    await offlineWithdrawItem(offlineItem.value.itemId, { transferMethod: offlineForm.transferMethod.trim(), voucher: offlineForm.voucher.trim() || undefined })
    proxy.$modal.msgSuccess('已登记')
    offlineVisible.value = false
    getList()
  } finally {
    submitting.value = false
  }
}
getList()
</script>

<style scoped>
.list-tip { line-height: 32px; color: #909399; font-size: 12px; }
.sub { font-size: 12px; color: #909399; }
.items { padding: 4px 48px 12px; }
</style>
